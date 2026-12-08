// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageRequestApparatusHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.gui.GuiLayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Crosshair HUD for multiblock apparatus blocks and brass pipes, modeled after Principia Magica's CrosshairHud.
 */
public class ApparatusHud implements GuiLayer {

    private static final ApparatusHud INSTANCE = new ApparatusHud();
    private static final int REQUEST_INTERVAL_TICKS = 5;
    private static final int OFFSET_X = 10;
    private static final int OFFSET_Y = 6;

    private @Nullable BlockPos currentPos;
    private ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.EMPTY;
    private int nextRequestTick;

    public static ApparatusHud get() {
        return INSTANCE;
    }

    public static boolean isApparatusTarget(Block block) {
        return block instanceof ApparatusBlock || block instanceof BrassPipeBlock;
    }

    public void tick(Minecraft minecraft) {
        if (!this.canRun(minecraft)) {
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
                    -1.0F,
                    java.util.Optional.empty()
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

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!this.canRun(minecraft) || this.currentPos == null || this.snapshot.isEmpty()) {
            return;
        }

        BlockPos lookedAtPos = this.getLookedAtPos(minecraft.hitResult);
        if (!this.currentPos.equals(lookedAtPos)) {
            return;
        }

        List<ApparatusInfoRow> rows = new ArrayList<>();
        rows.add(ApparatusInfoRow.plain(this.snapshot.title()));

        if (!this.snapshot.hasController()) {
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.no_controller"), ApparatusInfoRow.NEUTRAL_COLOR));
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.debug_hint"), ApparatusInfoRow.NEUTRAL_COLOR));
        } else if (!this.snapshot.valid()) {
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.invalid"), ApparatusInfoRow.PROBLEM_COLOR));
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.debug_hint"), ApparatusInfoRow.NEUTRAL_COLOR));
        } else {
            rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.valid"), ApparatusInfoRow.VALID_COLOR));
            if (this.snapshot.progress() >= 0.0F) {
                int percent = Math.round(this.snapshot.progress() * 100.0F);
                rows.add(ApparatusInfoRow.withBar(
                        Component.translatable("theurgy.apparatus.hud.progress", percent),
                        this.snapshot.progress(),
                        ApparatusInfoRow.PROGRESS_COLOR
                ));
            }
            this.snapshot.blocker().ifPresent(blocker ->
                    rows.add(ApparatusInfoRow.colored(blocker, ApparatusInfoRow.WARNING_COLOR)));
        }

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

    private boolean canRun(Minecraft minecraft) {
        return !minecraft.options.hideGui
                && minecraft.player != null
                && minecraft.level != null
                && minecraft.screen == null
                && !minecraft.player.isSpectator()
                && ClientConfig.get().rendering.enableInWorldHUD.get();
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
