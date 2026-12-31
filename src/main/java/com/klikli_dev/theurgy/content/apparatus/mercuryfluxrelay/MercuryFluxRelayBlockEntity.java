// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamEndpoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Mercury flux relay: transports flux like a transmitter and additionally remembers which transmitter or relay is currently
 * feeding it. The feeding source is kept while it remains active, then switches to another active sender; it expires
 * when the sender stops, is unlinked, removed or unloaded.
 */
public class MercuryFluxRelayBlockEntity extends MercuryFluxTransporterBlockEntity {

    /**
     * How long a sender stays the active receiver target after its last successful transfer into this relay.
     */
    public static final int RECEIVER_GRACE_TICKS = 12;

    private final Map<BlockPos, Long> senderActivity = new HashMap<>();
    @Nullable
    private BlockPos receivingSender;
    private boolean receiverRestored;

    public MercuryFluxRelayBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURY_FLUX_RELAY.get(), pos, state, "mercury_flux_relay");
    }

    @Override
    protected MercuryFluxTransporterBlock transporterBlock() {
        return BlockRegistry.MERCURY_FLUX_RELAY.get();
    }

    @Override
    protected String animationName() {
        return "mercury_flux_relay";
    }

    @Override
    public Vec3 getLineOfSightStartWorld() {
        //Server-side line of sight uses the fixed block pivot, never the animated crystal tip.
        return MercuryFluxTransporterGeometry.pivotWorld(this.getBlockPos());
    }

    @Override
    public double getHeadTipDistancePx() {
        return MercuryFluxRelayGeometry.HEAD_TIP_DISTANCE_PX;
    }

    @Override
    public @Nullable BlockPos getClientReceiverTargetPos() {
        return this.receivingSender;
    }

    @Override
    public double getReceiverTipDistancePx() {
        return MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX;
    }

    @Override
    public @Nullable Vec3 getClientBeamTargetPoint(double timeSeconds) {
        if (this.receivingSender == null) {
            return null;
        }
        return MercuryFluxClientAim.receiverLensWorld(this, timeSeconds);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.removeLegacyWireEndpoint();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);
        this.removeLegacyWireEndpoint();
    }

    /**
     * Relays used to be wire endpoints and logistics leaf nodes. Existing worlds may still have a wire attached to
     * this position; remove it, return the wire as an item and drop the old relay node from the logistics graph.
     * Old saved leaf node fields are ignored by the relay so it is never left disabled by a former wand toggle.
     */
    private void removeLegacyWireEndpoint() {
        var level = this.level;
        if (level == null || level.isClientSide()) {
            return;
        }
        var removedWires = Wires.get(level).removeWiresFor(this.getBlockPos());
        if (removedWires > 0) {
            Block.popResource(level, this.getBlockPos(), new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));
        }
        Logistics.get().remove(GlobalPos.of(level.dimension(), this.getBlockPos()));
    }

    @Override
    public void tickServer() {
        super.tickServer();
        var level = this.getLevel();
        if (level != null && !level.isClientSide()) {
            this.updateReceiving(level.getGameTime());
        }
    }

    @Override
    public void onFluxReceivedFrom(BlockPos senderPos, long gameTime) {
        var level = this.getLevel();
        if (level == null || level.isClientSide() || senderPos.equals(this.getBlockPos())) {
            return;
        }
        this.senderActivity.put(senderPos, gameTime);
        if (this.receivingSender == null || !this.isSenderActive(this.receivingSender, gameTime)) {
            this.selectReceivingSender(gameTime);
        }
    }

    public @Nullable BlockPos getReceivingSenderPos() {
        return this.receivingSender;
    }

    private void updateReceiving(long gameTime) {
        if (!this.receiverRestored) {
            this.receiverRestored = true;
            if (this.receivingSender != null) {
                if (this.isSenderLinked(this.receivingSender)) {
                    //Keep the sender across reloads; if it actually stopped, the normal grace expiry applies.
                    this.senderActivity.put(this.receivingSender, gameTime);
                } else {
                    this.setReceivingSender(null);
                }
            }
        }
        this.senderActivity.entrySet().removeIf(entry ->
                !this.isSenderLinked(entry.getKey()) || gameTime - entry.getValue() > RECEIVER_GRACE_TICKS);
        if (this.receivingSender != null && !this.isSenderActive(this.receivingSender, gameTime)) {
            this.selectReceivingSender(gameTime);
        }
    }

    private void selectReceivingSender(long gameTime) {
        BlockPos best = null;
        for (var entry : this.senderActivity.entrySet()) {
            if (gameTime - entry.getValue() > RECEIVER_GRACE_TICKS || !this.isSenderLinked(entry.getKey())) {
                continue;
            }
            if (best == null || entry.getKey().compareTo(best) < 0) {
                best = entry.getKey();
            }
        }
        this.setReceivingSender(best);
    }

    private boolean isSenderActive(BlockPos senderPos, long gameTime) {
        Long lastReceived = this.senderActivity.get(senderPos);
        return lastReceived != null
                && gameTime - lastReceived <= RECEIVER_GRACE_TICKS
                && this.isSenderLinked(senderPos);
    }

    private boolean isSenderLinked(BlockPos senderPos) {
        Level level = this.getLevel();
        if (level == null || !level.hasChunkAt(senderPos)) {
            return false;
        }
        if (level.getBlockEntity(senderPos) instanceof MercuryFluxBeamEndpoint sender) {
            return this.getBlockPos().equals(sender.getBeamTargetPos());
        }
        return false;
    }

    private void setReceivingSender(@Nullable BlockPos senderPos) {
        if (Objects.equals(this.receivingSender, senderPos)) {
            return;
        }
        this.receivingSender = senderPos;
        if (this.level != null && !this.level.isClientSide()) {
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.receivingSender != null) {
            output.putLong("receivingSender", this.receivingSender.asLong());
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.receivingSender = input.getLong("receivingSender").map(BlockPos::of).orElse(null);
        this.senderActivity.clear();
        this.receiverRestored = false;
    }

    @Override
    public void writeNetwork(ValueOutput output) {
        super.writeNetwork(output);
        if (this.receivingSender != null) {
            output.putLong("receivingSender", this.receivingSender.asLong());
        }
    }

    @Override
    public void readNetwork(ValueInput input) {
        super.readNetwork(input);
        this.receivingSender = input.getLong("receivingSender").map(BlockPos::of).orElse(null);
    }
}
