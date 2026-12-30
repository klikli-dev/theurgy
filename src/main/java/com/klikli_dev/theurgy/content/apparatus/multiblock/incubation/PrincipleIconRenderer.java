// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shared helper for rendering a principle item's icon flat on the north-facing front face
 * of the incubation vessels (salt, mercury, sulfur), the sulfur regulator, the digestion vessel and the crystallizer.
 * <p>
 * Coordinates are given in the north-facing local block frame (0..1) and rotated around the
 * block centre to match {@code facing} so icons appear upright and un-mirrored in all four facings.
 */
public final class PrincipleIconRenderer {

    private PrincipleIconRenderer() {
    }

    /**
     * Placement parameters in the block's north-facing local frame (units in block space 0..1).
     *
     * @param centerX   horizontal centre in block space (0.5 is centre)
     * @param centerY   vertical centre in block space
     * @param northZ    Z coordinate of the flat icon face on the north side (smaller Z is further north)
     * @param size      edge length of the rendered icon in block space (e.g. {@code 6.0F / 16.0F})
     */
    public record Placement(float centerX, float centerY, float northZ, float size) {
    }

    /**
     * Populates {@code target} with the top item model for {@code item}, or clears it if {@code item} is null.
     */
    public static boolean extract(
            ItemModelResolver resolver,
            ItemStackRenderState target,
            @Nullable Item item,
            @Nullable Level level,
            int seed
    ) {
        if (item == null) {
            target.clear();
            return false;
        }
        resolver.updateForTopItem(target, new ItemStack(item), ItemDisplayContext.FIXED, level, null, seed);
        return !target.isEmpty();
    }

    /**
     * Submits the extracted icon flat against the block's front face.
     * When {@code dimmed} is true, both sky and block light are scaled down to visually indicate an empty locked vessel.
     */
    public static void submit(
            ItemStackRenderState itemState,
            boolean hasIcon,
            boolean dimmed,
            Direction facing,
            Placement placement,
            int lightCoords,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        if (!hasIcon || itemState.isEmpty()) {
            return;
        }

        int renderLight = dimmed ? dimLight(lightCoords) : lightCoords;

        poseStack.pushPose();
        // Rotate around block centre from local north to the block's horizontal facing.
        poseStack.translate(0.5F, 0.0F, 0.5F);
        switch (facing) {
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case EAST -> poseStack.mulPose(Axis.YN.rotationDegrees(90.0F));
            default -> {
            }
        }
        poseStack.translate(-0.5F, 0.0F, -0.5F);

        poseStack.translate(placement.centerX(), placement.centerY(), placement.northZ());
        // The "fixed" display transform of generated items already turns their front to -Z (north), so another
        // half turn here would show the mirrored back.
        poseStack.scale(placement.size(), placement.size(), 0.002F);

        itemState.submit(poseStack, submitNodeCollector, renderLight, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private static int dimLight(int packedLight) {
        int block = (packedLight >> 4) & 0xF;
        int sky = (packedLight >> 20) & 0xF;
        int dimBlock = Math.max(0, Math.min(15, block / 3));
        int dimSky = Math.max(0, Math.min(15, sky / 3));
        return (dimSky << 20) | (dimBlock << 4);
    }
}
