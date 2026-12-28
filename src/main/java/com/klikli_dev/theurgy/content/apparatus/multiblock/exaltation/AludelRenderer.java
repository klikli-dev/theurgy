// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation;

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
 * Renders the aludel with its active texture and glowmask, the tinted and fill-scaled {@code mercury} bone,
 * and the glass overlay from {@code aludel_glass.png}.
 */
public class AludelRenderer extends ApparatusGeoBlockRenderer<AludelBlockEntity> {

    private static final DataTicket<Float> MERCURY_FILL = DataTicket.create("theurgy_aludel_mercury_fill", Float.class);
    private static final DataTicket<Integer> MERCURY_COLOR = DataTicket.create("theurgy_aludel_mercury_color", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/aludel_glass.png");

    public AludelRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("aludel", "aludel_active"),
                be -> be.getBlockState().hasProperty(AludelBlock.ACTIVE) && be.getBlockState().getValue(AludelBlock.ACTIVE),
                true, false, false);
        this.withRenderLayer(new ApparatusBoneTintLayer<>(this, "mercury", MERCURY_FILL, MERCURY_COLOR));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public void addRenderData(AludelBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(MERCURY_FILL, animatable.getMercuryFill());
        renderState.addGeckolibData(MERCURY_COLOR, animatable.getMercuryColor());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Hide the mercury bone from the untinted main pass; ApparatusBoneTintLayer draws it tinted and fill-scaled.
        snapshots.ifPresent("mercury", bone -> bone.skipRender(true));
        // Without mercury there is nothing to evaporate; also avoids showing beads during the stop transition.
        float fill = renderPassInfo.renderState().getOrDefaultGeckolibData(MERCURY_FILL, 0.0F);
        if (fill <= 0.001F) {
            for (int i = 1; i <= 6; i++) {
                snapshots.ifPresent("vapour_" + i, bone -> bone.skipRender(true));
            }
        }
    }
}
