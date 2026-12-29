// SPDX-FileCopyrightText: 2020 Commoble
// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

//See upstream https://github.com/Commoble/morered/blob/HEAD/src/main/java/commoble/morered/client/WirePostRenderer.java

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.item.wire.WireItem;
import com.klikli_dev.theurgy.content.render.ClientTicks;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Set;

public class WireRenderer {

    private static final WireRenderer instance = new WireRenderer();
    private static final int WIRE_COLOR = 0xFFB87333;

    public Set<Wire> wires = Collections.synchronizedSet(new ObjectOpenHashSet<>());
    private final WireIndex index = new WireIndex();

    public static WireRenderer get() {
        return instance;
    }

    public void addWire(Wire wire) {
        if (this.wires.add(wire)) {
            this.index.add(wire);
        }
    }

    public void removeWire(Wire wire) {
        if (this.wires.remove(wire)) {
            this.index.remove(wire);
        }
    }

    public void clear() {
        this.wires.clear();
        this.index.clear();
    }

    /**
     * @return true if any wire ends at or starts from the given block position.
     */
    public boolean hasWireAt(BlockPos pos) {
        return this.index.hasWireAt(pos);
    }

    public Set<Wire> wiresAt(BlockPos pos) {
        return this.index.wiresAt(pos);
    }

    public @Nullable Wire findWire(BlockPos a, BlockPos b) {
        return this.index.findWire(a, b);
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        var minecraft = Minecraft.getInstance();
        var bufferSource = minecraft.renderBuffers().bufferSource();
        var poseStack = event.getPoseStack();
        float lineWidth = minecraft.getWindow().getAppropriateLineWidth() * ClientConfig.get().rendering.wireLineWidth.get();

        EntityRenderDispatcher erd = minecraft.getEntityRenderDispatcher();
        double renderPosX = erd.camera.position().x();
        double renderPosY = erd.camera.position().y();
        double renderPosZ = erd.camera.position().z();

        poseStack.pushPose();
        poseStack.translate(-renderPosX, -renderPosY, -renderPosZ);

        //we use lines() to avoid all the wires getting connected as it would happen with linestrip
        var renderType = ClientConfig.get().rendering.useSimpleWireRenderer.get()
                ? RenderTypes.lines()
                : RenderTypes.distanceLines();
        var buffer = bufferSource.getBuffer(renderType);
        for (var wire : this.wires) {
            poseStack.pushPose();
            poseStack.translate(wire.from().getX(), wire.from().getY(), wire.from().getZ());
            var from = WireAttachments.resolve(minecraft.level, wire.from());
            var to = WireAttachments.resolve(minecraft.level, wire.to());
            var origin = Vec3.atLowerCornerOf(wire.from());
            this.renderWire(buffer, poseStack, from.subtract(origin), to.subtract(origin), lineWidth, WIRE_COLOR, false);
            poseStack.popPose();
        }
        this.renderPreview(minecraft, poseStack, buffer, lineWidth);
        poseStack.popPose();
        bufferSource.endBatch(renderType);
        WirePulseRenderer.get().onRenderLevelStage(event);
    }

    private void renderPreview(Minecraft minecraft, PoseStack poseStack, VertexConsumer buffer, float lineWidth) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        var stack = minecraft.player.getMainHandItem();
        if (!(stack.getItem() instanceof WireItem wireItem)) {
            return;
        }
        var start = WireEndPoint.load(stack);
        if (start == null) {
            return;
        }

        Vec3 startPoint = WireAttachments.resolve(minecraft.level, start.pos());
        Vec3 endPoint;
        WireLinkState state;
        float partialTick = ClientTicks.getPartialTicksHandlePause();
        var hitResult = minecraft.hitResult;
        if (hitResult instanceof BlockHitResult blockHitResult
                && minecraft.level.getBlockState(blockHitResult.getBlockPos()).getBlock() instanceof HasWireEndPoint) {
            BlockPos targetPos = blockHitResult.getBlockPos();
            endPoint = WireAttachments.resolve(minecraft.level, targetPos);
            var existingWire = start.level().equals(minecraft.level.dimension())
                    ? this.findWire(start.pos(), targetPos) : null;
            state = WireLinkState.forEndpoint(start.level(), minecraft.level.dimension(), start.pos(), targetPos,
                    existingWire, wireItem.maxRange());
        } else {
            if (hitResult != null && hitResult.getType() != HitResult.Type.MISS) {
                endPoint = hitResult.getLocation();
            } else {
                endPoint = minecraft.player.getEyePosition(partialTick)
                        .add(minecraft.player.getViewVector(partialTick).scale(minecraft.player.blockInteractionRange()));
            }
            state = WireLinkState.forCursor(start.level(), minecraft.level.dimension(), start.pos(),
                    BlockPos.containing(endPoint), wireItem.maxRange());
        }

        int color = switch (state) {
            case CONNECT -> WIRE_COLOR;
            case REMOVE -> 0xFFFF3B30;
            case OUT_OF_RANGE, WRONG_DIMENSION, SAME_BLOCK -> 0xFFFF2020;
        };
        boolean dashed = state == WireLinkState.REMOVE;
        this.renderWire(buffer, poseStack, startPoint, endPoint, lineWidth, color, dashed);
    }

    private void renderWire(VertexConsumer vertexBuilder, PoseStack poseStack, Vec3 startPos, Vec3 endPos,
                            float lineWidth, int color, boolean dashed) {
        Vec3[] points = WireSlackHelper.getInterpolatedPoints(startPos, endPos);
        var pose = poseStack.last();
        for (int line = 0; line < points.length - 1; line++) {
            if (dashed && line % 2 == 1) {
                continue;
            }
            Vec3 firstPoint = points[line];
            Vec3 secondPoint = points[line + 1];

            Vec3 normal = secondPoint.subtract(firstPoint).normalize();
            Vec3 reverseNormal = firstPoint.subtract(secondPoint).normalize();

            vertexBuilder.addVertex(pose, (float) firstPoint.x(), (float) firstPoint.y(), (float) firstPoint.z())
                    .setColor(color)
                    .setNormal(pose, (float) normal.x(), (float) normal.y(), (float) normal.z())
                    .setLineWidth(lineWidth);

            vertexBuilder.addVertex(pose, (float) secondPoint.x(), (float) secondPoint.y(), (float) secondPoint.z())
                    .setColor(color)
                    .setNormal(pose, (float) reverseNormal.x(), (float) reverseNormal.y(), (float) reverseNormal.z())
                    .setLineWidth(lineWidth);
        }
    }
}
