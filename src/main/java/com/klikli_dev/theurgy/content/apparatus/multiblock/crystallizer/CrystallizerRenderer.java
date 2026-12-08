// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.jspecify.annotations.Nullable;

/**
 * Renders the crystallizer apparatus block, progressively revealing crystal chunks as crystallization advances.
 */
public class CrystallizerRenderer extends ApparatusGeoBlockRenderer<CrystallizerBlockEntity> {

    private static final DataTicket<Integer> CRYSTAL_STAGE = DataTicket.create("theurgy_crystallizer_stage", Integer.class);

    public CrystallizerRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.staticModel("crystallizer"), be -> false, false, false, false);
    }

    @Override
    public void addRenderData(CrystallizerBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(CRYSTAL_STAGE, animatable.getCrystalStage());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        int stage = renderPassInfo.renderState().getOrDefaultGeckolibData(CRYSTAL_STAGE, 0);
        for (int i = 1; i <= CrystallizerBlockEntity.MAX_CRYSTAL_STAGES; i++) {
            if (i > stage) {
                snapshots.ifPresent("crystal_chunk_" + i, bone -> bone.skipRender(true));
            }
        }
    }
}
