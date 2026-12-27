/*
 * SPDX-FileCopyrightText: 2019 simibubi
 * SPDX-FileCopyrightText: 2023 klikli-dev
 *
 * SPDX-License-Identifier: MIT
 */

package com.klikli_dev.theurgy.content.render;

import com.klikli_dev.theurgy.content.fluid.SolventFluidType;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * See com.simibubi.create.foundation.fluid.FluidRenderer
 */
public class FluidRenderer {

    public static TextureAtlasSprite getFluidTexture(@NotNull FluidStack fluidStack, @NotNull FluidTextureType type) {
        FluidState fluidState = fluidStack.getFluid().defaultFluidState();
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
        var material = type == FluidTextureType.STILL ? model.stillMaterial() : model.flowingMaterial();
        return material.sprite();
    }

    public static int getFluidColor(@NotNull FluidStack fluidStack) {
        return getFluidColor(fluidStack, null, null);
    }

    public static int getFluidColor(@NotNull FluidStack fluidStack, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        FluidType fluidType = fluidStack.getFluid().getFluidType();
        FluidState fluidState = fluidStack.getFluid().defaultFluidState();
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
        var tintSource = FluidTintSources.of(model.tintSource());

        if (tintSource != null) {
            if (level != null && pos != null) {
                return tintSource.colorInWorld(fluidState, fluidState.createLegacyBlock(), level, pos);
            }

            return tintSource.colorAsStack(fluidStack);
        }

        if (fluidType instanceof SolventFluidType solventFluidType) {
            return solventFluidType.tint;
        }

        return 0xFFFFFFFF;
    }

    private static final Map<Identifier, Integer> TEXTURE_AVERAGES = new HashMap<>();

    /**
     * A representative colour for a fluid, as it actually looks: the average colour of the still
     * texture multiplied by the fluid's tint. Neither half is enough on its own: water and sal
     * ammoniac have grey textures whose colour comes from their tint (water's is biome-dependent,
     * sal ammoniac's is a constant), while lava has no tint at all and its colour is in the texture.
     * Falls back to the tint alone if the texture cannot be read.
     */
    public static int getRepresentativeColor(@NotNull FluidStack fluidStack, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        int tint = getFluidColor(fluidStack, level, pos);
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(fluidStack.getFluid().defaultFluidState());
        Integer average = TEXTURE_AVERAGES.computeIfAbsent(model.stillMaterial().sprite().contents().name(), FluidRenderer::averageStillTexture);
        if (average == null) {
            return tint;
        }
        int r = Math.round(((tint >> 16 & 0xFF) / 255.0F) * (average >> 16 & 0xFF));
        int g = Math.round(((tint >> 8 & 0xFF) / 255.0F) * (average >> 8 & 0xFF));
        int b = Math.round(((tint & 0xFF) / 255.0F) * (average & 0xFF));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static @Nullable Integer averageStillTexture(Identifier texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture).orElse(null);
        if (resource == null) {
            return null;
        }
        try (InputStream stream = resource.open()) {
            NativeImage image = NativeImage.read(stream);
            try {
                int width = image.getWidth();
                int height = image.getHeight();
                long r = 0, g = 0, b = 0;
                int count = 0;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int pixel = image.getPixel(x, y);
                        int alpha = pixel >>> 24 & 0xFF;
                        if (alpha == 0) {
                            continue;
                        }
                        // NativeImage pixels are ABGR
                        r += pixel & 0xFF;
                        g += pixel >> 8 & 0xFF;
                        b += pixel >> 16 & 0xFF;
                        count++;
                    }
                }
                if (count == 0) {
                    return null;
                }
                return (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
            } finally {
                image.close();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static VertexConsumer getFluidBuilder(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderTypes.fluid());
    }

    public static void renderFluidBox(FluidStack fluidStack, float xMin, float yMin, float zMin, float xMax, float yMax,
                                      float zMax, MultiBufferSource buffer, PoseStack ms, int light, boolean renderBottom) {
        renderFluidBox(fluidStack, xMin, yMin, zMin, xMax, yMax, zMax, getFluidBuilder(buffer), ms, light,
                renderBottom);
    }

    public static void renderFluidBox(FluidStack fluidStack, float xMin, float yMin, float zMin, float xMax, float yMax,
                                      float zMax, VertexConsumer builder, PoseStack ms, int light, boolean renderBottom) {
        Fluid fluid = fluidStack.getFluid();
        FluidType fluidAttributes = fluid.getFluidType();

        int color = getFluidColor(fluidStack);
        TextureAtlasSprite fluidTexture = getFluidTexture(fluidStack, FluidTextureType.STILL);
        int blockLightIn = (light >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, fluidAttributes.getLightLevel(fluidStack));
        light = (light & 0xF00000) | luminosity << 4;

        Vec3 center = new Vec3(xMin + (xMax - xMin) / 2, yMin + (yMax - yMin) / 2, zMin + (zMax - zMin) / 2);
        ms.pushPose();

        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN && !renderBottom)
                continue;

            boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            if (side.getAxis()
                    .isHorizontal()) {
                if (side.getAxis() == Direction.Axis.X) {
                    renderStillTiledFace(side, zMin, yMin, zMax, yMax, positive ? xMax : xMin, builder, ms, light,
                            color, fluidTexture);
                } else {
                    renderStillTiledFace(side, xMin, yMin, xMax, yMax, positive ? zMax : zMin, builder, ms, light,
                            color, fluidTexture);
                }
            } else {
                renderStillTiledFace(side, xMin, zMin, xMax, zMax, positive ? yMax : yMin, builder, ms, light, color,
                        fluidTexture);
            }
        }

        ms.popPose();
    }

    public static void renderStillTiledFace(Direction dir, float left, float down, float right, float up, float depth,
                                            VertexConsumer builder, PoseStack ms, int light, int color, TextureAtlasSprite texture) {
        FluidRenderer.renderTiledFace(dir, left, down, right, up, depth, builder, ms, light, color, texture, 1);
    }

    public static void renderTiledFace(Direction dir, float left, float down, float right, float up, float depth,
                                       VertexConsumer builder, PoseStack ms, int light, int color, TextureAtlasSprite texture, float textureScale) {
        boolean positive = dir.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean horizontal = dir.getAxis()
                .isHorizontal();
        boolean x = dir.getAxis() == Direction.Axis.X;

        float shrink = 0.0f;
        float centerU = texture.getU0() + (texture.getU1() - texture.getU0()) * 0.5f * textureScale;
        float centerV = texture.getV0() + (texture.getV1() - texture.getV0()) * 0.5f * textureScale;

        float f;
        float x2 = 0;
        float y2 = 0;
        float u1, u2;
        float v1, v2;
        for (float x1 = left; x1 < right; x1 = x2) {
            f = Mth.floor(x1);
            x2 = Math.min(f + 1, right);
            if (dir == Direction.NORTH || dir == Direction.EAST) {
                f = Mth.ceil(x2);
                u1 = texture.getU((f - x2) * 16 * textureScale);
                u2 = texture.getU((f - x1) * 16 * textureScale);
            } else {
                u1 = texture.getU((x1 - f) * 16 * textureScale);
                u2 = texture.getU((x2 - f) * 16 * textureScale);
            }
            u1 = Mth.lerp(shrink, u1, centerU);
            u2 = Mth.lerp(shrink, u2, centerU);
            for (float y1 = down; y1 < up; y1 = y2) {
                f = Mth.floor(y1);
                y2 = Math.min(f + 1, up);
                if (dir == Direction.UP) {
                    v1 = texture.getV((y1 - f) * 16 * textureScale);
                    v2 = texture.getV((y2 - f) * 16 * textureScale);
                } else {
                    f = Mth.ceil(y2);
                    v1 = texture.getV((f - y2) * 16 * textureScale);
                    v2 = texture.getV((f - y1) * 16 * textureScale);
                }
                v1 = Mth.lerp(shrink, v1, centerV);
                v2 = Mth.lerp(shrink, v2, centerV);

                if (horizontal) {
                    if (x) {
                        putVertex(builder, ms, depth, y2, positive ? x2 : x1, color, u1, v1, dir, light);
                        putVertex(builder, ms, depth, y1, positive ? x2 : x1, color, u1, v2, dir, light);
                        putVertex(builder, ms, depth, y1, positive ? x1 : x2, color, u2, v2, dir, light);
                        putVertex(builder, ms, depth, y2, positive ? x1 : x2, color, u2, v1, dir, light);
                    } else {
                        putVertex(builder, ms, positive ? x1 : x2, y2, depth, color, u1, v1, dir, light);
                        putVertex(builder, ms, positive ? x1 : x2, y1, depth, color, u1, v2, dir, light);
                        putVertex(builder, ms, positive ? x2 : x1, y1, depth, color, u2, v2, dir, light);
                        putVertex(builder, ms, positive ? x2 : x1, y2, depth, color, u2, v1, dir, light);
                    }
                } else {
                    putVertex(builder, ms, x1, depth, positive ? y1 : y2, color, u1, v1, dir, light);
                    putVertex(builder, ms, x1, depth, positive ? y2 : y1, color, u1, v2, dir, light);
                    putVertex(builder, ms, x2, depth, positive ? y2 : y1, color, u2, v2, dir, light);
                    putVertex(builder, ms, x2, depth, positive ? y1 : y2, color, u2, v1, dir, light);
                }
            }
        }
    }

    private static void putVertex(VertexConsumer builder, PoseStack ms, float x, float y, float z, int color, float u,
                                  float v, Direction face, int light) {

        Vec3i normal = face.getUnitVec3i();
        PoseStack.Pose peek = ms.last();
        int a = color >> 24 & 0xff;
        int r = color >> 16 & 0xff;
        int g = color >> 8 & 0xff;
        int b = color & 0xff;

        builder.addVertex(peek.pose(), x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(peek, normal.getX(), normal.getY(), normal.getZ());
    }

    public enum FluidTextureType {
        STILL,
        FLOWING
    }
}
