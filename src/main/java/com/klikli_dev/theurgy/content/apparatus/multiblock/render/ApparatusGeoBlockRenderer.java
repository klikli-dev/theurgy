// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Shared GeckoLib block entity renderer for multiblock apparatus blocks.
 */
public class ApparatusGeoBlockRenderer<T extends BlockEntity & GeoBlockEntity>
        extends GeoBlockRenderer<T, ApparatusGeoBlockRenderer.RenderState> {

    private final Predicate<T> activePredicate;
    private final boolean translucent;

    public ApparatusGeoBlockRenderer(
            BlockEntityRendererProvider.Context context,
            ApparatusGeoModel<T> model,
            Predicate<T> activePredicate,
            boolean hasActiveGlowmask,
            boolean alwaysGlowing,
            boolean translucent
    ) {
        super(context, model);
        this.activePredicate = activePredicate;
        this.translucent = translucent;
        if (alwaysGlowing || hasActiveGlowmask) {
            this.withRenderLayer(new ConditionalGlowingGeoLayer(this, alwaysGlowing));
        }
    }

    public static <T extends BlockEntity & GeoBlockEntity> ApparatusGeoBlockRenderer<T> simple(
            BlockEntityRendererProvider.Context context,
            String name
    ) {
        return new ApparatusGeoBlockRenderer<>(context, ApparatusGeoModel.single(name), be -> false, false, false, false);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        renderState.addGeckolibData(ApparatusGeoModel.ACTIVE, this.activePredicate.test(animatable));
    }

    @Override
    public @Nullable RenderType getRenderType(RenderState renderState, Identifier texture) {
        return this.translucent ? RenderTypes.entityTranslucent(texture) : super.getRenderType(renderState, texture);
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();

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

    private class ConditionalGlowingGeoLayer extends AutoGlowingGeoLayer<T, Void, RenderState> {
        private final boolean alwaysGlowing;

        private ConditionalGlowingGeoLayer(GeoBlockRenderer<T, RenderState> renderer, boolean alwaysGlowing) {
            super(renderer);
            this.alwaysGlowing = alwaysGlowing;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!this.alwaysGlowing && !renderPassInfo.renderState().getOrDefaultGeckolibData(ApparatusGeoModel.ACTIVE, false)) {
                return;
            }
            super.submitRenderTask(renderPassInfo, renderTasks);
        }
    }
}
