// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import com.klikli_dev.theurgy.Theurgy;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelLoader;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Standalone block models for the moving parts of apparatuses.
 * <p>
 * The JSON models in {@code models/block} are registered as standalone models with {@link ModelEvent.RegisterStandalone}.
 * After each (re)bake, {@link ModelEvent.BakingCompleted} hands over the baked results. A block entity renderer looks a
 * model up with {@link #get(StandaloneModelKey)} and draws it with a transform, see {@link #submitPart}.
 */
public final class StandaloneModels {

    private static final RandomSource RANDOM = RandomSource.create(0);

    public static final StandaloneModelKey<BlockStateModel> STEAM_ENGINE_FLYWHEEL = key("steam_engine_flywheel");
    public static final StandaloneModelKey<BlockStateModel> STEAM_ENGINE_PISTON = key("steam_engine_piston");
    public static final StandaloneModelKey<BlockStateModel> MERCURIAL_ENGINE_RING_OUTER = key("mercurial_engine_ring_outer");
    public static final StandaloneModelKey<BlockStateModel> MERCURIAL_ENGINE_RING_INNER = key("mercurial_engine_ring_inner");
    public static final StandaloneModelKey<BlockStateModel> BELLOWS_BOARD = key("bellows_board");
    public static final StandaloneModelKey<BlockStateModel> BELLOWS_LEATHER = key("bellows_leather");
    public static final StandaloneModelKey<BlockStateModel> GRINDER_RUNNER = key("grinder_runner");
    public static final StandaloneModelKey<BlockStateModel> PUMP_BEAM = key("pump_beam");

    private static volatile StandaloneModelLoader.BakedModels baked = StandaloneModelLoader.BakedModels.EMPTY;

    private StandaloneModels() {
    }

    private static StandaloneModelKey<BlockStateModel> key(String name) {
        ModelDebugName debugName = () -> Theurgy.MODID + ":" + name;
        return new StandaloneModelKey<>(debugName);
    }

    /**
     * Registers the JSON models of the moving parts. Call on the mod event bus.
     */
    public static void onRegisterStandalone(ModelEvent.RegisterStandalone event) {
        register(event, STEAM_ENGINE_FLYWHEEL, "steam_engine_flywheel");
        register(event, STEAM_ENGINE_PISTON, "steam_engine_piston");
        register(event, MERCURIAL_ENGINE_RING_OUTER, "mercurial_engine_ring_outer");
        register(event, MERCURIAL_ENGINE_RING_INNER, "mercurial_engine_ring_inner");
        register(event, BELLOWS_BOARD, "bellows_board");
        register(event, BELLOWS_LEATHER, "bellows_leather");
        register(event, GRINDER_RUNNER, "grinder_runner");
        register(event, PUMP_BEAM, "pump_beam");
    }

    private static void register(ModelEvent.RegisterStandalone event, StandaloneModelKey<BlockStateModel> key, String name) {
        event.register(key, SimpleUnbakedStandaloneModel.blockStateModel(Theurgy.loc("block/" + name)));
    }

    /**
     * Keeps the baked standalone models of the current reload. Call on the mod event bus.
     */
    public static void onBakingCompleted(ModelEvent.BakingCompleted event) {
        baked = event.getBakingResult().standaloneModels();
    }

    /**
     * @return the baked model, or null if it has not been baked yet
     */
    public static @Nullable BlockStateModel get(StandaloneModelKey<BlockStateModel> key) {
        return baked.get(key);
    }

    /**
     * Sets up a render state to draw a standalone model with the given transform. Clears the state if the model is not
     * baked (yet), so nothing is drawn.
     *
     * @param renderState the render state to fill, one per moving part
     * @param key         the model to draw
     * @param transform   the transform of the model relative to the block origin, in block units
     */
    public static void setup(BlockModelRenderState renderState, StandaloneModelKey<BlockStateModel> key, Matrix4fc transform) {
        BlockStateModel model = get(key);
        if (model == null) {
            renderState.clear();
            return;
        }
        List<BlockStateModelPart> parts = renderState.setupModel(transform, false);
        model.collectParts(RANDOM, parts);
    }

    /**
     * @return the transform from the north-facing block model to the given facing, matching the block states
     */
    public static Matrix4f facingTransform(Direction facing) {
        return new Matrix4f()
                .translate(0.5F, 0, 0.5F)
                .rotateY((float) Math.toRadians(180 - facing.toYRot()))
                .translate(-0.5F, 0, -0.5F);
    }

    /**
     * Rotates around a pivot given in model pixels (16 per block), applied after the base transform.
     *
     * @return a new matrix: base * translate(pivot) * rotate(axis, degrees) * translate(-pivot)
     */
    public static Matrix4f rotateAroundPivot(Matrix4fc base, float pivotX, float pivotY, float pivotZ,
                                             float axisX, float axisY, float axisZ, float degrees) {
        float px = pivotX / 16F;
        float py = pivotY / 16F;
        float pz = pivotZ / 16F;
        return new Matrix4f(base)
                .translate(px, py, pz)
                .rotate((float) Math.toRadians(degrees), axisX, axisY, axisZ)
                .translate(-px, -py, -pz);
    }

    /**
     * Scales around a pivot given in model pixels, applied after the base transform.
     *
     * @return a new matrix: base * translate(pivot) * scale(sx, sy, sz) * translate(-pivot)
     */
    public static Matrix4f scaleAroundPivot(Matrix4fc base, float pivotX, float pivotY, float pivotZ, float sx, float sy, float sz) {
        float px = pivotX / 16F;
        float py = pivotY / 16F;
        float pz = pivotZ / 16F;
        return new Matrix4f(base)
                .translate(px, py, pz)
                .scale(sx, sy, sz)
                .translate(-px, -py, -pz);
    }

    /**
     * Draws a render state filled by {@link #setup}.
     */
    public static void submitPart(BlockModelRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords) {
        renderState.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, 0);
    }
}
