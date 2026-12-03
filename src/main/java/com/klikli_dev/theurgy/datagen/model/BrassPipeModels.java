// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Generates the blockstate, the block models and the item model of the brass pipe.
 * <p>
 * The blockstate is a multipart: one core model per lane (27), plus one arm model per connection direction and lane (6 x 27).
 * Geometry comes from {@link BrassPipeGeometry}, so models and collision shapes always agree.
 * <p>
 * All UVs live in this class, so they are easy to adjust. The texture is a 16x16 atlas; arm sides are strips of
 * 4 px cross-section that run along the arm, and arms are split into segments of at most {@link #MAX_SEGMENT_LENGTH}
 * so that the strips stay seamless.
 */
public final class BrassPipeModels {

    private static final Identifier TEXTURE = Theurgy.loc("block/brass_pipe");

    /** Longest arm segment that the arm strip UVs cover without repeating. */
    private static final int MAX_SEGMENT_LENGTH = 8;

    /** Core sides, the 4x4 coupling with rivets. */
    private static final int[] UV_CORE_SIDE = {0, 4, 4, 8};
    /** Closed cap / plug: used for core faces pointing up or down. */
    private static final int[] UV_CAP = {8, 0, 12, 4};
    /** Open bore at the arm end where it meets the block boundary. */
    private static final int[] UV_BORE = {8, 4, 12, 8};

    private BrassPipeModels() {
    }

    /**
     * Registers the blockstate, block models and item model of the brass pipe.
     */
    public static void register(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block) {
        for (int i = 0; i < PipeLane.COUNT; i++) {
            PipeLane lane = PipeLane.fromIndex(i);
            emitModel(blockModels.modelOutput, coreLocation(lane), coreElements(lane));
            for (Direction direction : Direction.values()) {
                emitModel(blockModels.modelOutput, armLocation(direction, lane), armElements(direction, lane));
            }
        }

        emitModel(itemModels.modelOutput, Theurgy.loc("item/brass_pipe"), straightItemElements());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.plainModel(Theurgy.loc("item/brass_pipe")));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (int i = 0; i < PipeLane.COUNT; i++) {
            PipeLane lane = PipeLane.fromIndex(i);
            generator = generator.with(
                    BlockModelGenerators.condition()
                            .term(BrassPipeBlock.OFFSET_X, lane.x())
                            .term(BrassPipeBlock.OFFSET_Y, lane.y())
                            .term(BrassPipeBlock.OFFSET_Z, lane.z()),
                    BlockModelGenerators.variant(new Variant(coreLocation(lane)))
            );
        }
        for (Direction direction : Direction.values()) {
            for (int i = 0; i < PipeLane.COUNT; i++) {
                PipeLane lane = PipeLane.fromIndex(i);
                generator = generator.with(
                        BlockModelGenerators.condition()
                                .term(BrassPipeBlock.CONNECTIONS.get(direction), true)
                                .term(BrassPipeBlock.OFFSET_X, lane.x())
                                .term(BrassPipeBlock.OFFSET_Y, lane.y())
                                .term(BrassPipeBlock.OFFSET_Z, lane.z()),
                        BlockModelGenerators.variant(new Variant(armLocation(direction, lane)))
                );
            }
        }
        blockModels.blockStateOutput.accept(generator);
    }

    private static Identifier coreLocation(PipeLane lane) {
        return Theurgy.loc("block/brass_pipe/core_" + laneName(lane));
    }

    private static Identifier armLocation(Direction direction, PipeLane lane) {
        return Theurgy.loc("block/brass_pipe/arm_" + direction.getSerializedName() + "_" + laneName(lane));
    }

    private static String laneName(PipeLane lane) {
        return lane.x().getSerializedName() + "_" + lane.y().getSerializedName() + "_" + lane.z().getSerializedName();
    }

    private static JsonArray coreElements(PipeLane lane) {
        JsonArray elements = new JsonArray();
        elements.add(box(BrassPipeGeometry.coreBox(lane), Map.of(
                Direction.NORTH, UV_CORE_SIDE,
                Direction.SOUTH, UV_CORE_SIDE,
                Direction.WEST, UV_CORE_SIDE,
                Direction.EAST, UV_CORE_SIDE,
                Direction.UP, UV_CAP,
                Direction.DOWN, UV_CAP
        )));
        return elements;
    }

    /**
     * The arm is split into segments from the core outwards. The face touching the core is never emitted, the faces
     * between segments are not emitted, and the last segment ends in the bore at the block boundary.
     */
    private static JsonArray armElements(Direction direction, PipeLane lane) {
        JsonArray elements = new JsonArray();
        double[] full = BrassPipeGeometry.armBox(direction, lane);

        int axisStart = switch (direction.getAxis()) {
            case X -> 0;
            case Y -> 1;
            case Z -> 2;
        };
        double min = full[axisStart];
        double max = full[axisStart + 3];
        double length = max - min;

        boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        double sign = positive ? 1 : -1;
        double coreEdge = positive ? min : max;

        int segments = (int) Math.ceil(length / MAX_SEGMENT_LENGTH);
        double segmentLength = length / segments;

        for (int i = 0; i < segments; i++) {
            double start = coreEdge + sign * i * segmentLength;
            double end = coreEdge + sign * (i + 1) * segmentLength;

            double[] box = full.clone();
            box[axisStart] = Math.min(start, end);
            box[axisStart + 3] = Math.max(start, end);

            double dx = box[3] - box[0];
            double dy = box[4] - box[1];
            double dz = box[5] - box[2];

            Map<Direction, int[]> faces = new HashMap<>();
            for (Direction side : Direction.values()) {
                if (side.getAxis() == direction.getAxis()) {
                    continue; //the arm axis is handled below
                }
                //UV order: north/south use x,y; east/west use z,y; up/down use x,z
                double w;
                double h;
                switch (side) {
                    case NORTH, SOUTH -> {
                        w = dx;
                        h = dy;
                    }
                    case EAST, WEST -> {
                        w = dz;
                        h = dy;
                    }
                    default -> {
                        w = dx;
                        h = dz;
                    }
                }
                faces.put(side, armSideUv((int) Math.round(w), (int) Math.round(h)));
            }

            boolean last = i == segments - 1;
            if (last) {
                faces.put(direction, UV_BORE);
            }

            elements.add(box(box, faces));
        }
        return elements;
    }

    /**
     * Arm side UVs: a strip of cross-section 4 that runs along the arm. If the length runs along U the strip is horizontal,
     * if it runs along V the strip is vertical.
     */
    private static int[] armSideUv(int width, int height) {
        if (height == 4 && width != 4) {
            return new int[]{0, 0, width, 4};
        }
        if (width == 4 && height != 4) {
            return new int[]{12, 0, 16, height};
        }
        return UV_CAP;
    }

    /**
     * The item model is a straight pipe along the Z axis at the centre lane.
     */
    private static JsonArray straightItemElements() {
        PipeLane center = PipeLane.CENTER;
        JsonArray elements = new JsonArray();
        elements.addAll(coreElements(center));
        elements.addAll(armElements(Direction.NORTH, center));
        elements.addAll(armElements(Direction.SOUTH, center));
        return elements;
    }

    private static void emitModel(BiConsumer<Identifier, ModelInstance> output, Identifier location, JsonArray elements) {
        output.accept(location, () -> {
            JsonObject textures = new JsonObject();
            textures.addProperty("texture", TEXTURE.toString());
            textures.addProperty("particle", TEXTURE.toString());

            JsonObject json = new JsonObject();
            json.add("textures", textures);
            json.add("elements", elements);
            return json;
        });
    }

    private static JsonObject box(double[] b, Map<Direction, int[]> uvs) {
        JsonObject element = new JsonObject();
        element.add("from", vec(b[0], b[1], b[2]));
        element.add("to", vec(b[3], b[4], b[5]));

        JsonObject faces = new JsonObject();
        for (Map.Entry<Direction, int[]> entry : uvs.entrySet()) {
            JsonObject face = new JsonObject();
            JsonArray uv = new JsonArray();
            for (int value : entry.getValue()) {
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
