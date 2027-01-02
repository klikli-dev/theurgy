// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.PrincipleIconRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusBoneTintLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the digestion vessel with its tinted Y-scaled {@code liquid} bone, glass overlay,
 * and the selected target salt domain icon flat on its north-facing front plate.
 */
public class DigestionVesselRenderer extends ApparatusGeoBlockRenderer<DigestionVesselBlockEntity> {

    private static final DataTicket<Float> LIQUID_FILL = DataTicket.create("theurgy_digestion_liquid_fill", Float.class);
    private static final DataTicket<Integer> LIQUID_COLOR = DataTicket.create("theurgy_digestion_liquid_color", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/digestion_vessel_glass.png");

    /**
     * Placement for the front icon panel (x 5..11, y 1..7, surface z 0.9), the same as the salt and mercury vessels.
     */
    private static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 4.0F / 16.0F, 0.8F / 16.0F, 5.5F / 16.0F);

    private final ItemModelResolver itemModelResolver;

    public DigestionVesselRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("digestion_vessel"), be -> be.isApparatusActive(), false, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.withRenderLayer(new ApparatusBoneTintLayer<>(this, "liquid", LIQUID_FILL, LIQUID_COLOR));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public RenderState createRenderState() {
        return new VesselRenderState();
    }

    @Override
    public void addRenderData(DigestionVesselBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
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

    @Override
    public void extractRenderState(DigestionVesselBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof VesselRenderState vesselState) {
            SaltDomain target = blockEntity.getTargetDomain();
            vesselState.facing = blockEntity.getBlockState().hasProperty(DigestionVesselBlock.FACING)
                    ? blockEntity.getBlockState().getValue(DigestionVesselBlock.FACING)
                    : Direction.NORTH;
            vesselState.hasIcon = PrincipleIconRenderer.extract(
                    this.itemModelResolver,
                    vesselState.iconState,
                    target != null ? PrincipleLookup.itemFor(target) : null,
                    blockEntity.getLevel(),
                    (int) blockEntity.getBlockPos().asLong()
            );
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof VesselRenderState vesselState) {
            PrincipleIconRenderer.submit(
                    vesselState.iconState,
                    vesselState.hasIcon,
                    false,
                    vesselState.facing,
                    ICON_PLACEMENT,
                    state.lightCoords,
                    poseStack,
                    submitNodeCollector
            );
        }
    }

    public static class VesselRenderState extends RenderState {
        public final ItemStackRenderState iconState = new ItemStackRenderState();
        public boolean hasIcon = false;
        public Direction facing = Direction.NORTH;
    }
}
