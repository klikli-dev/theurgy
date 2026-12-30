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
import org.jspecify.annotations.Nullable;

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
        List<String> connectionFields = List.of(
                "coil_east", "mount_up", "mount_down", "mount_east", "mount_south",
                "pipe_up", "pipe_down", "pipe_east", "pipe_south");
        boolean connectionModelFound = false;
        for (JsonElement element : multipart) {
            JsonObject apply = element.getAsJsonObject().getAsJsonObject("apply");
            if (apply.has("type")) {
                boolean isConnections = "theurgy:battery_connections".equals(apply.get("type").getAsString());
                helper.assertTrue(isConnections, "Unexpected custom block state model " + apply.get("type"));
                connectionModelFound = true;
                for (String field : connectionFields) {
                    JsonObject ref = apply.getAsJsonObject(field);
                    helper.assertTrue(ref != null && ref.has("model"),
                            "Connection model is missing the " + field + " part");
                    String model = ref.get("model").getAsString();
                    helper.assertTrue(model.startsWith(prefix),
                            "Connection part " + field + " should reference a battery part, got " + model);
                    used.add(model.substring(prefix.length()) + " 0");
                }
            }
        }
        helper.assertTrue(connectionModelFound, "Block state must contain the dynamic battery connections model");

        for (BlockState state : BlockRegistry.MERCURY_FLUX_BATTERY.get().getStateDefinition().getPossibleStates()) {
            Set<String> expected = new HashSet<>();
            expected.add("body 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.UP) ? "up 0" : "lid 0");
            expected.add(state.getValue(MercuryFluxBatteryBlock.DOWN) ? "down 0" : "base 0");
            if (state.getValue(MercuryFluxBatteryBlock.EAST)) {
                expected.add("link_east 0");
            }
            if (state.getValue(MercuryFluxBatteryBlock.WEST)) {
                expected.add("link_east 180");
            }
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
                if (apply.has("type") || !matches(state, part.getAsJsonObject("when"))) {
                    continue;
                }
                String model = apply.get("model").getAsString();
                if (model.startsWith(prefix)) {
                    actual.add(model.substring(prefix.length()) + " " + (apply.has("y") ? apply.get("y").getAsInt() : 0));
                }
            }
            helper.assertTrue(actual.size() == expected.size() && expected.equals(new HashSet<>(actual)),
                    "Wrong state parts for " + state + ": expected " + expected + ", got " + actual);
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
     * Pipe ports follow the shared apparatus flange convention: a 6x6x1 flange flush with the face and a 4x4 neck.
     * The bottom port sits just outside the block because the jar base fills the first pixel, and leaves a 4.2 px
     * opening so the 4x4 brass pipe still fits through it.
     */
    public static void pipesMeetTheJar(GameTestHelper helper) {
        BlockState state = BlockRegistry.MERCURY_FLUX_BATTERY.get().defaultBlockState();
        var block = BlockRegistry.MERCURY_FLUX_BATTERY.get();
        for (Direction face : Direction.values()) {
            helper.assertTrue(block.getPipeInset(state, face) == 0.0,
                    "The port reaches the boundary on " + face + ", so the pipe inset there must be 0");
            helper.assertTrue(BrassPipeGeometry.insetSegments(face.getOpposite(), block.getPipeInset(state, face)).isEmpty(),
                    "A pipe at " + face + " must not draw an inset segment into the port");
        }

        record Port(Direction face, String part,
                    double[] flangeMin, double[] flangeMax,
                    double @Nullable [] neckMin,
                    double @Nullable [] neckMax) {
        }
        List<Port> ports = List.of(
                new Port(Direction.EAST, "pipe_east",
                        new double[]{15, 5, 5}, new double[]{16, 11, 11},
                        new double[]{14.05, 6, 6}, new double[]{15, 10, 10}),
                new Port(Direction.SOUTH, "pipe_south",
                        new double[]{5, 5, 15}, new double[]{11, 11, 16},
                        new double[]{6, 6, 14.05}, new double[]{10, 10, 15}),
                new Port(Direction.UP, "pipe_up",
                        new double[]{5, 15, 5}, new double[]{11, 16, 11},
                        new double[]{6, 14.05, 6}, new double[]{10, 15, 10}),
                new Port(Direction.DOWN, "pipe_down",
                        new double[]{5, -1, 5}, new double[]{11, 0, 11},
                        null, null));
        double[] pipeColumnMin = {6, -1, 6};
        double[] pipeColumnMax = {10, 0, 10};

        for (Port port : ports) {
            JsonObject model = readPart(port.part());
            List<double[]> boxes = elementBoxes(model);
            List<double[]> flangeBoxes = new ArrayList<>();
            List<double[]> neckBoxes = new ArrayList<>();
            int normalAxis = port.face().getAxis().ordinal();
            boolean positive = port.face().getAxisDirection() == Direction.AxisDirection.POSITIVE;
            double boundary = positive ? 16.0 : 0.0;
            for (double[] box : boxes) {
                if (port.neckMin() == null) {
                    flangeBoxes.add(box);
                    continue;
                }
                double outer = positive ? box[normalAxis + 3] : box[normalAxis];
                if (Math.abs(outer - boundary) < 1.0E-4) {
                    flangeBoxes.add(box);
                } else {
                    neckBoxes.add(box);
                }
            }
            helper.assertTrue(!flangeBoxes.isEmpty(), "The pipe port " + port.part() + " needs a flange on " + port.face());
            double[] flangeMin = unionMin(flangeBoxes);
            double[] flangeMax = unionMax(flangeBoxes);
            assertBox(helper, port.part() + " flange", flangeMin, flangeMax, port.flangeMin(), port.flangeMax());

            if (port.neckMin() != null) {
                helper.assertTrue(neckBoxes.size() == 1, "The pipe port " + port.part() + " needs one 4x4 neck");
                double[] neckMin = unionMin(neckBoxes);
                double[] neckMax = unionMax(neckBoxes);
                assertBox(helper, port.part() + " neck", neckMin, neckMax, port.neckMin(), port.neckMax());
            } else {
                helper.assertTrue(neckBoxes.isEmpty(), "The bottom pipe port has no separate neck: the jar base is behind it");
                for (double[] box : boxes) {
                    helper.assertTrue(!boxesOverlap(box, pipeColumnMin, pipeColumnMax),
                            "The bottom pipe port must leave the 4x4 pipe column open");
                }
            }

            for (double[] box : boxes) {
                if (port.face() != Direction.DOWN) {
                    double outer = positive ? box[normalAxis + 3] : box[normalAxis];
                    helper.assertTrue(positive ? outer <= boundary + 1.0E-4 : outer >= boundary - 1.0E-4,
                            "The pipe port " + port.part() + " must not protrude past " + port.face());
                }
            }
        }
        helper.succeed();
    }

    private static List<double[]> elementBoxes(JsonObject model) {
        List<double[]> boxes = new ArrayList<>();
        for (JsonElement json : model.getAsJsonArray("elements")) {
            JsonObject element = json.getAsJsonObject();
            Vector3f from = vector(element.getAsJsonArray("from"));
            Vector3f to = vector(element.getAsJsonArray("to"));
            JsonObject rotation = element.getAsJsonObject("rotation");
            Quaternionf transform = rotation == null ? new Quaternionf() : rotation(rotation);
            Vector3f pivot = rotation == null ? new Vector3f() : vector(rotation.getAsJsonArray("origin"));
            Vector3f min = new Vector3f(Float.MAX_VALUE);
            Vector3f max = new Vector3f(-Float.MAX_VALUE);
            for (int i = 0; i < 8; i++) {
                Vector3f corner = new Vector3f((i & 1) == 0 ? from.x : to.x, (i & 2) == 0 ? from.y : to.y, (i & 4) == 0 ? from.z : to.z);
                transform.transform(corner.sub(pivot)).add(pivot);
                min.min(corner);
                max.max(corner);
            }
            boxes.add(new double[]{min.x, min.y, min.z, max.x, max.y, max.z});
        }
        return boxes;
    }

    private static double[] unionMin(List<double[]> boxes) {
        double[] result = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        for (double[] box : boxes) {
            for (int axis = 0; axis < 3; axis++) {
                result[axis] = Math.min(result[axis], box[axis]);
            }
        }
        return result;
    }

    private static double[] unionMax(List<double[]> boxes) {
        double[] result = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] box : boxes) {
            for (int axis = 0; axis < 3; axis++) {
                result[axis] = Math.max(result[axis], box[axis + 3]);
            }
        }
        return result;
    }

    private static void assertBox(GameTestHelper helper, String label, double[] actualMin, double[] actualMax,
                                  double[] expectedMin, double[] expectedMax) {
        for (int axis = 0; axis < 3; axis++) {
            helper.assertTrue(Math.abs(actualMin[axis] - expectedMin[axis]) < 1.0E-3
                            && Math.abs(actualMax[axis] - expectedMax[axis]) < 1.0E-3,
                    label + " must be " + expectedMin[axis] + ".." + expectedMax[axis] + " on axis " + axis
                            + ", got " + actualMin[axis] + ".." + actualMax[axis]);
        }
    }

    private static boolean boxesOverlap(double[] box, double[] min, double[] max) {
        return box[0] < max[0] - 1.0E-4 && box[3] > min[0] + 1.0E-4
                && box[1] < max[1] - 1.0E-4 && box[4] > min[1] + 1.0E-4
                && box[2] < max[2] - 1.0E-4 && box[5] > min[2] + 1.0E-4;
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