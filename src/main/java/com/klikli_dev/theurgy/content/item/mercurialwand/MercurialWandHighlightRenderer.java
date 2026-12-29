// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.mercurialwand;

import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.render.BlockOverlays;
import com.klikli_dev.theurgy.content.render.Color;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.klikli_dev.theurgy.content.render.cube.CubeModel;
import com.klikli_dev.theurgy.content.render.cube.CubeModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Highlights the currently accessed side (yellow) and the next side (green) on the target block behind a connector
 * while the player aims at it with the Mercurial Wand.
 */
public final class MercurialWandHighlightRenderer {

    private MercurialWandHighlightRenderer() {
    }

    public static void renderBlockHighlight(BlockHitResult rayTraceResult, PoseStack ps,
                                            MultiBufferSource.BufferSource bufferSource, Camera camera) {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.level() == null) {
            return;
        }
        if (rayTraceResult.getType() != BlockHitResult.Type.BLOCK) {
            return;
        }
        var blockEntity = player.level().getBlockEntity(rayTraceResult.getBlockPos());
        if (!(blockEntity instanceof LogisticsSideConfigurable sideConfigurable)) {
            return;
        }

        BlockPos targetPos = sideConfigurable.targetPos();
        Direction current = sideConfigurable.currentTargetSide();
        Direction next = LogisticsConnectorSideCycler.nextTargetSide(sideConfigurable);
        if (current == next) {
            next = null;
        }

        Vec3 viewPosition = camera.position();
        ps.pushPose();
        ps.translate(targetPos.getX() - viewPosition.x, targetPos.getY() - viewPosition.y, targetPos.getZ() - viewPosition.z);
        renderSide(ps, bufferSource, camera, current, Color.YELLOW.getRGB());
        if (next != null) {
            renderSide(ps, bufferSource, camera, next, Color.GREEN.getRGB());
        }
        ps.popPose();
    }

    private static void renderSide(PoseStack ps, MultiBufferSource.BufferSource bufferSource, Camera camera,
                                   Direction side, int color) {
        CubeModelRenderer.renderCube(
                CubeModel.getOverlayModel(side, BlockOverlays.WHITE), ps,
                bufferSource.getBuffer(RenderTypes.translucentCullNoDepthBlockSheet()),
                color, Brightness.FULL_BRIGHT.pack(), OverlayTexture.NO_OVERLAY,
                CubeModelRenderer.FaceDisplay.FRONT, camera);
    }
}
