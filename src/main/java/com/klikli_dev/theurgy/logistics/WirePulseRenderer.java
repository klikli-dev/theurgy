// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.render.ClientTicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the small glowing pulses travelling along logistics wires for active transfers. Flux uses the existing
 * continuous looping pulses; item and fluid transfers draw a single short pulse per transfer from source to
 * destination in the connector effect palettes.
 */
public final class WirePulseRenderer {

    private static final WirePulseRenderer INSTANCE = new WirePulseRenderer();
    private static final Identifier PULSE_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_glow.png");
    private static final float TRANSFER_PULSE_TICKS = 10.0F;
    private static final int ITEM_EDGE = 0xFF9A2E;
    private static final int ITEM_CORE = 0xFFF1C9;
    private static final int FLUID_EDGE = 0x46E8B4;
    private static final int FLUID_CORE = 0xDDFFF2;

    private WirePulseRenderer() {
    }

    public static WirePulseRenderer get() {
        return INSTANCE;
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!ClientConfig.get().rendering.enableWireFluxPulses.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        float partialTick = ClientTicks.getPartialTicksHandlePause();
        List<WirePulseManager.ActivePath> paths = WirePulseManager.get().activePaths(minecraft.level, partialTick);
        if (paths.isEmpty()) {
            return;
        }

        var bufferSource = minecraft.renderBuffers().bufferSource();
        var poseStack = event.getPoseStack();
        var camera = minecraft.getEntityRenderDispatcher().camera.position();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);

        RenderType renderType = RenderTypes.entityTranslucent(PULSE_TEXTURE);
        var buffer = bufferSource.getBuffer(renderType);
        double time = minecraft.level.getGameTime() + partialTick;
        var pose = poseStack.last();

        for (WirePulseManager.ActivePath path : paths) {
            List<Vec3> polyline = buildPolyline(minecraft, path.nodes());
            if (polyline.size() < 2) {
                continue;
            }
            double totalLength = WireSlackHelper.polylineLength(polyline);
            if (totalLength < 0.05) {
                continue;
            }
            if (path.resource() == LogisticsResourceType.MERCURY_FLUX) {
                this.renderFluxPulses(buffer, pose, polyline, totalLength, time, path, camera);
            } else {
                this.renderTransferPulse(buffer, pose, polyline, totalLength, path, camera);
            }
        }

        poseStack.popPose();
        bufferSource.endBatch(renderType);
    }

    private void renderFluxPulses(VertexConsumer buffer, PoseStack.Pose pose, List<Vec3> polyline,
                                  double totalLength, double time, WirePulseManager.ActivePath path, Vec3 camera) {
        int pulses = Mth.clamp((int) Math.round(totalLength / 2.5), 1, 4);
        double phase = (time * 0.075) % 1.0;
        for (int i = 0; i < pulses; i++) {
            double fraction = (phase + (double) i / pulses) % 1.0;
            Vec3 position = WireSlackHelper.pointAlong(polyline, totalLength, fraction * totalLength);
            float pulsePulse = 0.75F + 0.25F * Mth.sin((float) (time * 0.5 + i * 2.1));
            float size = (0.085F + 0.015F * pulsePulse) * (0.8F + 0.2F * path.fade());
            addGlowQuad(buffer, pose, position, camera, size, path.fade(), pulsePulse);
        }
    }

    private void renderTransferPulse(VertexConsumer buffer, PoseStack.Pose pose, List<Vec3> polyline,
                                     double totalLength, WirePulseManager.ActivePath path, Vec3 camera) {
        float progress = Mth.clamp(path.pulseAge() / TRANSFER_PULSE_TICKS, 0.0F, 1.0F);
        float fade = path.fade();
        if (path.pulseAge() > TRANSFER_PULSE_TICKS) {
            fade *= Mth.clamp(1.0F - (path.pulseAge() - TRANSFER_PULSE_TICKS) / 3.0F, 0.0F, 1.0F);
        }
        if (fade <= 0.001F) {
            return;
        }
        Vec3 position = WireSlackHelper.pointAlong(polyline, totalLength, progress * totalLength);
        int edgeColor = path.resource() == LogisticsResourceType.ITEM ? ITEM_EDGE : FLUID_EDGE;
        int coreColor = path.resource() == LogisticsResourceType.ITEM ? ITEM_CORE : FLUID_CORE;
        float size = 0.115F * (0.8F + 0.2F * fade);
        float coreSize = 0.060F * (0.8F + 0.2F * fade);
        addColoredQuad(buffer, pose, position, camera, size, fade, edgeColor, 0.75F);
        addColoredQuad(buffer, pose, position, camera, coreSize, fade, coreColor, 1.0F);
    }

    private static List<Vec3> buildPolyline(Minecraft minecraft, List<BlockPos> nodes) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i + 1 < nodes.size(); i++) {
            BlockPos a = nodes.get(i);
            BlockPos b = nodes.get(i + 1);
            if (!minecraft.level.hasChunkAt(a) || !minecraft.level.hasChunkAt(b)) {
                return List.of();
            }
            if (findWire(a, b) == null) {
                continue;
            }
            Vec3 start = WireAttachments.resolve(minecraft.level, a);
            Vec3 end = WireAttachments.resolve(minecraft.level, b);
            Vec3[] segment = WireSlackHelper.getDirectedInterpolatedPoints(start, end);
            for (int j = 0; j < segment.length; j++) {
                if (j == 0 && !points.isEmpty()) {
                    continue;
                }
                points.add(segment[j]);
            }
        }
        return points;
    }

    private static Wire findWire(BlockPos a, BlockPos b) {
        return WireRenderer.get().findWire(a, b);
    }

    private static void addGlowQuad(VertexConsumer buffer, PoseStack.Pose pose, Vec3 center,
                                    Vec3 camera, float size, float fade, float brightness) {
        int alpha = Mth.clamp(Math.round(210 * fade * brightness), 0, 255);
        int red = Mth.clamp(Math.round(150 * brightness + 80), 0, 255);
        int green = 240;
        int blue = 255;
        addQuad(buffer, pose, center, camera, size, red, green, blue, alpha);
    }

    private static void addColoredQuad(VertexConsumer buffer, PoseStack.Pose pose, Vec3 center, Vec3 camera,
                                       float size, float fade, int color, float brightness) {
        int alpha = Mth.clamp(Math.round(220 * fade * brightness), 0, 255);
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        addQuad(buffer, pose, center, camera, size, red, green, blue, alpha);
    }

    private static void addQuad(VertexConsumer buffer, PoseStack.Pose pose, Vec3 center, Vec3 camera,
                                float size, int red, int green, int blue, int alpha) {
        Vec3 forward = camera.subtract(center);
        if (forward.lengthSqr() < 1.0e-8) {
            forward = new Vec3(0.0, 1.0, 0.0);
        } else {
            forward = forward.normalize();
        }
        Vec3 up = Math.abs(forward.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
        Vec3 right = forward.cross(up).normalize();
        Vec3 trueUp = right.cross(forward).normalize();

        Vec3 a = center.add(right.scale(-size)).add(trueUp.scale(-size));
        Vec3 b = center.add(right.scale(size)).add(trueUp.scale(-size));
        Vec3 c = center.add(right.scale(size)).add(trueUp.scale(size));
        Vec3 d = center.add(right.scale(-size)).add(trueUp.scale(size));

        putVertex(buffer, pose, a, 0.0F, 1.0F, red, green, blue, alpha, forward);
        putVertex(buffer, pose, b, 1.0F, 1.0F, red, green, blue, alpha, forward);
        putVertex(buffer, pose, c, 1.0F, 0.0F, red, green, blue, alpha, forward);
        putVertex(buffer, pose, d, 0.0F, 0.0F, red, green, blue, alpha, forward);
        //Back face for render types with culling.
        putVertex(buffer, pose, d, 0.0F, 0.0F, red, green, blue, alpha, forward.scale(-1));
        putVertex(buffer, pose, c, 1.0F, 0.0F, red, green, blue, alpha, forward.scale(-1));
        putVertex(buffer, pose, b, 1.0F, 1.0F, red, green, blue, alpha, forward.scale(-1));
        putVertex(buffer, pose, a, 0.0F, 1.0F, red, green, blue, alpha, forward.scale(-1));
    }

    private static void putVertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 pos,
                                  float u, float v, int r, int g, int b, int a, Vec3 normal) {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
