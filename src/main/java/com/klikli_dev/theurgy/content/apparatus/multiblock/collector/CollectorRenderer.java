// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.collector;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders the GeckoLib collector vault and, when non-empty, previews the stored item inside the open chamber.
 */
public class CollectorRenderer extends GeoBlockRenderer<CollectorBlockEntity, CollectorRenderer.RenderState> {

    private final ItemModelResolver itemModelResolver;

    public CollectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("collector"));
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(
            CollectorBlockEntity blockEntity,
            RenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);

        ItemStack displayItem = blockEntity.getDisplayItem();
        if (!displayItem.isEmpty()) {
            this.itemModelResolver.updateForTopItem(
                    state.displayItem,
                    displayItem,
                    ItemDisplayContext.FIXED,
                    blockEntity.getLevel(),
                    null,
                    (int) blockEntity.getBlockPos().asLong()
            );
            long gameTime = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() : 0L;
            state.spinDegrees = (gameTime + partialTick) * 2.0F;
        }
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<RenderState> renderPassInfo, OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
        ApparatusGeoBlockRenderer.submitCrumblingOverlay(renderPassInfo, renderTasks, renderType);
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);

        if (!state.displayItem.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.45F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.spinDegrees));
            poseStack.scale(0.42F, 0.42F, 0.42F);
            state.displayItem.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public final ItemStackRenderState displayItem = new ItemStackRenderState();
        public float spinDegrees;

        @Override
        public <D> void addGeckolibData(DataTicket<D> dataTicket, D data) {
            this.dataMap.put(dataTicket, data);
        }

        @Override
        public boolean hasGeckolibData(DataTicket<?> dataTicket) {
            return this.dataMap.containsKey(dataTicket);
        }

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.dataMap;
        }
    }
}
