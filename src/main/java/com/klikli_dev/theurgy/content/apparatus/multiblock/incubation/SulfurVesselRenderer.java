// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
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
 * Renders the sulfur vessel with its glass overlay, fill-level sulfur mound tinted by the locked aspect,
 * and flat principle icon on its front face.
 */
public class SulfurVesselRenderer extends ApparatusGeoBlockRenderer<SulfurVesselBlockEntity> {

    private static final DataTicket<Integer> FILL_STAGE = DataTicket.create("theurgy_sulfur_vessel_fill", Integer.class);
    private static final DataTicket<Integer> TINT_COLOR = DataTicket.create("theurgy_sulfur_vessel_tint", Integer.class);
    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/sulfur_vessel_glass.png");

    /** Placement recessed inside icon_plate of sulfur_vessel.geo.json (plate origin [-3,1,-7.1] size [6,6,0.6]). */
    private static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 4.0F / 16.0F, 0.8F / 16.0F, 5.5F / 16.0F);

    private final ItemModelResolver itemModelResolver;

    public SulfurVesselRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("sulfur_vessel"), be -> be.isApparatusActive(), false, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.withRenderLayer(new PrincipleContentTintLayer<>(this, "sulfur_", FILL_STAGE, TINT_COLOR));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public RenderState createRenderState() {
        return new VesselRenderState();
    }

    @Override
    public void addRenderData(SulfurVesselBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(FILL_STAGE, animatable.getFillStage());
        renderState.addGeckolibData(TINT_COLOR, animatable.getTintColor());
    }

    @Override
    public void extractRenderState(SulfurVesselBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof VesselRenderState vesselState) {
            SulfurAspect locked = blockEntity.getLocked();
            vesselState.facing = blockEntity.getBlockState().hasProperty(PrincipleStorageBlock.FACING)
                    ? blockEntity.getBlockState().getValue(PrincipleStorageBlock.FACING)
                    : Direction.NORTH;
            vesselState.dimmed = locked != null && blockEntity.getStoredCount() == 0;
            vesselState.hasIcon = PrincipleIconRenderer.extract(
                    this.itemModelResolver,
                    vesselState.iconState,
                    locked != null ? PrincipleLookup.itemFor(locked) : null,
                    blockEntity.getLevel(),
                    (int) blockEntity.getBlockPos().asLong()
            );
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Hide all sulfur fill bones from the untinted main pass; PrincipleContentTintLayer draws the active one.
        for (int i = 1; i <= IncubationConstants.MAX_FILL_STAGE; i++) {
            snapshots.ifPresent("sulfur_" + i, bone -> bone.skipRender(true));
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof VesselRenderState vesselState) {
            PrincipleIconRenderer.submit(
                    vesselState.iconState,
                    vesselState.hasIcon,
                    vesselState.dimmed,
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
        public boolean dimmed = false;
        public Direction facing = Direction.NORTH;
    }
}
