// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Generates the particle-only blockstate/block model and the side-viewed item model of the brass pipe.
 * In-world pipe geometry is rendered dynamically by {@code BrassPipeRenderer}.
 */
public final class BrassPipeModels {

    private static final Identifier TEXTURE = Theurgy.loc("block/brass_pipe");
    private static final Identifier PARTICLE_TEXTURE = Theurgy.loc("block/brass_block");

    private static final int TEX_SIZE = 64;

    private static final double[] UV_COLLAR_SIDE = uv(24, 12, 26, 17);
    private static final double[] UV_COLLAR_BORE = uv(28, 12, 33, 17);

    private BrassPipeModels() {
    }

    /**
     * Registers the blockstate, particle block model, and item model of the brass pipe.
     */
    public static void register(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block) {
        Identifier blockModelLoc = Theurgy.loc("block/brass_pipe");
        blockModels.modelOutput.accept(blockModelLoc, () -> {
            JsonObject textures = new JsonObject();
            textures.addProperty("particle", PARTICLE_TEXTURE.toString());
            JsonObject json = new JsonObject();
            json.add("textures", textures);
            return json;
        });

        MultiPartGenerator generator = MultiPartGenerator.multiPart(block)
                .with(BlockModelGenerators.variant(new Variant(blockModelLoc)));
        blockModels.blockStateOutput.accept(generator);

        emitModel(itemModels.modelOutput, Theurgy.loc("item/brass_pipe"), itemElements(), itemDisplay());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.plainModel(Theurgy.loc("item/brass_pipe")));
    }

    /**
     * Item model: a single horizontal pipe segment along X with antique-copper end collars and open bores, viewed
     * from the side in inventory/hands.
     */
    private static JsonArray itemElements() {
        JsonArray elements = new JsonArray();
        double[] hUv = uv(0, 0, 6, 4);
        Map<Direction, double[]> tubeFaces = Map.of(
                Direction.NORTH, hUv,
                Direction.SOUTH, hUv,
                Direction.UP, hUv,
                Direction.DOWN, hUv
        );
        elements.add(box(new double[]{2, 6, 6, 8, 10, 10}, tubeFaces));
        elements.add(box(new double[]{8, 6, 6, 14, 10, 10}, tubeFaces));

        Map<Direction, double[]> collarFaces = Map.of(
                Direction.NORTH, UV_COLLAR_SIDE,
                Direction.SOUTH, UV_COLLAR_SIDE,
                Direction.UP, UV_COLLAR_SIDE,
                Direction.DOWN, UV_COLLAR_SIDE,
                Direction.WEST, UV_COLLAR_BORE,
                Direction.EAST, UV_COLLAR_BORE
        );
        elements.add(box(new double[]{1, 5.5, 5.5, 2, 10.5, 10.5}, collarFaces));
        elements.add(box(new double[]{14, 5.5, 5.5, 15, 10.5, 10.5}, collarFaces));
        return elements;
    }

    private static JsonObject itemDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(12, 18, 0, 0, 0, 0, 0.94));
        display.add("ground", displayTransform(0, 0, 0, 0, 2, 0, 0.55));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 0, 0.85));
        display.add("thirdperson_righthand", displayTransform(0, 90, 0, 0, 1.5, 1, 0.65));
        display.add("thirdperson_lefthand", displayTransform(0, 90, 0, 0, 1.5, 1, 0.65));
        display.add("firstperson_righthand", displayTransform(0, 75, 0, 0, 2, 0, 0.65));
        display.add("firstperson_lefthand", displayTransform(0, 75, 0, 0, 2, 0, 0.65));
        return display;
    }

    private static JsonObject displayTransform(double rx, double ry, double rz, double tx, double ty, double tz, double scale) {
        JsonObject obj = new JsonObject();
        obj.add("rotation", vec(rx, ry, rz));
        obj.add("translation", vec(tx, ty, tz));
        obj.add("scale", vec(scale, scale, scale));
        return obj;
    }

    private static double[] uv(int x1, int y1, int x2, int y2) {
        return new double[]{x1 / 4.0, y1 / 4.0, x2 / 4.0, y2 / 4.0};
    }

    private static void emitModel(BiConsumer<Identifier, ModelInstance> output, Identifier location,
                                  JsonArray elements, JsonObject display) {
        output.accept(location, () -> {
            JsonObject textures = new JsonObject();
            textures.addProperty("texture", TEXTURE.toString());
            textures.addProperty("particle", TEXTURE.toString());

            JsonArray textureSize = new JsonArray();
            textureSize.add(TEX_SIZE);
            textureSize.add(TEX_SIZE);

            JsonObject json = new JsonObject();
            json.add("texture_size", textureSize);
            json.add("textures", textures);
            json.add("elements", elements);
            if (display != null) {
                json.add("display", display);
            }
            return json;
        });
    }

    private static JsonObject box(double[] b, Map<Direction, double[]> uvs) {
        JsonObject element = new JsonObject();
        element.add("from", vec(b[0], b[1], b[2]));
        element.add("to", vec(b[3], b[4], b[5]));

        JsonObject faces = new JsonObject();
        for (Map.Entry<Direction, double[]> entry : uvs.entrySet()) {
            JsonObject face = new JsonObject();
            JsonArray uv = new JsonArray();
            for (double value : entry.getValue()) {
                uv.add(value);
            }
            face.add("uv", uv);
            face.addProperty("texture", "#texture");
            faces.add(entry.getKey().getSerializedName(), face);
        }
        element.add("faces", faces);
        return element;
    }

    private static JsonArray vec(double x, double y, double z) {
        JsonArray array = new JsonArray();
        array.add(x);
        array.add(y);
        array.add(z);
        return array;
    }
}
