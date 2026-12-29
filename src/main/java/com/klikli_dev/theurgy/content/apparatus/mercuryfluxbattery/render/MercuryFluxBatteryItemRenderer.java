// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryLight;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * Draws the light inside the mercury flux battery item, by the flux stored in the stack. The jar itself consists of
 * plain item models, see the item definition.
 */
public class MercuryFluxBatteryItemRenderer implements SpecialModelRenderer<Integer> {

    /**
     * Steps of the displayed fill. The step is also what tells inventory icons apart, which are only drawn again when it
     * changes, so it must not change with every bit of flux.
     */
    private static final int FILL_STEPS = 32;

    /** Inventory icons are still pictures. This moment shows a nicely spread set of streaks. */
    private static final double ICON_TIME = 3.3;

    /**
     * Drawn before the default order. The glass of an item writes depth, unlike the glass of a block, and would hide any
     * light drawn after it.
     */
    private static final int BEFORE_GLASS = -1;

    private final boolean icon;

    public MercuryFluxBatteryItemRenderer(boolean icon) {
        this.icon = icon;
    }

    @Override
    public void submit(@Nullable Integer fillStep, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       int light, int overlay, boolean hasFoil, int outlineColor) {
        MercuryFluxBatteryLight.View view = new MercuryFluxBatteryLight.View();
        view.fill = fillStep == null ? 0.0 : fillStep / (double) FILL_STEPS;

        Matrix4f toLocal = new Matrix4f(poseStack.last().pose()).invert();
        if (this.icon) {
            // No perspective: every point is looked at from the same direction.
            Vector3f towardsViewer = toLocal.transformDirection(new Vector3f(0.0F, 0.0F, 1.0F)).normalize(1000.0F);
            view.cameraX = 0.5 + towardsViewer.x;
            view.cameraY = 0.5 + towardsViewer.y;
            view.cameraZ = 0.5 + towardsViewer.z;
            view.time = ICON_TIME;
        } else {
            Vector3f camera = toLocal.transformPosition(new Vector3f());
            view.cameraX = camera.x;
            view.cameraY = camera.y;
            view.cameraZ = camera.z;
            view.time = levelTime();
            view.detailFromCamera();
        }
        MercuryFluxBatteryRenderer.submitLight(view, poseStack, submitNodeCollector.order(BEFORE_GLASS));
    }

    private static double levelTime() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return ICON_TIME;
        }
        return (level.getGameTime() + (double) minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true)) / 20.0;
    }

    @Override
    public Integer extractArgument(ItemStack stack) {
        int stored = stack.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), 0);
        return Mth.clamp(Mth.ceil(stored * (double) FILL_STEPS / MercuryFluxBatteryBlockEntity.CAPACITY), 0, FILL_STEPS);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.0F, 0.0F, 0.0F));
        output.accept(new Vector3f(1.0F, 1.0F, 1.0F));
    }

    /**
     * @param icon true for the flat inventory icon, which is not seen from a camera but from a fixed direction
     */
    public record Unbaked(boolean icon) implements SpecialModelRenderer.Unbaked<Integer> {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("icon", false).forGetter(Unbaked::icon)
        ).apply(instance, Unbaked::new));

        @Override
        public SpecialModelRenderer<Integer> bake(BakingContext context) {
            return new MercuryFluxBatteryItemRenderer(this.icon);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Integer>> type() {
            return MAP_CODEC;
        }
    }
}