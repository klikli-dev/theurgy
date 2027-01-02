// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.axle;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyPose;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Renders the axle with its holder fixed and its shaft turning with the shared angle of its whole line. The end bone
 * shows the coupling towards a pulley or gearbox, the plain link towards a collinear axle, and the cap otherwise.
 */
public class AxleRenderer extends ApparatusGeoBlockRenderer<AxleBlockEntity> {

    private static final DataTicket<Direction> SURFACE = DataTicket.create("theurgy_axle_surface", Direction.class);
    private static final DataTicket<Direction.Axis> AXIS = DataTicket.create("theurgy_axle_axis", Direction.Axis.class);

    public AxleRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.staticModel("axle"), be -> false, false, false, false);
    }

    @Override
    public void addRenderData(AxleBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        BlockState state = animatable.getBlockState();
        renderState.addGeckolibData(SURFACE, state.getValue(AxleBlock.SURFACE));
        renderState.addGeckolibData(AXIS, state.getValue(AxleBlock.AXIS));
    }

    @Override
    protected @Nullable Direction getBlockStateDirection(AxleBlockEntity animatable) {
        return null;
    }

    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<RenderState> passInfo, PoseStack poseStack) {
        Direction surface = passInfo.getGeckolibData(SURFACE);
        Direction.Axis axis = passInfo.getGeckolibData(AXIS);
        if (surface == null || axis == null) {
            return;
        }
        Quaternionf rotation = AxlePose.rotation(surface, axis);
        poseStack.translate(PulleyPose.PIVOT.x, PulleyPose.PIVOT.y, PulleyPose.PIVOT.z);
        poseStack.mulPose(rotation);
        poseStack.translate(-PulleyPose.PIVOT.x, -PulleyPose.PIVOT.y, -PulleyPose.PIVOT.z);
    }

    @Override
    public void preRenderPass(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        renderPassInfo.addBoneUpdater((info, snapshots) -> {
            BlockPos pos = info.renderState().blockPos;
            Level level = Minecraft.getInstance().level;
            if (pos == null || level == null) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof AxleBlock)) {
                return;
            }
            float angle = PulleyRenderer.axleLineAngle(level, pos, info.renderState().partialTick);
            snapshots.ifPresent("shaft", bone -> bone.setRotZ(angle));

            Direction.Axis axis = state.getValue(AxleBlock.AXIS);
            Direction positive = AxlePose.endDirection(axis, true);
            Direction negative = AxlePose.endDirection(axis, false);
            EndBone positiveBone = endBone(level, pos, axis, positive);
            EndBone negativeBone = endBone(level, pos, axis, negative);
            applyEnd(snapshots, "_b", positiveBone);
            applyEnd(snapshots, "_a", negativeBone);
        });
    }

    private enum EndBone {
        CAP, COUPLING, LINK
    }

    private static EndBone endBone(Level level, BlockPos pos, Direction.Axis axis, Direction endDirection) {
        BlockPos neighbour = pos.relative(endDirection);
        if (!level.hasChunkAt(neighbour)) {
            return EndBone.CAP;
        }
        BlockState state = level.getBlockState(neighbour);
        if (state.getBlock() instanceof PulleyBlock
                && state.getValue(PulleyBlock.FACING) == endDirection.getOpposite()) {
            return EndBone.COUPLING;
        }
        if (state.getBlock() instanceof GearboxBlock) {
            return EndBone.COUPLING;
        }
        if (state.getBlock() instanceof AxleBlock && state.getValue(AxleBlock.AXIS) == axis) {
            return EndBone.LINK;
        }
        return EndBone.CAP;
    }

    private static void applyEnd(BoneSnapshots snapshots, String suffix, EndBone bone) {
        snapshots.ifPresent("cap" + suffix, snapshot -> snapshot.skipRender(bone != EndBone.CAP));
        snapshots.ifPresent("coupling" + suffix, snapshot -> snapshot.skipRender(bone != EndBone.COUPLING));
        snapshots.ifPresent("link" + suffix, snapshot -> snapshot.skipRender(bone != EndBone.LINK));
    }

    @Override
    public AABB getRenderBoundingBox(AxleBlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(pos).inflate(1.0 / 16.0);
    }
}
