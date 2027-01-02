// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.util.GeckoLibUtil;
import com.google.common.base.Suppliers;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SelectorItemIconLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * BlockItem for GeckoLib apparatus blocks, supporting configurable scale and optional custom render layers.
 */
public class ApparatusGeoBlockItem extends BlockItem implements GeoItem {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier;
    private final boolean alwaysGlowing;
    private final boolean translucent;
    private final float scale;
    private final Set<String> hiddenBones;
    private final Map<String, Float> boneRotations;
    private final @Nullable Consumer<GeoItemRenderer<ApparatusGeoBlockItem>> rendererCustomizer;

    public ApparatusGeoBlockItem(
            Block block,
            Properties properties,
            Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier,
            boolean alwaysGlowing,
            boolean translucent
    ) {
        this(block, properties, modelSupplier, alwaysGlowing, translucent, 1.0F, Set.of(), null);
    }

    public ApparatusGeoBlockItem(
            Block block,
            Properties properties,
            Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier,
            boolean alwaysGlowing,
            boolean translucent,
            float scale,
            @Nullable Consumer<GeoItemRenderer<ApparatusGeoBlockItem>> rendererCustomizer
    ) {
        this(block, properties, modelSupplier, alwaysGlowing, translucent, scale, Set.of(), rendererCustomizer);
    }

    public ApparatusGeoBlockItem(
            Block block,
            Properties properties,
            Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier,
            boolean alwaysGlowing,
            boolean translucent,
            float scale,
            Set<String> hiddenBones,
            @Nullable Consumer<GeoItemRenderer<ApparatusGeoBlockItem>> rendererCustomizer
    ) {
        this(block, properties, modelSupplier, alwaysGlowing, translucent, scale, hiddenBones, Map.of(), rendererCustomizer);
    }

    public ApparatusGeoBlockItem(
            Block block,
            Properties properties,
            Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier,
            boolean alwaysGlowing,
            boolean translucent,
            float scale,
            Set<String> hiddenBones,
            Map<String, Float> boneRotations,
            @Nullable Consumer<GeoItemRenderer<ApparatusGeoBlockItem>> rendererCustomizer
    ) {
        super(block, properties);
        this.modelSupplier = modelSupplier;
        this.alwaysGlowing = alwaysGlowing;
        this.translucent = translucent;
        this.scale = scale;
        this.hiddenBones = hiddenBones;
        this.boneRotations = boneRotations;
        this.rendererCustomizer = rendererCustomizer;
    }

    public static ApparatusGeoBlockItem simple(Block block, Properties properties, String name) {
        return new ApparatusGeoBlockItem(block, properties, () -> ApparatusGeoModel.single(name), false, false);
    }

    /**
     * Selector item: shows a sample principle icon on the icon panel of the item model, so the salt and mercury
     * selectors can be told apart in the inventory.
     */
    public static ApparatusGeoBlockItem selector(Block block, Properties properties, String name, Item sampleIconItem) {
        return new ApparatusGeoBlockItem(block, properties, () -> ApparatusGeoModel.single(name), false, false, 1.0F,
                Set.of(), Map.of(),
                r -> r.withRenderLayer(new SelectorItemIconLayer<>(r, sampleIconItem)));
    }

    public static ApparatusGeoBlockItem glowing(Block block, Properties properties, String name) {
        return new ApparatusGeoBlockItem(block, properties, () -> ApparatusGeoModel.single(name), true, false);
    }

    public static ApparatusGeoBlockItem withGlass(Block block, Properties properties, String name) {
        return new ApparatusGeoBlockItem(block, properties, () -> ApparatusGeoModel.single(name), false, false, 1.0F,
                r -> r.withRenderLayer(new ApparatusGlassLayer<>(r)));
    }

    /**
     * Glass item whose model reuses the textures of another model, e.g. the pedestal of a split apparatus.
     */
    public static ApparatusGeoBlockItem withGlassSharedTexture(Block block, Properties properties, String modelName, String textureName,
                                                               String activeTextureName, Identifier glassTexture) {
        return new ApparatusGeoBlockItem(block, properties,
                () -> ApparatusGeoModel.sharedTexture(modelName, textureName, activeTextureName, false), false, false, 1.0F, Set.of(),
                r -> r.withRenderLayer(new ApparatusGlassLayer<>(r, glassTexture)));
    }

    public static ApparatusGeoBlockItem withGlassAndHiddenBones(Block block, Properties properties, String name, Set<String> hiddenBones) {
        return new ApparatusGeoBlockItem(block, properties, () -> ApparatusGeoModel.single(name), false, false, 1.0F, hiddenBones,
                r -> r.withRenderLayer(new ApparatusGlassLayer<>(r)));
    }

    @Override
    public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllerRegistrar) {
        // Items do not play animations in inventory
    }

    @Override
    public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private final Supplier<GeoItemRenderer<ApparatusGeoBlockItem>> renderer = Suppliers.memoize(() -> {
                ApparatusGeoItemRenderer r = new ApparatusGeoItemRenderer(
                        ApparatusGeoBlockItem.this.modelSupplier.get(),
                        ApparatusGeoBlockItem.this.alwaysGlowing,
                        ApparatusGeoBlockItem.this.translucent,
                        ApparatusGeoBlockItem.this.scale,
                        ApparatusGeoBlockItem.this.hiddenBones,
                        ApparatusGeoBlockItem.this.boneRotations
                );
                if (ApparatusGeoBlockItem.this.rendererCustomizer != null) {
                    ApparatusGeoBlockItem.this.rendererCustomizer.accept(r);
                }
                return r;
            });

            @Override
            public @Nullable GeoItemRenderer<ApparatusGeoBlockItem> getGeoItemRenderer() {
                return this.renderer.get();
            }
        });
    }

    private static class ApparatusGeoItemRenderer extends GeoItemRenderer<ApparatusGeoBlockItem> {
        private final boolean translucent;
        private final Set<String> hiddenBones;
        private final Map<String, Float> boneRotations;

        private ApparatusGeoItemRenderer(GeoModel<ApparatusGeoBlockItem> model, boolean alwaysGlowing, boolean translucent,
                                         float scale, Set<String> hiddenBones, Map<String, Float> boneRotations) {
            super(model);
            this.translucent = translucent;
            this.hiddenBones = hiddenBones;
            this.boneRotations = boneRotations;
            if (scale != 1.0F) {
                this.withScale(scale);
            }
            if (alwaysGlowing) {
                this.withRenderLayer(new AutoGlowingGeoLayer<>(this));
            }
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            super.adjustModelBonesForRender(renderPassInfo, snapshots);
            for (String bone : this.hiddenBones) {
                snapshots.ifPresent(bone, snapshot -> snapshot.skipRender(true));
            }
            this.boneRotations.forEach((bone, rotationRad) ->
                    snapshots.ifPresent(bone, snapshot -> snapshot.setRotZ(rotationRad)));
        }

        @Override
        public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
            if (this.scaleWidth != 1.0F) {
                renderPassInfo.poseStack().translate(this.scaleWidth / 0.5 - 0.5, -0.1, this.scaleWidth / 0.5 - 0.5);
            } else {
                renderPassInfo.poseStack().translate(0.5F, 0.0F, 0.5F);
            }
        }

        @Override
        public @Nullable RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
            return this.translucent ? RenderTypes.entityTranslucent(texture) : super.getRenderType(renderState, texture);
        }
    }
}
