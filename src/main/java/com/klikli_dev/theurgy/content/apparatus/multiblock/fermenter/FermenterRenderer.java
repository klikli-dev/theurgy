// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusBoneTintLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Renders the fermenter with its tinted Y-scaled {@code liquid} bone and glass overlay.
 */
public class FermenterRenderer extends ApparatusGeoBlockRenderer<FermenterBlockEntity> {

    private static final DataTicket<Float> LIQUID_FILL = DataTicket.create("theurgy_fermenter_liquid_fill", Float.class);
    private static final DataTicket<Integer> LIQUID_COLOR = DataTicket.create("theurgy_fermenter_liquid_color", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/fermenter_glass.png");

    public FermenterRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("fermenter"), be -> be.isApparatusActive(), false, false, false);
        this.withRenderLayer(new ApparatusBoneTintLayer<>(this, "liquid", LIQUID_FILL, LIQUID_COLOR));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public void addRenderData(FermenterBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(LIQUID_FILL, animatable.getLiquidFill());
        renderState.addGeckolibData(LIQUID_COLOR, animatable.getLiquidColor());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Hide the liquid bone from the untinted main pass; ApparatusBoneTintLayer draws it tinted and Y-scaled.
        snapshots.ifPresent("liquid", bone -> bone.skipRender(true));
    }
}
