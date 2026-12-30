// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverClientAim;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Renders the GeckoLib mercury flux receiver with its active texture/glowmask and animation while receiving. The head
 * turns toward the feeding sender (clamped to 60 degrees); the lens stays at the block centre, so incoming beams end
 * there.
 */
public class MercuryFluxReceiverRenderer extends ApparatusGeoBlockRenderer<MercuryFluxReceiverBlockEntity> {

    private static final DataTicket<Vector3f> HEAD_ROTATION =
            DataTicket.create("theurgy_receiver_head_rotation", Vector3f.class);
    private static final Vector3f ROTATION_PIVOT = new Vector3f(0.0F, 0.5F, 0.0F);

    public MercuryFluxReceiverRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("mercury_flux_receiver", "mercury_flux_receiver_active"),
                MercuryFluxReceiverBlockEntity::isActive,
                true,
                false,
                false);
    }

    @Override
    protected Direction getBlockStateDirection(MercuryFluxReceiverBlockEntity animatable) {
        BlockState state = animatable.getBlockState();
        return state.hasProperty(MercuryFluxReceiverBlock.FACING)
                ? state.getValue(MercuryFluxReceiverBlock.FACING)
                : null;
    }

    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<RenderState> passInfo, PoseStack poseStack) {
        Direction facing = passInfo.getGeckolibData(DIRECTION_FACING);
        if (facing == null || facing == Direction.UP) {
            return;
        }
        Quaternionf turn = MercuryFluxTransporterGeometry.rotationFor(facing);
        poseStack.translate(ROTATION_PIVOT.x, ROTATION_PIVOT.y, ROTATION_PIVOT.z);
        poseStack.mulPose(turn);
        poseStack.translate(-ROTATION_PIVOT.x, -ROTATION_PIVOT.y, -ROTATION_PIVOT.z);
    }

    @Override
    public void addRenderData(MercuryFluxReceiverBlockEntity animatable, Void relatedObject,
                              RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        Level level = animatable.getLevel();
        double now = level != null ? level.getGameTime() + partialTick : 0.0;
        Quaternionf head = MercuryFluxReceiverClientAim.headOrientation(animatable, now / 20.0);
        renderState.addGeckolibData(HEAD_ROTATION, MercuryFluxAim.toGeckoLibEuler(head));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Vector3f head = renderPassInfo.getGeckolibData(HEAD_ROTATION);
        if (head != null) {
            snapshots.ifPresent("head", snapshot -> snapshot.setRotation(head.x, head.y, head.z));
        }
    }
}
