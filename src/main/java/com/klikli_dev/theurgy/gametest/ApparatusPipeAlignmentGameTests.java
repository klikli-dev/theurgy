// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLaneOffset;
import com.klikli_dev.theurgy.content.render.StandaloneModels;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consistency checks between the apparatus models, the declared pipe anchors, the blockstate rotation,
 * the block entity renderer transform and the generated brass pipe models.
 * <p>
 * Conventions checked here, all in the north-facing local frame in block pixels (0..16):
 * <ul>
 *     <li>A pipe flange is a 6x6x1 element flush with a block face. Its centre lane is its in-plane centre minus 8 px.</li>
 *     <li>Anchors on a lateral face are {@code u} to the right when looking at the face from outside, {@code v} up.</li>
 *     <li>Blockstate {@code y} rotates clockwise seen from above, the same as {@link Direction#getClockWise()}.</li>
 * </ul>
 * Moving parts are not part of the static model and are not checked, except for their facing transform.
 */
public class ApparatusPipeAlignmentGameTests {

    private static final String NAMESPACE = Theurgy.loc("probe").getNamespace();
    private static final String MODEL_DIR = "/assets/theurgy/models/block/";
    private static final String BLOCKSTATE_DIR = "/assets/theurgy/blockstates/";
    private static final double EPSILON = 1e-4;
    private static final int[] LATTICE = {-4, 0, 4};
    private static final List<Direction> HORIZONTAL = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    private ApparatusPipeAlignmentGameTests() {
    }

    // --- Flanges vs declared anchors ---

    public static void flangesMatchDeclaredAnchors(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof ApparatusBlock apparatus)) {
                continue;
            }
            String name = modelName(block);
            if (name == null) {
                continue;
            }
            checked++;
            JsonObject model = readJson(MODEL_DIR + name + ".json");
            if (model == null) {
                failures.add(name + ": static block model missing");
                continue;
            }
            Map<Direction, Set<PipeLane>> flanges = flanges(model, name, failures);
            for (Direction face : Direction.values()) {
                Set<PipeLane> declared = new HashSet<>();
                for (PipeLane lane : apparatus.getLocalPipeAnchors(face)) {
                    declared.add(lane.inPlane(face.getAxis()));
                }
                Set<PipeLane> actual = flanges.getOrDefault(face, Set.of());
                if (!declared.equals(actual)) {
                    failures.add(name + " " + face.getSerializedName() + ": declared " + declared + ", model flanges " + actual);
                }
            }
        }
        helper.assertTrue(checked > 0, "No apparatus blocks found to check");
        helper.assertTrue(failures.isEmpty(), "Apparatus flanges and declared anchors disagree:\n" + String.join("\n", failures));
        helper.succeed();
    }

    // --- Anchor convention ---

    public static void onFaceFollowsArtConvention(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (Direction face : Direction.values()) {
            for (int u : LATTICE) {
                for (int v : LATTICE) {
                    int[] expected = expectedOnFace(face, u, v);
                    PipeLane want = new PipeLane(
                            PipeLaneOffset.fromPixels(expected[0]),
                            PipeLaneOffset.fromPixels(expected[1]),
                            PipeLaneOffset.fromPixels(expected[2]));
                    PipeLane actual = PipeLane.onFace(face, u, v);
                    if (!actual.equals(want)) {
                        failures.add("onFace(" + face.getSerializedName() + ", " + u + ", " + v + ") = " + actual + ", art convention says " + want);
                    }
                }
            }
        }
        helper.assertTrue(failures.isEmpty(), "PipeLane.onFace disagrees with the art convention:\n" + String.join("\n", failures));
        helper.succeed();
    }

    /**
     * Pixel offsets of an anchor. On lateral faces, u points right when looking at the face from outside: with the
     * forward direction f (into the block) and up = Y, right = f x up = (-fz, 0, fx). Up/down faces use x for u and z for v.
     */
    private static int[] expectedOnFace(Direction face, int u, int v) {
        if (face.getAxis() == Direction.Axis.Y) {
            return new int[]{u, 0, v};
        }
        int fx = -face.getStepX();
        int fz = -face.getStepZ();
        return new int[]{-fz * u, v, fx * u};
    }

    // --- Blockstate rotation and BER transform vs flanges ---

    public static void flangesRotateWithBlockState(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof ApparatusBlock apparatus)) {
                continue;
            }
            String name = modelName(block);
            if (name == null) {
                continue;
            }
            JsonObject model = readJson(MODEL_DIR + name + ".json");
            JsonObject blockstate = readJson(BLOCKSTATE_DIR + name + ".json");
            if (model == null || blockstate == null) {
                failures.add(name + ": model or blockstate missing");
                continue;
            }
            Map<Direction, Set<PipeLane>> flanges = flanges(model, name, failures);
            boolean hasFacing = block.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING);

            for (Direction facing : hasFacing ? HORIZONTAL : List.of(Direction.NORTH)) {
                BlockState state = block.defaultBlockState();
                if (hasFacing) {
                    state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
                }
                Integer degrees = blockstateYDegrees(blockstate, name, hasFacing ? facing : null);
                if (degrees == null) {
                    failures.add(name + " facing " + facing.getSerializedName() + ": no blockstate entry for the model");
                    continue;
                }
                int turns = Math.floorMod(degrees / 90, 4);

                //expected world flanges: the blockstate rotates the model clockwise, like Direction.getClockWise()
                Map<Direction, Set<PipeLane>> expected = new EnumMap<>(Direction.class);
                for (Map.Entry<Direction, Set<PipeLane>> entry : flanges.entrySet()) {
                    Direction worldFace = rotateFace(entry.getKey(), turns);
                    for (PipeLane lane : entry.getValue()) {
                        int[] rotated = rotateOffset(lane, turns);
                        PipeLane worldLane = new PipeLane(
                                PipeLaneOffset.fromPixels(rotated[0]),
                                PipeLaneOffset.fromPixels(rotated[1]),
                                PipeLaneOffset.fromPixels(rotated[2])).inPlane(worldFace.getAxis());
                        expected.computeIfAbsent(worldFace, k -> new HashSet<>()).add(worldLane);
                    }

                    if (hasFacing) {
                        checkRendererTransform(failures, name, facing, entry.getKey(), entry.getValue(), turns);
                    }
                }

                for (Direction worldFace : Direction.values()) {
                    Set<PipeLane> actual = apparatus.getPipeAnchors(state, worldFace);
                    Set<PipeLane> want = expected.getOrDefault(worldFace, Set.of());
                    if (!actual.equals(want)) {
                        failures.add(name + " facing " + facing.getSerializedName() + " world " + worldFace.getSerializedName()
                                + ": getPipeAnchors " + actual + ", model flanges rotated by blockstate y=" + degrees + " give " + want);
                    }
                }
            }
        }
        helper.assertTrue(failures.isEmpty(), "Rotated anchors disagree with the blockstate rotation:\n" + String.join("\n", failures));
        helper.succeed();
    }

    /**
     * The block entity renderer draws moving parts with {@link StandaloneModels#facingTransform(Direction)}. It must move
     * every flange centre to the same place the blockstate rotation does.
     */
    private static void checkRendererTransform(List<String> failures, String name, Direction facing, Direction localFace,
                                               Set<PipeLane> lanes, int turns) {
        var transform = StandaloneModels.facingTransform(facing);
        for (PipeLane lane : lanes) {
            int[] offset = offsetOf(lane, localFace);
            int[] rotated = rotateVector(offset, turns);
            Vector3f actual = transform.transformPosition(
                    (8 + offset[0]) / 16F, (8 + offset[1]) / 16F, (8 + offset[2]) / 16F, new Vector3f());
            double[] want = {(8 + rotated[0]) / 16D, (8 + rotated[1]) / 16D, (8 + rotated[2]) / 16D};
            if (Math.abs(actual.x - want[0]) > EPSILON || Math.abs(actual.y - want[1]) > EPSILON || Math.abs(actual.z - want[2]) > EPSILON) {
                failures.add(name + " facing " + facing.getSerializedName() + ": facingTransform moves flange " + localFace.getSerializedName()
                        + " centre to " + actual + ", blockstate rotation gives " + want);
            }
        }
    }

    // --- Brass pipe models vs geometry ---

    public static void brassPipeModelsMatchGeometry(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (int i = 0; i < PipeLane.COUNT; i++) {
            PipeLane lane = PipeLane.fromIndex(i);
            String laneName = laneName(lane);

            double[] core = BrassPipeGeometry.coreBox(lane);
            for (Direction.Axis axis : Direction.Axis.values()) {
                double centre = lane.get(axis).centerPx();
                if (!near(core[axis.ordinal()], centre - 2) || !near(core[axis.ordinal() + 3], centre + 2)) {
                    failures.add(laneName + ": core is not 4px centred on " + centre + " along " + axis);
                }
            }
            JsonObject coreJson = readJson(MODEL_DIR + "brass_pipe/core_" + laneName + ".json");
            if (coreJson == null) {
                failures.add("core_" + laneName + ": generated model missing");
            } else if (!sameBox(boundingBox(coreJson), core)) {
                failures.add("core_" + laneName + ": generated box " + Arrays.toString(boundingBox(coreJson)) + " != geometry " + Arrays.toString(core));
            }

            for (Direction direction : Direction.values()) {
                double[] arm = BrassPipeGeometry.armBox(direction, lane);
                Direction.Axis armAxis = direction.getAxis();
                boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                double boundary = positive ? 16 : 0;
                if (!near(arm[armAxis.ordinal() + (positive ? 3 : 0)], boundary)) {
                    failures.add("arm_" + direction.getSerializedName() + "_" + laneName + ": does not reach the block boundary");
                }
                for (Direction.Axis axis : Direction.Axis.values()) {
                    if (axis == armAxis) {
                        continue;
                    }
                    double centre = lane.get(axis).centerPx();
                    double mid = (arm[axis.ordinal()] + arm[axis.ordinal() + 3]) / 2;
                    if (!near(mid, centre) || !near(arm[axis.ordinal() + 3] - arm[axis.ordinal()], 4)) {
                        failures.add("arm_" + direction.getSerializedName() + "_" + laneName + ": cross-section not 4px centred on the lane along " + axis);
                    }
                }

                String armName = "arm_" + direction.getSerializedName() + "_" + laneName;
                JsonObject armJson = readJson(MODEL_DIR + "brass_pipe/" + armName + ".json");
                if (armJson == null) {
                    failures.add(armName + ": generated model missing");
                } else if (!sameBox(boundingBox(armJson), arm)) {
                    failures.add(armName + ": generated box " + Arrays.toString(boundingBox(armJson)) + " != geometry " + Arrays.toString(arm));
                }
            }
        }
        helper.assertTrue(failures.isEmpty(), "Brass pipe models disagree with BrassPipeGeometry:\n" + String.join("\n", failures));
        helper.succeed();
    }

    // --- Helpers ---

    private static String modelName(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return NAMESPACE.equals(id.getNamespace()) ? id.getPath() : null;
    }

    /**
     * Collects the flush 6x6x1 flanges of a model as in-plane lanes of the north-facing frame, keyed by face.
     */
    private static Map<Direction, Set<PipeLane>> flanges(JsonObject model, String name, List<String> failures) {
        Map<Direction, Set<PipeLane>> result = new EnumMap<>(Direction.class);
        JsonArray elements = model.getAsJsonArray("elements");
        for (JsonElement element : elements) {
            JsonObject json = element.getAsJsonObject();
            double[] from = vec(json.getAsJsonArray("from"));
            double[] to = vec(json.getAsJsonArray("to"));

            int thin = -1;
            int thinCount = 0;
            for (int axis = 0; axis < 3; axis++) {
                if (to[axis] - from[axis] == 1) {
                    thin = axis;
                    thinCount++;
                }
            }
            if (thinCount != 1) {
                continue;
            }
            int a = (thin + 1) % 3;
            int b = (thin + 2) % 3;
            if (to[a] - from[a] != 6 || to[b] - from[b] != 6) {
                continue;
            }

            Direction face;
            if (from[thin] == 0) {
                face = Direction.fromAxisAndDirection(Direction.Axis.values()[thin], Direction.AxisDirection.NEGATIVE);
            } else if (to[thin] == 16) {
                face = Direction.fromAxisAndDirection(Direction.Axis.values()[thin], Direction.AxisDirection.POSITIVE);
            } else {
                continue;
            }

            String elementName = json.has("name") ? json.get("name").getAsString() : "<unnamed>";
            PipeLaneOffset[] offsets = new PipeLaneOffset[3];
            boolean onLattice = true;
            for (int axis = 0; axis < 3; axis++) {
                if (axis == thin) {
                    offsets[axis] = PipeLaneOffset.CENTER;
                    continue;
                }
                double centre = (from[axis] + to[axis]) / 2 - 8;
                if (!isLattice(centre)) {
                    onLattice = false;
                    break;
                }
                offsets[axis] = PipeLaneOffset.fromPixels((int) Math.round(centre));
            }
            if (!onLattice) {
                failures.add(name + " " + elementName + ": flange is not centred on the 3x3 lane grid");
                continue;
            }
            result.computeIfAbsent(face, k -> new HashSet<>()).add(new PipeLane(offsets[0], offsets[1], offsets[2]));
        }
        return result;
    }

    /**
     * @return the Y rotation in degrees of the blockstate entry that applies the given model, for the given facing
     * (or the only entry if the block has no facing), or null if there is no such entry
     */
    private static Integer blockstateYDegrees(JsonObject blockstate, String name, Direction facing) {
        if (!blockstate.has("multipart")) {
            return null;
        }
        String modelId = NAMESPACE + ":block/" + name;
        for (JsonElement element : blockstate.getAsJsonArray("multipart")) {
            JsonObject part = element.getAsJsonObject();
            JsonObject apply = part.getAsJsonObject("apply");
            if (apply == null || !modelId.equals(apply.get("model").getAsString())) {
                continue;
            }
            if (facing == null) {
                return apply.has("y") ? apply.get("y").getAsInt() : 0;
            }
            JsonObject when = part.getAsJsonObject("when");
            if (when != null && when.has("facing") && when.get("facing").getAsString().equals(facing.getSerializedName())) {
                return apply.has("y") ? apply.get("y").getAsInt() : 0;
            }
        }
        return null;
    }

    /**
     * Rotates a face clockwise around Y the given number of times, as the blockstate does. Vertical faces stay.
     */
    private static Direction rotateFace(Direction face, int turns) {
        Direction result = face;
        if (face.getAxis().isHorizontal()) {
            for (int i = 0; i < turns; i++) {
                result = result.getClockWise();
            }
        }
        return result;
    }

    private static int[] rotateOffset(PipeLane lane, int turns) {
        return rotateVector(offsetOf(lane, null), turns);
    }

    /**
     * Rotates an offset vector clockwise around Y: (x, z) to (-z, x), which takes north to east.
     */
    private static int[] rotateVector(int[] v, int turns) {
        int[] result = v.clone();
        for (int i = 0; i < turns; i++) {
            result = new int[]{-result[2], result[1], result[0]};
        }
        return result;
    }

    /**
     * @return the lane offsets in pixels, with the component along {@code normal} replaced by the flange offset (+-8)
     * when given, so that the result is the flange centre relative to the block centre
     */
    private static int[] offsetOf(PipeLane lane, Direction normal) {
        int[] offset = {lane.x().offset(), lane.y().offset(), lane.z().offset()};
        if (normal != null) {
            offset[0] += 8 * normal.getStepX();
            offset[1] += 8 * normal.getStepY();
            offset[2] += 8 * normal.getStepZ();
        }
        return offset;
    }

    private static double[] boundingBox(JsonObject model) {
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject json = element.getAsJsonObject();
            double[] from = vec(json.getAsJsonArray("from"));
            double[] to = vec(json.getAsJsonArray("to"));
            for (int axis = 0; axis < 3; axis++) {
                box[axis] = Math.min(box[axis], from[axis]);
                box[axis + 3] = Math.max(box[axis + 3], to[axis]);
            }
        }
        return box;
    }

    private static boolean sameBox(double[] a, double[] b) {
        for (int i = 0; i < 6; i++) {
            if (!near(a[i], b[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean isLattice(double centre) {
        return near(centre, -4) || near(centre, 0) || near(centre, 4);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < EPSILON;
    }

    private static String laneName(PipeLane lane) {
        return lane.x().getSerializedName() + "_" + lane.y().getSerializedName() + "_" + lane.z().getSerializedName();
    }

    private static double[] vec(JsonArray array) {
        return new double[]{array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble()};
    }

    private static JsonObject readJson(String path) {
        try (InputStream in = ApparatusPipeAlignmentGameTests.class.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read " + path, e);
        }
    }
}
