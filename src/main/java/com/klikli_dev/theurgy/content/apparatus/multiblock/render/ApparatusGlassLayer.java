// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders a translucent glass overlay pass over any GeckoLib apparatus model using a matching
 * {@code <model>_glass.png} texture (same size and UV layout, alpha 0 everywhere except glass).
 * <p>
 * Submitted in order bucket {@value #RENDER_ORDER} so it always renders after internal fluid/gas
 * contents submitted in order buckets 0 to 2. Uses {@link RenderPassInfo#renderPosed(Runnable)}
 * so animated bone transforms are followed, and {@link RenderTypes#apparatusGlass(Identifier)}
 * for world lighting, double-sided per-face lighting, alpha cutout (&lt; 26 discarded), and
 * depth-test without depth-write.
 * <p>
 * Opt in from any {@code GeoBlockRenderer} or {@code GeoItemRenderer} by calling
 * {@code this.withRenderLayer(new ApparatusGlassLayer<>(this))}.
 */
public class ApparatusGlassLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    /**
     * Order bucket after internal fluid/gas contents (which render in orders 0..2).
     */
    public static final int RENDER_ORDER = 10;

    private static final Map<Identifier, Identifier> GLASS_TEXTURE_CACHE = new ConcurrentHashMap<>();

    private final @Nullable Identifier glassTextureOverride;

    public ApparatusGlassLayer(GeoRenderer<T, O, R> renderer) {
        this(renderer, null);
    }

    /**
     * Creates a glass layer using an explicit glass texture instead of deriving
     * {@code <base>_glass.png} from the renderer's current texture. Useful for models with lit or
     * active base texture variants that share a single glass texture.
     */
    public ApparatusGlassLayer(GeoRenderer<T, O, R> renderer, @Nullable Identifier glassTexture) {
        super(renderer);
        this.glassTextureOverride = glassTexture;
    }

    public static Identifier glassTexture(Identifier baseTexture) {
        return GLASS_TEXTURE_CACHE.computeIfAbsent(baseTexture, texture -> {
            String path = texture.getPath();
            if (path.endsWith(".png")) {
                return texture.withPath(path.substring(0, path.length() - 4) + "_glass.png");
            }
            return texture.withPath(path + "_glass");
        });
    }

    @Override
    protected Identifier getTextureResource(R renderState) {
        if (this.glassTextureOverride != null) {
            return this.glassTextureOverride;
        }
        return glassTexture(this.renderer.getTextureLocation(renderState));
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
        if (!renderPassInfo.willRender() || renderPassInfo.model().isMissingno()) {
            return;
        }

        Identifier texture = this.getTextureResource(renderPassInfo.renderState());
        RenderType renderType = RenderTypes.apparatusGlass(texture);
        int packedLight = renderPassInfo.packedLight();
        int packedOverlay = renderPassInfo.packedOverlay();
        int renderColor = renderPassInfo.renderColor();

        renderTasks.order(RENDER_ORDER).submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, vertexConsumer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, vertexConsumer, packedLight, packedOverlay, renderColor));
            poseStack.popPose();
        });
    }
}
