// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.RegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.render.FluidRenderer;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageRequestApparatusHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Crosshair HUD for multiblock apparatus blocks, brass pipes and logistics wire endpoints, modeled after Principia
 * Magica's CrosshairHud.
 */
public class ApparatusHud implements GuiLayer {

    private static final ApparatusHud INSTANCE = new ApparatusHud();
    private static final int REQUEST_INTERVAL_TICKS = 5;
    private static final int OFFSET_X = 10;
    private static final int OFFSET_Y = 6;
    private static final int LAVA_BAR_COLOR = 0xFFD96415;

    private @Nullable BlockPos currentPos;
    private ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.EMPTY;
    private int nextRequestTick;

    public static ApparatusHud get() {
        return INSTANCE;
    }

    public static boolean isApparatusTarget(Block block) {
        return block instanceof ApparatusBlock || block instanceof ApparatusPipe
                || block instanceof PulleyBlock || block instanceof AxleBlock || block instanceof GearboxBlock
                || block instanceof CrucibleBlock || block instanceof HandCrankBlock
                || block instanceof MercuryFluxTransporterBlock || block instanceof MercuryFluxReceiverBlock
                || block instanceof HasWireEndPoint;
    }

    public ApparatusHudSnapshot getSnapshotFor(BlockPos pos) {
        return this.currentPos != null && this.currentPos.equals(pos) ? this.snapshot : ApparatusHudSnapshot.EMPTY;
    }

    public void tick(Minecraft minecraft) {
        if (!this.shouldPoll(minecraft)) {
            this.clear();
            return;
        }

        BlockPos lookedAtPos = this.getLookedAtPos(minecraft.hitResult);
        if (lookedAtPos == null || !isApparatusTarget(minecraft.level.getBlockState(lookedAtPos).getBlock())) {
            this.clear();
            return;
        }

        if (!lookedAtPos.equals(this.currentPos)) {
            this.currentPos = lookedAtPos;
            this.snapshot = new ApparatusHudSnapshot(
                    minecraft.level.getBlockState(lookedAtPos).getBlock().getName(),
                    false,
                    false,
                    false,
                    -1.0F,
                    Optional.empty(),
                    ApparatusHudSnapshot.BlockContents.EMPTY,
                    ApparatusHudSnapshot.PartStatus.NONE
            );
            this.nextRequestTick = 0;
        }

        if (minecraft.player.tickCount >= this.nextRequestTick) {
            Networking.sendToServer(new MessageRequestApparatusHud(this.currentPos));
            this.nextRequestTick = minecraft.player.tickCount + REQUEST_INTERVAL_TICKS;
        }
    }

    public void acceptServerSnapshot(BlockPos pos, ApparatusHudSnapshot snapshot) {
        if (this.currentPos != null && this.currentPos.equals(pos)) {
            this.snapshot = snapshot;
        }
    }

    public static List<ApparatusInfoRow> buildRows(ApparatusHudSnapshot snapshot, @Nullable Level level, @Nullable BlockPos pos, boolean includeTitle) {
        List<ApparatusInfoRow> rows = new ArrayList<>();
        if (includeTitle) {
            rows.add(ApparatusInfoRow.plain(snapshot.title()));
        }

        if (snapshot.standalone()) {
            //parts that work without a machine: their own status, the group they reach, and their extra lines
            if (snapshot.progress() >= 0.0F) {
                int percent = Math.round(snapshot.progress() * 100.0F);
                rows.add(ApparatusInfoRow.withBar(
                        Component.translatable("theurgy.apparatus.hud.progress", percent),
                        snapshot.progress(),
                        ApparatusInfoRow.PROGRESS_COLOR
                ));
            }
            snapshot.standaloneRows().forEach(row -> rows.add(ApparatusInfoRow.colored(row.text(), row.color())));
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.debug_hint"), ApparatusInfoRow.NEUTRAL_COLOR));
        } else if (!snapshot.hasController()) {
            boolean isRegulator = isRegulator(level, pos);
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.not_connected"), ApparatusInfoRow.WARNING_COLOR));
            snapshot.blocker().ifPresent(blocker ->
                    rows.add(ApparatusInfoRow.colored(blocker, ApparatusInfoRow.WARNING_COLOR)));
            if (isRegulator) {
                addRegulatorStatusAndHints(rows, snapshot, true, level, pos);
            } else {
                rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.debug_hint"), ApparatusInfoRow.NEUTRAL_COLOR));
            }
        } else if (!snapshot.valid()) {
            boolean isRegulator = isRegulator(level, pos);
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.invalid"), ApparatusInfoRow.PROBLEM_COLOR));
            snapshot.blocker().ifPresent(blocker ->
                    rows.add(ApparatusInfoRow.colored(blocker, ApparatusInfoRow.PROBLEM_COLOR)));
            if (isRegulator) {
                addRegulatorStatusAndHints(rows, snapshot, true, level, pos);
            } else {
                snapshot.part().status().ifPresent(status ->
                        rows.add(ApparatusInfoRow.colored(status, ApparatusInfoRow.NEUTRAL_COLOR)));
                snapshot.part().extra().ifPresent(extra ->
                        rows.add(ApparatusInfoRow.colored(extra, ApparatusInfoRow.NEUTRAL_COLOR)));
                rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.debug_hint"), ApparatusInfoRow.NEUTRAL_COLOR));
            }
        } else {
            boolean isRegulator = isRegulator(level, pos);
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.valid"), ApparatusInfoRow.VALID_COLOR));
            if (snapshot.progress() >= 0.0F) {
                int percent = Math.round(snapshot.progress() * 100.0F);
                rows.add(ApparatusInfoRow.withBar(
                        Component.translatable("theurgy.apparatus.hud.progress", percent),
                        snapshot.progress(),
                        ApparatusInfoRow.PROGRESS_COLOR
                ));
            }
            if (isRegulator) {
                addRegulatorStatusAndHints(rows, snapshot, false, level, pos);
            } else {
                snapshot.part().status().ifPresent(status ->
                        rows.add(ApparatusInfoRow.colored(status, ApparatusInfoRow.NEUTRAL_COLOR)));
                snapshot.part().extra().ifPresent(extra ->
                        rows.add(ApparatusInfoRow.colored(extra, ApparatusInfoRow.NEUTRAL_COLOR)));
                snapshot.part().rows().forEach(row ->
                        rows.add(ApparatusInfoRow.colored(row.text(), row.color())));
            }
            snapshot.blocker().ifPresent(blocker ->
                    rows.add(ApparatusInfoRow.colored(blocker, ApparatusInfoRow.WARNING_COLOR)));
        }

        ApparatusHudSnapshot.BlockContents contents = snapshot.contents();
        for (ApparatusHudSnapshot.FluidEntry entry : contents.fluids()) {
            if (entry.fluid().isEmpty()) {
                Component text = entry.emptyLabel().isPresent()
                        ? Component.translatable("theurgy.apparatus.hud.fluid", entry.emptyLabel().get(), 0, entry.capacity())
                        : Component.translatable("theurgy.apparatus.hud.fluid_empty", entry.capacity());
                rows.add(ApparatusInfoRow.withBar(text, 0.0F, ApparatusInfoRow.NEUTRAL_COLOR));
            } else {
                float fraction = entry.capacity() > 0 ? entry.fluid().getAmount() / (float) entry.capacity() : 0.0F;
                int color = resolveFluidBarColor(entry.fluid(), level, pos);
                rows.add(ApparatusInfoRow.withBar(
                        Component.translatable("theurgy.apparatus.hud.fluid",
                                entry.fluid().getHoverName(), entry.fluid().getAmount(), entry.capacity()),
                        fraction,
                        color
                ));
            }
        }

        contents.mercuryFlux().ifPresent(flux -> {
            float fraction = flux.capacity() > 0 ? flux.amount() / (float) flux.capacity() : 0.0F;
            Component label = flux.blocks() > 0
                    ? Component.translatable("theurgy.apparatus.hud.mercury_flux_bank", flux.amount(), flux.capacity(), flux.blocks())
                    : Component.translatable("theurgy.apparatus.hud.mercury_flux", flux.amount(), flux.capacity());
            rows.add(ApparatusInfoRow.withBar(
                    label,
                    fraction,
                    ApparatusInfoRow.FLUX_COLOR
            ));
        });

        for (ItemStack stack : contents.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            Component label = stack.getCount() > 1
                    ? Component.translatable("theurgy.apparatus.hud.item_count", stack.getHoverName(), stack.getCount())
                    : stack.getHoverName();
            rows.add(ApparatusInfoRow.withItem(stack, label));
        }

        return rows;
    }

    private static boolean isRegulator(@Nullable Level level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockState(pos).getBlock() instanceof RegulatorBlock;
    }

    private static void addRegulatorStatusAndHints(List<ApparatusInfoRow> rows, ApparatusHudSnapshot snapshot,
                                                   boolean includeDebugHint, @Nullable Level level, @Nullable BlockPos pos) {
        snapshot.part().status().ifPresent(status ->
                rows.add(ApparatusInfoRow.colored(status, ApparatusInfoRow.TEXT_COLOR)));
        String prefix = "theurgy.apparatus.incubation.hud.regulator_hint";
        List<String> suffixes = List.of("set", "dial", "clear");
        if (level != null && pos != null && level.getBlockState(pos).getBlock() instanceof RegulatorBlock regulator) {
            prefix = regulator.hudHintPrefix();
            suffixes = regulator.hudHintSuffixes();
        }
        for (String suffix : suffixes) {
            rows.add(ApparatusInfoRow.colored(
                    Component.translatable(prefix + "." + suffix),
                    ApparatusInfoRow.HINT_COLOR));
        }
        if (includeDebugHint) {
            rows.add(ApparatusInfoRow.colored(
                    Component.translatable(prefix + ".debug"),
                    ApparatusInfoRow.HINT_COLOR));
        }
    }

    private static int resolveFluidBarColor(FluidStack fluid, @Nullable Level level, @Nullable BlockPos pos) {
        int color = level instanceof BlockAndTintGetter tintGetter && pos != null
                ? FluidRenderer.getFluidColor(fluid, tintGetter, pos)
                : FluidRenderer.getFluidColor(fluid);
        if (color == 0xFFFFFFFF && fluid.is(Tags.Fluids.LAVA)) {
            return LAVA_BAR_COLOR;
        }
        return color;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!this.canRender(minecraft) || this.currentPos == null || this.snapshot.isEmpty()) {
            return;
        }

        BlockPos lookedAtPos = this.getLookedAtPos(minecraft.hitResult);
        if (!this.currentPos.equals(lookedAtPos)) {
            return;
        }

        List<ApparatusInfoRow> rows = buildRows(this.snapshot, minecraft.level, this.currentPos, true);

        Font font = minecraft.font;
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        int maxWidth = screenWidth - 2 * ApparatusInfoPanel.EDGE_MARGIN;
        ApparatusInfoPanel.Layout layout = ApparatusInfoPanel.layout(font, rows, maxWidth);
        if (layout.height() == 0) {
            return;
        }

        int anchorX = screenWidth / 2 + OFFSET_X;
        int anchorY = screenHeight / 2 + OFFSET_Y;
        layout.draw(graphics, ApparatusInfoPanel.clampX(anchorX, layout.width(), screenWidth), anchorY);
    }

    private boolean shouldPoll(Minecraft minecraft) {
        var rendering = ClientConfig.get().rendering;
        return !minecraft.options.hideGui
                && minecraft.player != null
                && minecraft.level != null
                && minecraft.screen == null
                && !minecraft.player.isSpectator()
                && (rendering.enableApparatusCrosshairHUD.get() || rendering.enableApparatusJadeInfo.get());
    }

    private boolean canRender(Minecraft minecraft) {
        return this.shouldPoll(minecraft)
                && ClientConfig.get().rendering.enableApparatusCrosshairHUD.get();
    }

    private void clear() {
        this.currentPos = null;
        this.snapshot = ApparatusHudSnapshot.EMPTY;
        this.nextRequestTick = 0;
    }

    private @Nullable BlockPos getLookedAtPos(@Nullable HitResult hitResult) {
        if (hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == HitResult.Type.BLOCK) {
            return blockHitResult.getBlockPos();
        }
        return null;
    }
}
