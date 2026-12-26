// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server-computed summary shown in the apparatus crosshair HUD.
 */
public record ApparatusHudSnapshot(
        Component title,
        boolean hasController,
        boolean valid,
        float progress,
        Optional<Component> blocker,
        BlockContents contents
) {

    public static final ApparatusHudSnapshot EMPTY = new ApparatusHudSnapshot(
            Component.empty(), false, false, -1.0F, Optional.empty(), BlockContents.EMPTY
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ApparatusHudSnapshot> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, ApparatusHudSnapshot::title,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::hasController,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::valid,
            ByteBufCodecs.FLOAT, ApparatusHudSnapshot::progress,
            ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), ApparatusHudSnapshot::blocker,
            BlockContents.STREAM_CODEC, ApparatusHudSnapshot::contents,
            ApparatusHudSnapshot::new
    );

    public boolean isEmpty() {
        return this.title.getString().isEmpty();
    }

    public static ApparatusHudSnapshot gather(LevelReader level, BlockPos lookedAt) {
        BlockPos pos = ApparatusNetwork.resolveNodePos(level, lookedAt);
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        ApparatusNetwork network = ApparatusNetwork.scan(level, pos);

        BlockPos bestPos = null;
        for (List<BlockPos> positions : network.getControllers().values()) {
            for (BlockPos candidate : positions) {
                if (bestPos == null || candidate.compareTo(bestPos) < 0) {
                    bestPos = candidate;
                }
            }
        }

        if (bestPos == null || !(level.getBlockEntity(bestPos) instanceof ApparatusControllerBlockEntity controller)) {
            Optional<Component> error = findLookedAtError(level, network, pos, null, false);
            return new ApparatusHudSnapshot(blockName, false, false, -1.0F, error, contents);
        }

        var status = controller.evaluate(network);
        Component title = Component.translatable("theurgy.apparatus.hud.title_with_block",
                controller.getMachineType().displayName(),
                blockName.copy().withStyle(ChatFormatting.GOLD));
        if (!status.valid()) {
            Optional<Component> error = findLookedAtError(level, network, pos, controller, false);
            return new ApparatusHudSnapshot(title, true, false, -1.0F, error, contents);
        }

        float progress = controller.getOverallCraftingProgress(network);
        Optional<Component> blocker = findLookedAtError(level, network, pos, controller, true);
        return new ApparatusHudSnapshot(title, true, true, progress, blocker, contents);
    }

    private static Optional<Component> findLookedAtError(
            LevelReader level,
            ApparatusNetwork network,
            BlockPos pos,
            @Nullable ApparatusControllerBlockEntity controller,
            boolean valid
    ) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ApparatusBlock apparatus
                && apparatus.requiresPipeConnection()
                && !ApparatusNetwork.hasDirectPipe(level, pos)) {
            return Optional.of(Component.translatable("theurgy.apparatus.hud.error.needs_pipe"));
        }

        if (controller != null) {
            for (ApparatusMachineType.AdjacencyRule rule : controller.getMachineType().adjacencyRules()) {
                if (network.getPartsWithRole(rule.source()).contains(pos)
                        && !network.getPartsWithRole(rule.target()).contains(pos.relative(rule.direction()))) {
                    return Optional.of(Component.translatable("theurgy.apparatus.hud.error.adjacency",
                            rule.target().displayName(), rule.direction().getSerializedName()));
                }
            }
        }

        BlockEntity be = level.getBlockEntity(pos);
        MotionContext context = new MotionContext(level, network);
        List<MotionEngine> engines = MotionPool.engines(level, network);
        MotionPool.Result lastMotion = controller != null
                ? controller.getLastMotion()
                : ApparatusDiagnostics.findStandaloneMotion(level, network);

        if (be instanceof BellowsBlockEntity bellows) {
            var bellowsStatus = bellows.getStatus(engines);
            if (bellowsStatus == BellowsBlockEntity.Status.NO_HEATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.bellows.no_heater"));
            }
            if (bellowsStatus == BellowsBlockEntity.Status.NO_MOTION) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.bellows.no_motion"));
            }
        } else if (be instanceof PumpBlockEntity pump) {
            if (pump.getStatus(context) == PumpBlockEntity.Status.NO_SOURCE) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.pump.no_source"));
            }
        } else if (be instanceof BoilerBlockEntity boiler) {
            var boilerStatus = boiler.getStatus(context);
            if (boilerStatus == BoilerBlockEntity.Status.NO_HEATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.boiler.no_heater"));
            }
            if (boilerStatus == BoilerBlockEntity.Status.NO_WATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.boiler.no_water"));
            }
        } else if (be instanceof SteamEngineBlockEntity steamEngine) {
            if (steamEngine.getAvailableMotion(context) <= 0
                    && (context.boilers().isEmpty() || (lastMotion != null && lastMotion.demand() > 0))) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.steam_engine.no_steam"));
            }
        } else if (be instanceof MercurialEngineBlockEntity mercurialEngine) {
            if (mercurialEngine.getPedestal() == null) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.mercurial_engine.no_pedestal"));
            }
            if (mercurialEngine.getAvailableMotion(context) <= 0) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.mercurial_engine.no_flux"));
            }
        } else if (be instanceof GrinderBlockEntity grinder) {
            ItemStack incompatible = grinder.getIncompatibleItem();
            if (!incompatible.isEmpty() && controller != null) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.grinder.incompatible_item",
                        incompatible.getHoverName(), controller.getMachineType().displayName()));
            }
            if (grinder.hasWork() && (engines.isEmpty() || grinder.getMotionRatio() <= 0)) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.grinder.no_motion"));
            }
        } else if (be instanceof CentrifugeMotorBlockEntity motor) {
            if (motor.isStackComplete() && (engines.isEmpty() || (motor.isDemandingMotion(network) && motor.getMotionRatio() <= 0))) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.centrifuge_motor.no_motion"));
            }
        }

        if (controller != null && valid) {
            return controller.getHudBlocker(network, pos);
        }
        return Optional.empty();
    }

    private static BlockContents gatherBlockContents(LevelReader levelReader, BlockPos pos) {
        if (!(levelReader instanceof Level level)) {
            return BlockContents.EMPTY;
        }

        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);

        List<ItemStack> items = new ArrayList<>();
        if (be instanceof GrinderBlockEntity grinder) {
            addMergedItem(items, ItemUtil.getStack(grinder.input, 0));
            addMergedItem(items, grinder.getGround());
        } else if (be instanceof CalcinationKilnBlockEntity kiln) {
            var cap = kiln.getItemCapability();
            if (cap != null) {
                for (int i = 0; i < cap.size(); i++) {
                    addMergedItem(items, ItemUtil.getStack(cap, i));
                }
            } else {
                addMergedItem(items, ItemUtil.getStack(kiln.input, 0));
            }
        } else {
            var itemHandler = level.getCapability(CapabilityRegistry.ITEM_HANDLER, pos, state, be, null);
            if (itemHandler != null) {
                for (int i = 0; i < itemHandler.size(); i++) {
                    addMergedItem(items, ItemUtil.getStack(itemHandler, i));
                }
            }
        }

        List<FluidEntry> fluids = new ArrayList<>();
        var fluidHandler = level.getCapability(CapabilityRegistry.FLUID_HANDLER, pos, state, be, null);
        if (fluidHandler != null) {
            int tanks = FluidStorageHelper.getTanks(fluidHandler);
            for (int i = 0; i < tanks; i++) {
                FluidStack fluid = FluidStorageHelper.getFluidInTank(fluidHandler, i);
                int capacity = FluidStorageHelper.getTankCapacity(fluidHandler, i);
                Optional<Component> emptyLabel = Optional.empty();
                if (be instanceof BoilerBlockEntity) {
                    if (i == BoilerBlockEntity.STEAM_SLOT) {
                        emptyLabel = Optional.of(FluidRegistry.STEAM.get().getFluidType().getDescription());
                    } else if (i == BoilerBlockEntity.WATER_SLOT) {
                        emptyLabel = Optional.of(Fluids.WATER.getFluidType().getDescription());
                    }
                }
                fluids.add(new FluidEntry(fluid.isEmpty() ? FluidStack.EMPTY : fluid.copy(), capacity, emptyLabel));
            }
        }

        Optional<FluxEntry> mercuryFlux = Optional.empty();
        var fluxHandler = level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, be, null);
        if (fluxHandler != null && fluxHandler.getCapacityAsInt() > 0) {
            mercuryFlux = Optional.of(new FluxEntry(fluxHandler.getAmountAsInt(), fluxHandler.getCapacityAsInt()));
        }

        return new BlockContents(items, fluids, mercuryFlux);
    }

    private static void addMergedItem(List<ItemStack> items, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            ItemStack existing = items.get(i);
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
                return;
            }
        }
        items.add(stack.copy());
    }

    public record FluidEntry(FluidStack fluid, int capacity, Optional<Component> emptyLabel) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluidEntry> STREAM_CODEC = StreamCodec.composite(
                FluidStack.OPTIONAL_STREAM_CODEC, FluidEntry::fluid,
                ByteBufCodecs.VAR_INT, FluidEntry::capacity,
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), FluidEntry::emptyLabel,
                FluidEntry::new
        );
    }

    public record FluxEntry(int amount, int capacity) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluxEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FluxEntry::amount,
                ByteBufCodecs.VAR_INT, FluxEntry::capacity,
                FluxEntry::new
        );
    }

    public record BlockContents(List<ItemStack> items, List<FluidEntry> fluids, Optional<FluxEntry> mercuryFlux) {
        public static final BlockContents EMPTY = new BlockContents(List.of(), List.of(), Optional.empty());

        public static final StreamCodec<RegistryFriendlyByteBuf, BlockContents> STREAM_CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), BlockContents::items,
                FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), BlockContents::fluids,
                ByteBufCodecs.optional(FluxEntry.STREAM_CODEC), BlockContents::mercuryFlux,
                BlockContents::new
        );
    }
}
