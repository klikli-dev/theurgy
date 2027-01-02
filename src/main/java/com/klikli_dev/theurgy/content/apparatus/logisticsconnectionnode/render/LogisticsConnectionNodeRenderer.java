// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.render;

import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * GeckoLib renderer for {@link LogisticsConnectionNodeBlockEntity}. Follows the {@link LogisticsConnectionNodeBlock#ACTIVE}
 * blockstate for texture and glowmask (alpha 170 in the glowmask blends via {@code AutoGlowingGeoLayer}'s translucent
 * emissive pipeline for a ~10/15 orb glow).
 */
public class LogisticsConnectionNodeRenderer extends ApparatusGeoBlockRenderer<LogisticsConnectionNodeBlockEntity> {

    private static final Vector3f ROTATION_PIVOT = new Vector3f(0.0F, 0.5F, 0.0F);

    public LogisticsConnectionNodeRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("logistics_connector_node", "logistics_connector_node_active"),
                LogisticsConnectionNodeBlockEntity::isActive,
                true, false, false);
    }

    @Override
    protected @Nullable Direction getBlockStateDirection(LogisticsConnectionNodeBlockEntity animatable) {
        BlockState state = animatable.getBlockState();
        return state.hasProperty(LogisticsConnectionNodeBlock.FACING)
                ? state.getValue(LogisticsConnectionNodeBlock.FACING)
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
}
