// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.config.ClientConfig.BatteryLightQuality;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryLight;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks the look of the mercury flux battery as far as that is possible without a client: the geometry of the light,
 * the choice of model parts, and that pipes meet the jar.
 */
public final class MercuryFluxBatteryVisualGameTests {

    private static final double[] FILLS = {0.0, 0.05, 0.25, 0.6, 1.0};
    private static final double[] TIMES = {0.0, 3.3, 71.9, 1234.5};
    private static final int FLOATS = 6;

    private MercuryFluxBatteryVisualGameTests() {
    }

    // --- Light ---

    public static void lightIsContinuousAcrossStackedBlocks(GameTestHelper helper) {
        var light = new MercuryFluxBatteryLight();
        int height = 3;
        for (double time : TIMES) {
            for (double fill : FILLS) {
                for (int seam = 1; seam < height; seam++) {
                    Set<String> below = verticesAt(soft(light, view(height, seam - 1, fill, time)), seam - 1, seam);
                    Set<String> above = verticesAt(soft(light, view(height, seam, fill, time)), seam, seam);
                    helper.assertTrue(below.equals(above),
                            "Core and wall light must have the same shape and colour on both sides of seam " + seam + " at fill " + fill);
                    helper.assertTrue(fill < 0.02 || !below.isEmpty(), "A charged column must glow through its seams");
                }
            }
            // At full charge all 14 streaks per block are awake. Each piece has to be drawn by exactly one block.
            for (var detail : List.of(MercuryFluxBatteryLight.Detail.NEAR, MercuryFluxBatteryLight.Detail.MID)) {
                int vertices = 0;
                for (int index = 0; index < height; index++) {
                    var view = view(height, index, 1.0, time);
                    view.detail = detail;
                    vertices += streaks(light, view).size();
                }
                int expected = 14 * height * (detail == MercuryFluxBatteryLight.Detail.NEAR ? 8 : 4) * 4;
                helper.assertTrue(vertices == expected,
                        "Blocks of a column must draw every streak piece once, expected " + expected + " vertices, got " + vertices);
            }
        }
        helper.succeed();
    }

    public static void linkPulsesMeetInTheMiddle(GameTestHelper helper) {
        var light = new MercuryFluxBatteryLight();
        for (double time : TIMES) {
            for (boolean alongX : new boolean[]{true, false}) {
                var first = view(1, 0, 0.8, time);
                var second = view(1, 0, 0.8, time);
                if (alongX) {
                    first.linkEast = true;
                    second.linkWest = true;
                    second.worldX++;
                    second.cameraX--;
                } else {
                    first.linkSouth = true;
                    second.linkNorth = true;
                    second.worldZ++;
                    second.cameraZ--;
                }
                Set<Integer> firstColors = linkColorsAtJoint(light, first);
                Set<Integer> secondColors = linkColorsAtJoint(light, second);
                helper.assertTrue(!firstColors.isEmpty() && firstColors.equals(secondColors),
                        "Both halves of a link must be equally bright at the joint, got " + firstColors + " and " + secondColors);
            }
        }
        helper.succeed();
    }

    /**
     * The link quads come last, two per layer, and end at the joint.
     */
    private static Set<Integer> linkColorsAtJoint(MercuryFluxBatteryLight light, MercuryFluxBatteryLight.View view) {
        List<double[]> vertices = soft(light, view);
        Set<Integer> colors = new HashSet<>();
        int size = vertices.size();
        colors.add((int) vertices.get(size - 1)[5]);
        colors.add((int) vertices.get(size - 9)[5]);
        return colors;
    }

    public static void lightIsDeterministicAndSmooth(GameTestHelper helper) {
        var light = new MercuryFluxBatteryLight();
        for (double time : TIMES) {
            var view = view(2, 1, 0.7, time);
            List<double[]> first = all(light, view);
            all(light, view(5, 3, 0.2, time + 50.0));
            helper.assertTrue(sameVertices(first, all(light, view)) && sameVertices(first, all(new MercuryFluxBatteryLight(), view)),
                    "The light must depend on its input only");
        }

        // One frame at 240 fps, in a new world and in one that has been running for ten years.
        for (double time : new double[]{10.0, 3.15e8}) {
            for (double fill : new double[]{0.3, 1.0}) {
                List<double[]> before = glows(light, view(1, 0, fill, time));
                List<double[]> after = glows(light, view(1, 0, fill, time + 1.0 / 240.0));
                helper.assertTrue(before.size() == after.size(), "No streak may appear or vanish without a change of fill");
                double largest = 0.0;
                double total = 0.0;
                for (int i = 0; i < before.size(); i++) {
                    double step = distance(before.get(i), after.get(i));
                    largest = Math.max(largest, step);
                    total += step;
                }
                helper.assertTrue(largest < 0.02 && total > 0.0, "Streaks must move smoothly at time " + time + ", largest step " + largest);
            }
        }

        // A little more charge must not move anything.
        List<double[]> before = glows(light, view(1, 0, 0.95, 42.0));
        List<double[]> after = glows(light, view(1, 0, 0.951, 42.0));
        helper.assertTrue(before.size() == after.size(), "Streaks must not vanish as the fill rises");
        for (int i = 0; i < before.size(); i++) {
            helper.assertTrue(distance(before.get(i), after.get(i)) < 0.001, "A change of fill must not make the streaks jump");
        }
        helper.succeed();
    }

    public static void lightStaysInsideTheJar(GameTestHelper helper) {
        var light = new MercuryFluxBatteryLight();
        double glass = 4.8 / 16.0;
        for (double time : TIMES) {
            for (int index = 0; index < 3; index++) {
                var view = view(3, index, 1.0, time);
                for (double[] vertex : streaks(light, view)) {
                    double radius = Math.hypot(vertex[0] - 0.5, vertex[2] - 0.5);
                    helper.assertTrue(radius < glass, "A streak leaves the glass, radius " + radius);
                    double y = vertex[1] + index;
                    helper.assertTrue(y > 0.17 && y < 2.8, "A streak leaves the column at height " + y);
                }
                view.linkEast = view.linkWest = view.linkNorth = view.linkSouth = true;
                for (double[] vertex : all(light, view)) {
                    helper.assertTrue(vertex[0] > -0.3 && vertex[0] < 1.3 && vertex[1] > -0.3 && vertex[1] < 1.3 && vertex[2] > -0.3 && vertex[2] < 1.3,
                            "Light must stay inside the render bounding box, got " + vertex[0] + ", " + vertex[1] + ", " + vertex[2]);
                }
            }
        }
        helper.succeed();
    }

    public static void lightStaysInsideItsVertexBudget(GameTestHelper helper) {
        var light = new MercuryFluxBatteryLight();
        var budgets = Map.of(
                MercuryFluxBatteryLight.Detail.NEAR, 900,
                MercuryFluxBatteryLight.Detail.MID, 560,
                MercuryFluxBatteryLight.Detail.FAR, 120);
        for (var entry : budgets.entrySet()) {
            int height = 4;
            for (double time : TIMES) {
                int vertices = 0;
                for (int index = 0; index < height; index++) {
                    var view = view(height, index, 1.0, time);
                    view.detail = entry.getKey();
                    view.linkEast = view.linkWest = view.linkNorth = view.linkSouth = true;
                    vertices += all(light, view).size();
                }
                helper.assertTrue(vertices / height <= entry.getValue(),
                        entry.getKey() + " light may use " + entry.getValue() + " vertices per block, uses " + vertices / height);
            }
        }

        // All blocks of a column have to choose the same detail, no matter how far each of them is from the camera.
        for (double y : new double[]{-30.0, 8.0, 50.0}) {
            Set<MercuryFluxBatteryLight.Detail> details = new HashSet<>();
            for (int index = 0; index < 16; index++) {
                var view = view(16, index, 1.0, 0.0);
                view.cameraX = 12.0;
                view.cameraY = y - index;
                view.detailFromCamera();
                details.add(view.detail);
            }
            helper.assertTrue(details.size() == 1, "Blocks of one column disagree about the detail: " + details);
        }
        helper.succeed();
    }

    public static void lightConfigDefaultsAndQualityOptions(GameTestHelper helper) {
        ClientConfig.Rendering rendering = ClientConfig.get().rendering;
        helper.assertTrue(rendering.batteryLightQuality.getDefault() == BatteryLightQuality.FULL,
                "Battery light quality must default to the full look");
        helper.assertTrue(rendering.batteryLightNearDistance.getDefault() == 16,
                "Near detail distance must default to 16 blocks");
        helper.assertTrue(rendering.batteryLightMidDistance.getDefault() == 40,
                "Mid detail distance must default to 40 blocks");
        helper.assertTrue(rendering.batteryLightMaxDistance.getDefault() == 96,
                "Maximum battery light distance must default to 96 blocks");
        helper.assertTrue(MercuryFluxBatteryLight.NEAR_DISTANCE == 16 && MercuryFluxBatteryLight.MID_DISTANCE == 40,
                "The light class defaults must match the config defaults");
        helper.assertTrue(MercuryFluxBatteryLight.Detail.forDistance(10) == MercuryFluxBatteryLight.Detail.NEAR
                        && MercuryFluxBatteryLight.Detail.forDistance(20) == MercuryFluxBatteryLight.Detail.MID
                        && MercuryFluxBatteryLight.Detail.forDistance(50) == MercuryFluxBatteryLight.Detail.FAR,
                "Default distance levels must stay at 16 and 40 blocks");
        helper.assertTrue(MercuryFluxBatteryLight.Detail.forDistance(10, 5, 20) == MercuryFluxBatteryLight.Detail.MID
                        && MercuryFluxBatteryLight.Detail.forDistance(25, 5, 20) == MercuryFluxBatteryLight.Detail.FAR,
                "Custom distance levels must change the detail levels");

        var defaultView = view(1, 0, 1.0, 3.3);
        helper.assertTrue(defaultView.streaks && defaultView.streakHeads && defaultView.linkPulses && defaultView.streakStride == 1,
                "The default view must draw every part of the light");

        var light = new MercuryFluxBatteryLight();
        int full = streaks(light, view(3, 0, 1.0, 3.3)).size();
        var reducedView = view(3, 0, 1.0, 3.3);
        reducedView.streakStride = 2;
        int reduced = streaks(light, reducedView).size();
        helper.assertTrue(full > 0 && reduced == full / 2,
                "Reduced quality must draw half of the streak vertices, full " + full + ", reduced " + reduced);

        var minimalView = view(3, 0, 1.0, 3.3);
        minimalView.streaks = false;
        minimalView.streakHeads = false;
        minimalView.linkPulses = false;
        minimalView.linkEast = minimalView.linkWest = minimalView.linkNorth = minimalView.linkSouth = true;
        helper.assertTrue(streaks(light, minimalView).isEmpty(), "Minimal quality must not draw streak trails");
        var soft = soft(light, minimalView);
        var links = soft(light, view(3, 0, 1.0, 3.3));
        helper.assertTrue(links.size() > soft.size(), "Minimal quality must not draw link pulses");
        helper.succeed();
    }

    private static MercuryFluxBatteryLight.View view(int height, int index, double fill, double time) {
        var view = new MercuryFluxBatteryLight.View();
        view.columnHeight = height;
        view.columnIndex = index;
        view.fill = fill;
        view.time = time;
        view.cameraX = 2.3;
        view.cameraY = 1.9 - index;
        view.cameraZ = 3.1;
        view.worldX = -118;
        view.worldY = 64 + index;
        view.worldZ = 977;
        return view;
    }

    private static List<double[]> soft(MercuryFluxBatteryLight light, MercuryFluxBatteryLight.View view) {
        List<double[]> out = new ArrayList<>();
        light.emitSoft(view, collector(out));
        return out;
    }

    private static List<double[]> streaks(MercuryFluxBatteryLight light, MercuryFluxBatteryLight.View view) {
        List<double[]> out = new ArrayList<>();
        light.emitStreaks(view, collector(out));
        return out;
    }

    private static List<double[]> glows(MercuryFluxBatteryLight light, MercuryFluxBatteryLight.View view) {
        List<double[]> out = new ArrayList<>();
        light.emitGlows(view, collector(out));
        return out;
    }

    private static List<double[]> all(MercuryFluxBatteryLight light, MercuryFluxBatteryLight.View view) {
        List<double[]> out = soft(light, view);
        out.addAll(streaks(light, view));
        out.addAll(glows(light, view));
        return out;
    }

    private static MercuryFluxBatteryLight.VertexSink collector(List<double[]> out) {
        return (x, y, z, u, v, argb) -> out.add(new double[]{x, y, z, u, v, argb});
    }

    /**
     * @return the horizontal position and colour of all vertices at the given height of the column
     */
    private static Set<String> verticesAt(List<double[]> vertices, int index, int height) {
        Set<String> result = new HashSet<>();
        for (double[] vertex : vertices) {
            if (Math.abs(vertex[1] + index - height) < 1.0E-6) {
                result.add(Math.round(vertex[0] * 1.0E4) + " " + Math.round(vertex[2] * 1.0E4) + " " + (int) vertex[5]);
            }
        }
        return result;
    }

    private static boolean sameVertices(List<double[]> a, List<double[]> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < FLOATS; j++) {
                if (a.get(i)[j] != b.get(i)[j]) {
                    return false;
                }
            }
        }
        return true;
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    // --- Model parts ---

    public static void everyStateHasItsParts(GameTestHelper helper) {
        JsonArray multipart = read("/assets/theurgy/blockstates/mercury_flux_battery.json").getAsJsonArray("multipart");
        String prefix = "theurgy:block/mercury_flux_battery_";
        Set<String> used = new HashSet<>();
        for (BlockState state : BlockRegistry.MERCURY_FLUX_BATTERY.get().getStateDefinition().getPossibleStates()) {
            Set<String> expected = new HashSet<>();
            expected.add("body 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.UP) ? "up 0" : "lid 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.DOWN) ? "down 0" : "base 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.EAST) ? "link_east 0" : "coil_east 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.WEST) ? "link_east 180" : "coil_east 180");
            if (state.getValue(MercuryFluxBatteryBlock.SOUTH)) {
                expected.add("link_south 0");
            }
            if (state.getValue(MercuryFluxBatteryBlock.NORTH)) {
                expected.add("link_south 180");
            }

            List<String> actual = new ArrayList<>();
            for (JsonElement element : multipart) {
                JsonObject part = element.getAsJsonObject();
                JsonObject apply = part.getAsJsonObject("apply");
                String model = apply.get("model").getAsString();
                if (model.startsWith(prefix) && matches(state, part.getAsJsonObject("when"))) {
                    actual.add(model.substring(prefix.length()) + " " + (apply.has("y") ? apply.get("y").getAsInt() : 0));
                }
            }
            helper.assertTrue(actual.size() == expected.size() && expected.equals(new HashSet<>(actual)),
                    "Wrong parts for " + state + ": expected " + expected + ", got " + actual);
            used.addAll(actual);
        }
        for (String part : used) {
            JsonObject model = readPart(part.substring(0, part.indexOf(' ')));
            helper.assertTrue(!model.getAsJsonArray("elements").isEmpty(), "Part " + part + " is empty");
        }
        helper.succeed();
    }

    private static boolean matches(BlockState state, JsonObject when) {
        if (when == null) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            JsonElement wanted = when.get(direction.getSerializedName());
            if (wanted != null && Boolean.parseBoolean(wanted.getAsString()) != state.getValue(MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(direction))) {
                return false;
            }
        }
        return true;
    }

    /**
     * A pipe on a free side has to end at the first part of the jar in its way or behind it, or there would be a gap.
     */
    public static void pipesMeetTheJar(GameTestHelper helper) {
        BlockState state = BlockRegistry.MERCURY_FLUX_BATTERY.get().defaultBlockState();
        for (Direction face : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.UP, Direction.DOWN)) {
            double inset = BlockRegistry.MERCURY_FLUX_BATTERY.get().getPipeInset(state, face);
            double depth = Double.MAX_VALUE;
            for (String part : List.of("body", "base", "lid", "coil_east")) {
                depth = Math.min(depth, firstHit(readPart(part), face));
            }
            helper.assertTrue(depth <= inset + 0.06 && inset <= depth + 1.1,
                    "Pipe at " + face + " reaches " + inset + " px into the block, but the jar starts at " + depth + " px");

            double end = 0.0;
            for (BrassPipeGeometry.Segment segment : BrassPipeGeometry.insetSegments(face.getOpposite(), inset)) {
                // The pipe runs towards the battery, so the battery starts where the pipe's block ends.
                int axis = face.getAxis().ordinal();
                double near = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? segment.box()[axis] : 16.0 - segment.box()[axis + 3];
                end = Math.max(end, -near);
            }
            helper.assertTrue(Math.abs(end - inset) < 1.0E-6, "Pipe extension at " + face + " should end at " + inset + " px, ends at " + end);
        }
        helper.succeed();
    }

    /**
     * @return how deep below the face a line through the middle of the block meets the first element, in pixels
     */
    private static double firstHit(JsonObject model, Direction face) {
        double nearest = Double.MAX_VALUE;
        for (JsonElement json : model.getAsJsonArray("elements")) {
            JsonObject element = json.getAsJsonObject();
            Vector3f from = vector(element.getAsJsonArray("from"));
            Vector3f to = vector(element.getAsJsonArray("to"));
            Vector3f origin = new Vector3f(8.0F).add(new Vector3f(face.step()).mul(8.0F));
            Vector3f direction = new Vector3f(face.step()).negate();
            JsonObject rotation = element.getAsJsonObject("rotation");
            if (rotation != null) {
                Quaternionf inverse = rotation(rotation).invert();
                Vector3f pivot = vector(rotation.getAsJsonArray("origin"));
                inverse.transform(origin.sub(pivot)).add(pivot);
                inverse.transform(direction);
            }
            double enter = 0.0;
            double leave = 16.0;
            for (int axis = 0; axis < 3; axis++) {
                double low = from.get(axis) - 1.0E-3 - origin.get(axis);
                double high = to.get(axis) + 1.0E-3 - origin.get(axis);
                double step = direction.get(axis);
                if (Math.abs(step) < 1.0E-6) {
                    if (low > 0.0 || high < 0.0) {
                        enter = Double.MAX_VALUE;
                    }
                    continue;
                }
                enter = Math.max(enter, Math.min(low / step, high / step));
                leave = Math.min(leave, Math.max(low / step, high / step));
            }
            if (enter <= leave) {
                nearest = Math.min(nearest, enter);
            }
        }
        return nearest;
    }

    private static Quaternionf rotation(JsonObject json) {
        if (json.has("axis")) {
            float angle = (float) Math.toRadians(json.get("angle").getAsDouble());
            return switch (json.get("axis").getAsString()) {
                case "x" -> new Quaternionf().rotationX(angle);
                case "y" -> new Quaternionf().rotationY(angle);
                default -> new Quaternionf().rotationZ(angle);
            };
        }
        return new Quaternionf().rotationZYX(radians(json, "z"), radians(json, "y"), radians(json, "x"));
    }

    private static float radians(JsonObject json, String key) {
        return json.has(key) ? (float) Math.toRadians(json.get(key).getAsDouble()) : 0.0F;
    }

    private static Vector3f vector(JsonArray json) {
        return new Vector3f(json.get(0).getAsFloat(), json.get(1).getAsFloat(), json.get(2).getAsFloat());
    }

    private static JsonObject readPart(String part) {
        return read("/assets/theurgy/models/block/mercury_flux_battery_" + part + ".json");
    }

    private static JsonObject read(String path) {
        try (InputStream stream = MercuryFluxBatteryVisualGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing resource " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }
}