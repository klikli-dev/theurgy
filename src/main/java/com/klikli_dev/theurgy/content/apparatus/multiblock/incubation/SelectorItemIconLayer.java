// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;

/**
 * Renders a sample principle item icon on the selector panel of the selector inventory/held item, so the salt and
 * mercury selectors can be told apart outside the world. Placed blocks start empty.
 */
public class SelectorItemIconLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    private final Item sampleItem;
    private final ItemStackRenderState iconState = new ItemStackRenderState();

    public SelectorItemIconLayer(GeoRenderer<T, O, R> renderer, Item sampleItem) {
        super(renderer);
        this.sampleItem = sampleItem;
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
        if (!renderPassInfo.willRender() || renderPassInfo.model().isMissingno()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean hasIcon = PrincipleIconRenderer.extract(
                minecraft.getItemModelResolver(),
                this.iconState,
                this.sampleItem,
                minecraft.level,
                0
        );
        PoseStack poseStack = renderPassInfo.poseStack();
        poseStack.pushPose();
        // Cancel the item renderer's block-centre translation so the placement uses the same block-space coordinates as
        // the placed block's renderer.
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        PrincipleIconRenderer.submit(
                this.iconState,
                hasIcon,
                false,
                Direction.NORTH,
                SelectorRenderer.ICON_PLACEMENT,
                renderPassInfo.packedLight(),
                poseStack,
                renderTasks
        );
        poseStack.popPose();
    }
}
