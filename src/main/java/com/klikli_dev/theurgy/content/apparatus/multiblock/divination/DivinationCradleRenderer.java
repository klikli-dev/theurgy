// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.divination;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the divination cradle: base model with active texture and glowmask while resonating, glass bowl overlay,
 * per-lamp principle lighting, self-turning dial knobs matching the regulators, and the held divination rod.
 */
public class DivinationCradleRenderer extends ApparatusGeoBlockRenderer<DivinationCradleBlockEntity> {

    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/divination_cradle_glass.png");

    static final DataTicket<Integer> LAMPS = DataTicket.create("theurgy_divination_cradle_lamps", Integer.class);
    private static final DataTicket<Float> SALT_KNOB = DataTicket.create("theurgy_divination_cradle_salt_knob", Float.class);
    private static final DataTicket<Float> SULFUR_KNOB = DataTicket.create("theurgy_divination_cradle_sulfur_knob", Float.class);
    private static final DataTicket<Float> MERCURY_KNOB = DataTicket.create("theurgy_divination_cradle_mercury_knob", Float.class);

    private final ItemModelResolver itemModelResolver;

    public DivinationCradleRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("divination_cradle", "divination_cradle_active"),
                be -> be.getBlockState().hasProperty(DivinationCradleBlock.ACTIVE)
                        && be.getBlockState().getValue(DivinationCradleBlock.ACTIVE),
                true, false, false);
        this.itemModelResolver = context.itemModelResolver();
        this.withRenderLayer(new LampBoneLayer<>(this, LAMPS));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }

    @Override
    public CradleRenderState createRenderState() {
        return new CradleRenderState();
    }

    @Override
    public void addRenderData(DivinationCradleBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(LAMPS, animatable.getSyncedLamps());
        renderState.addGeckolibData(SALT_KNOB, animatable.getSaltKnobDegrees());
        renderState.addGeckolibData(SULFUR_KNOB, animatable.getSulfurKnobDegrees());
        renderState.addGeckolibData(MERCURY_KNOB, animatable.getMercuryKnobDegrees());
    }

    @Override
    public void extractRenderState(DivinationCradleBlockEntity blockEntity, RenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof CradleRenderState cradleState) {
            cradleState.facing = blockEntity.getBlockState().hasProperty(DivinationCradleBlock.FACING)
                    ? blockEntity.getBlockState().getValue(DivinationCradleBlock.FACING)
                    : Direction.NORTH;
            ItemStack rod = blockEntity.getRod();
            cradleState.hasRod = !rod.isEmpty();
            if (cradleState.hasRod) {
                this.itemModelResolver.updateForTopItem(
                        cradleState.rodState,
                        rod,
                        ItemDisplayContext.FIXED,
                        blockEntity.getLevel(),
                        null,
                        (int) blockEntity.getBlockPos().asLong()
                );
            } else {
                cradleState.rodState.clear();
            }
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Lamps are drawn per-lamp by LampBoneLayer, never by the main or glowmask pass.
        snapshots.ifPresent("lamp_salt", bone -> bone.skipRender(true));
        snapshots.ifPresent("lamp_sulfur", bone -> bone.skipRender(true));
        snapshots.ifPresent("lamp_mercury", bone -> bone.skipRender(true));

        float salt = renderPassInfo.renderState().getOrDefaultGeckolibData(SALT_KNOB, 180.0F) * Mth.DEG_TO_RAD;
        float sulfur = renderPassInfo.renderState().getOrDefaultGeckolibData(SULFUR_KNOB, 180.0F) * Mth.DEG_TO_RAD;
        float mercury = renderPassInfo.renderState().getOrDefaultGeckolibData(MERCURY_KNOB, 180.0F) * Mth.DEG_TO_RAD;
        snapshots.ifPresent("dial_salt", bone -> bone.setRotZ(salt));
        snapshots.ifPresent("dial_sulfur", bone -> bone.setRotZ(sulfur));
        snapshots.ifPresent("dial_mercury", bone -> bone.setRotZ(mercury));
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state instanceof CradleRenderState cradleState && cradleState.hasRod && !cradleState.rodState.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.0F, 0.5F);
            switch (cradleState.facing) {
                case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                case EAST -> poseStack.mulPose(Axis.YN.rotationDegrees(90.0F));
                default -> {
                }
            }
            poseStack.translate(0.0F, 12.4F / 16.0F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(-45.0F));
            poseStack.scale(0.75F, 0.75F, 0.75F);
            cradleState.rodState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(DivinationCradleBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).expandTowards(0.0, 1.25, 0.0);
    }

    public static class CradleRenderState extends RenderState {
        public final ItemStackRenderState rodState = new ItemStackRenderState();
        public boolean hasRod = false;
        public Direction facing = Direction.NORTH;
    }
}
