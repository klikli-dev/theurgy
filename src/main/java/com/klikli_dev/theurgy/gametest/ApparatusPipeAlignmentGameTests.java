// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDRegistry;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLaneOffset;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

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
    private static final String GECKOLIB_MODEL_DIR = "/assets/theurgy/geckolib/models/block/";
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
            if (!(block instanceof ApparatusBlock apparatus) || block instanceof ApparatusPipe) {
                continue;
            }
            if (block instanceof MercuryFluxBatteryBlock) {
                continue; // a jar without flanges: pipes reach in to it, checked by mercury_flux_battery_pipe_fit
            }
            if (block instanceof HandCrankBlock) {
                continue; // its 6x6 mounting plate presses against the host, it is not a brass pipe flange
            }
            String name = modelName(block);
            if (name == null) {
                continue;
            }
            checked++;
            JsonObject geoModel = readGeoModel(name);
            Map<Direction, Set<PipeLane>> flanges;
            if (geoModel != null) {
                flanges = geoFlanges(geoModel, name, failures);
            } else {
                JsonObject model = readJson(MODEL_DIR + name + ".json");
                if (model == null) {
                    failures.add(name + ": static block model missing");
                    continue;
                }
                flanges = flanges(model, name, failures);
            }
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
            if (!(block instanceof ApparatusBlock apparatus) || block instanceof ApparatusPipe) {
                continue;
            }
            if (block instanceof MercuryFluxBatteryBlock) {
                continue; // a jar without flanges: pipes reach in to it, checked by mercury_flux_battery_pipe_fit
            }
            if (block instanceof HandCrankBlock) {
                continue; // its 6x6 mounting plate presses against the host, it is not a brass pipe flange
            }
            String name = modelName(block);
            if (name == null) {
                continue;
            }
            JsonObject geoModel = readGeoModel(name);
            JsonObject blockstate = readJson(BLOCKSTATE_DIR + name + ".json");
            if (blockstate == null) {
                failures.add(name + ": blockstate missing");
                continue;
            }
            Map<Direction, Set<PipeLane>> flanges;
            boolean isGeckoLib = geoModel != null;
            if (isGeckoLib) {
                flanges = geoFlanges(geoModel, name, failures);
                Integer singleDegrees = blockstateYDegrees(blockstate, name, null);
                if (singleDegrees == null || singleDegrees != 0) {
                    failures.add(name + ": GeckoLib apparatus must use a single unrotated particle blockstate");
                    continue;
                }
            } else {
                JsonObject model = readJson(MODEL_DIR + name + ".json");
                if (model == null) {
                    failures.add(name + ": model missing");
                    continue;
                }
                flanges = flanges(model, name, failures);
            }
            boolean hasFacing = block.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING);

            for (Direction facing : hasFacing ? HORIZONTAL : List.of(Direction.NORTH)) {
                BlockState state = block.defaultBlockState();
                if (hasFacing) {
                    state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
                }
                int turns;
                int degrees;
                if (isGeckoLib) {
                    // GeoBlockRenderer.tryRotateByBlockstate rotates NORTH=0, EAST=90 CW (1 turn), SOUTH=180 (2 turns), WEST=270 CW (3 turns)
                    turns = hasFacing ? facingTurns(facing) : 0;
                    degrees = turns * 90;
                } else {
                    Integer bsDegrees = blockstateYDegrees(blockstate, name, hasFacing ? facing : null);
                    if (bsDegrees == null) {
                        failures.add(name + " facing " + facing.getSerializedName() + ": no blockstate entry for the model");
                        continue;
                    }
                    degrees = bsDegrees;
                    turns = Math.floorMod(degrees / 90, 4);
                }

                //expected world flanges: the blockstate/renderer rotates the model clockwise, like Direction.getClockWise()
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

    // --- Brass pipe models vs geometry ---

    public static void brassPipeModelsMatchGeometry(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();

        double[] hub = BrassPipeGeometry.hubBox();
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (!near(hub[axis.ordinal()], 6) || !near(hub[axis.ordinal() + 3], 10)) {
                failures.add("hubBox is not [6..10] along " + axis + ": " + Arrays.toString(hub));
            }
        }

        for (Direction direction : Direction.values()) {
            List<double[]> straight = BrassPipeGeometry.armBoxes(direction, PipeLane.CENTER);
            if (straight.size() != 1) {
                failures.add("straight arm " + direction + " expected 1 box, got " + straight.size());
                continue;
            }
            double[] arm = straight.get(0);
            Direction.Axis armAxis = direction.getAxis();
            boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            double boundary = positive ? 16 : 0;
            if (!near(arm[armAxis.ordinal() + (positive ? 3 : 0)], boundary)) {
                failures.add("straight arm " + direction + " does not reach boundary " + boundary);
            }
            for (Direction.Axis axis : Direction.Axis.values()) {
                if (axis == armAxis) {
                    continue;
                }
                double mid = (arm[axis.ordinal()] + arm[axis.ordinal() + 3]) / 2.0;
                if (!near(mid, 8) || !near(arm[axis.ordinal() + 3] - arm[axis.ordinal()], 4)) {
                    failures.add("straight arm " + direction + " cross-section not 4px centered along " + axis);
                }
            }

            for (int i = 0; i < PipeLane.COUNT; i++) {
                PipeLane lane = PipeLane.fromIndex(i).inPlane(armAxis);
                if (lane.equals(PipeLane.CENTER)) {
                    continue;
                }
                List<BrassPipeGeometry.Segment> segments = BrassPipeGeometry.armSegments(direction, lane);
                List<double[]> structural = new ArrayList<>();
                for (BrassPipeGeometry.Segment seg : segments) {
                    double[] b = seg.box();
                    for (int axis = 0; axis < 3; axis++) {
                        if (b[axis] < -EPSILON || b[axis + 3] > 16.0 + EPSILON || b[axis] >= b[axis + 3]) {
                            failures.add("routed arm " + direction + " " + laneName(lane) + " out of [0..16] bounds: " + Arrays.toString(b));
                        }
                    }
                    if (seg.kind() != BrassPipeGeometry.SegmentKind.JOG_BAND) {
                        structural.add(b);
                    }
                }
                if (structural.isEmpty()) {
                    failures.add("routed arm " + direction + " " + laneName(lane) + " produced no structural segments");
                    continue;
                }
                double[] last = structural.get(structural.size() - 1);
                if (!near(last[armAxis.ordinal() + (positive ? 3 : 0)], boundary)) {
                    failures.add("routed arm " + direction + " " + laneName(lane) + " last segment does not reach boundary " + boundary);
                }
                for (Direction.Axis axis : Direction.Axis.values()) {
                    if (axis == armAxis) {
                        continue;
                    }
                    double targetCenter = lane.get(axis).centerPx();
                    double mid = (last[axis.ordinal()] + last[axis.ordinal() + 3]) / 2.0;
                    if (!near(mid, targetCenter) || !near(last[axis.ordinal() + 3] - last[axis.ordinal()], 4)) {
                        failures.add("routed arm " + direction + " " + laneName(lane) + " stub not 4px centered on " + targetCenter + " along " + axis);
                    }
                }
                for (int a = 0; a < structural.size(); a++) {
                    if (boxesOverlap(hub, structural.get(a))) {
                        failures.add("routed arm " + direction + " " + laneName(lane) + " overlaps hub: " + Arrays.toString(structural.get(a)));
                    }
                    for (int b = a + 1; b < structural.size(); b++) {
                        if (boxesOverlap(structural.get(a), structural.get(b))) {
                            failures.add("routed arm " + direction + " " + laneName(lane) + " has overlapping segments");
                        }
                    }
                }
            }
        }

        if (readJson(BLOCKSTATE_DIR + "brass_pipe.json") == null) {
            failures.add("blockstates/brass_pipe.json missing");
        }
        if (readJson(MODEL_DIR + "brass_pipe.json") == null) {
            failures.add("models/block/brass_pipe.json missing");
        }
        if (readJson("/assets/theurgy/models/item/brass_pipe.json") == null) {
            failures.add("models/item/brass_pipe.json missing");
        }

        helper.assertTrue(failures.isEmpty(), "Brass pipe geometry/models check failed:\n" + String.join("\n", failures));
        helper.succeed();
    }

    private static boolean boxesOverlap(double[] a, double[] b) {
        return a[0] + EPSILON < b[3] && a[3] - EPSILON > b[0]
                && a[1] + EPSILON < b[4] && a[4] - EPSILON > b[1]
                && a[2] + EPSILON < b[5] && a[5] - EPSILON > b[2];
    }

    // --- In-world HUD & Jade block names ---

    public static void allApparatusBlocksHaveHudTitleAndTranslation(GameTestHelper helper) {
        JsonObject enUs = readJson("/assets/theurgy/lang/en_us.json");
        helper.assertTrue(enUs != null, "en_us.json language file missing");

        List<Block> blocks = List.of(
                BlockRegistry.BRASS_PIPE.get(),
                BlockRegistry.HEATER.get(),
                BlockRegistry.MERCURIAL_HEATER.get(),
                BlockRegistry.CALCINATION_KILN.get(),
                BlockRegistry.CRYSTALLIZER.get(),
                BlockRegistry.COLLECTOR.get(),
                BlockRegistry.TANK.get(),
                BlockRegistry.BOILER.get(),
                BlockRegistry.STEAM_ENGINE.get(),
                BlockRegistry.MERCURIAL_ENGINE.get(),
                BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(),
                BlockRegistry.BELLOWS.get(),
                BlockRegistry.GRINDER.get(),
                BlockRegistry.PUMP.get(),
                BlockRegistry.DISTILLATION_CHAMBER.get(),
                BlockRegistry.MACERATION_VESSEL.get(),
                BlockRegistry.CENTRIFUGE_MOTOR.get(),
                BlockRegistry.CENTRIFUGE_CHAMBER.get(),
                BlockRegistry.CENTRIFUGE_CAP.get(),
                BlockRegistry.PELICAN_VESSEL.get(),
                BlockRegistry.PELICAN_SIPHON.get(),
                BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(),
                BlockRegistry.SAL_AMMONIAC_CONDENSER.get(),
                BlockRegistry.INCUBATION_PEDESTAL.get(),
                BlockRegistry.DIVINATION_CRADLE.get(),
                BlockRegistry.SALT_VESSEL.get(),
                BlockRegistry.MERCURY_VESSEL.get(),
                BlockRegistry.SULFUR_VESSEL.get(),
                BlockRegistry.SULFUR_REGULATOR.get(),
                BlockRegistry.SALT_SELECTOR.get(),
                BlockRegistry.MERCURY_SELECTOR.get(),
                BlockRegistry.COAGULATION_MOLD.get(),
                BlockRegistry.FLUX_COIL.get()
        );

        BlockPos relPos = new BlockPos(1, 1, 1);
        BlockPos absPos = helper.absolutePos(relPos);
        List<String> failures = new ArrayList<>();

        for (Block block : blocks) {
            helper.setBlock(relPos, block);
            String name = modelName(block);
            ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), absPos);
            var expectedTitle = helper.getLevel().getBlockEntity(absPos) instanceof ApparatusControllerBlockEntity controller
                    ? Component.translatable("theurgy.apparatus.hud.title_with_block",
                            controller.getMachineType().displayName(),
                            block.getName().copy().withStyle(ChatFormatting.GOLD))
                    : block.getName();
            if (snapshot.isEmpty() || !snapshot.title().equals(expectedTitle)) {
                failures.add(name + ": ApparatusHudSnapshot title mismatch (" + snapshot.title() + ")");
            }
            String key = block.getDescriptionId();
            if (!enUs.has(key) || enUs.get(key).getAsString().isBlank()) {
                failures.add(name + ": missing or blank translation key " + key);
            }
        }

        List<Block> wireAndConnectorBlocks = List.of(
                BlockRegistry.LOGISTICS_CONNECTION_NODE.get(),
                BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(),
                BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(),
                BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(),
                BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get(),
                BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get(),
                BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(),
                BlockRegistry.MERCURY_FLUX_RELAY.get()
        );
        ServerLevel level = helper.getLevel();
        for (Block block : wireAndConnectorBlocks) {
            helper.setBlock(relPos, block);
            BlockPos abs = helper.absolutePos(relPos);
            String name = modelName(block);
            String key = block.getDescriptionId();
            if (!enUs.has(key) || enUs.get(key).getAsString().isBlank()) {
                failures.add(name + ": missing or blank translation key " + key);
            }
            if (!InWorldHUDRegistry.hasProviders(level, abs)) {
                failures.add(name + ": no applicable Theurgy HUD");
            }
            InWorldHUDBuilder builder = new InWorldHUDBuilder();
            builder.append(InWorldHUDRegistry.gatherClientSnapshot(level, abs));
            builder.append(InWorldHUDRegistry.gatherServerSnapshot(null, level, abs));
            InWorldHUDSnapshot hud = builder.build();
            if (hud.isEmpty() || !hud.title().filter(title -> !title.getString().isBlank()).isPresent()) {
                failures.add(name + ": missing Theurgy HUD title (" + hud.title() + ")");
            } else if (!hud.title().get().equals(block.getName())) {
                failures.add(name + ": Theurgy HUD title does not match the block name (" + hud.title() + ")");
            }
            if (!ApparatusHud.isApparatusTarget(block)) {
                failures.add(name + ": wire endpoint must be an ApparatusHud target");
                continue;
            }
            ApparatusHudSnapshot crosshair = ApparatusHudSnapshot.gather(level, abs);
            if (crosshair.isEmpty() || !crosshair.title().equals(block.getName())) {
                failures.add(name + ": crosshair HUD title mismatch (" + crosshair.title() + ")");
            }
            List<ApparatusInfoRow> rows = ApparatusHud.buildRows(crosshair, level, abs, true);
            if (rows.isEmpty() || !rows.getFirst().text().equals(block.getName())) {
                failures.add(name + ": crosshair HUD rows must start with the block name");
                continue;
            }
            List<String> rowKeys = rows.stream().map(row -> translationKey(row.text())).toList();
            if (block == BlockRegistry.LOGISTICS_CONNECTION_NODE.get()) {
                if (!rowKeys.contains(TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES)
                        || !rowKeys.contains(TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS)) {
                    failures.add(name + ": crosshair HUD must show wire and connector counts, got " + rowKeys);
                }
            }
            if (block == BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get()
                    || block == BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get()) {
                if (!rowKeys.contains(TheurgyConstants.I18n.Message.CONNECTOR_HUD_DIRECTION)
                        || !rowKeys.contains(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TARGET)
                        || !rowKeys.contains(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER)
                        || !rowKeys.contains("theurgy.apparatus.hud.mercury_flux_colour")) {
                    failures.add(name + ": crosshair HUD is missing connector rows, got " + rowKeys);
                }
                if (rowKeys.stream().noneMatch(rowKey -> rowKey.startsWith(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX))) {
                    failures.add(name + ": crosshair HUD must show the connector status, got " + rowKeys);
                }
            }
            if (block == BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                    || block == BlockRegistry.MERCURY_FLUX_TRANSMITTER.get()
                    || block == BlockRegistry.MERCURY_FLUX_RELAY.get()) {
                if (!rowKeys.contains("theurgy.apparatus.hud.mercury_flux_flow")
                        || !rowKeys.contains("theurgy.apparatus.hud.mercury_flux")) {
                    failures.add(name + ": crosshair HUD is missing flux infrastructure rows, got " + rowKeys);
                }
            }
        }

        helper.assertTrue(failures.isEmpty(), "Apparatus HUD/translation checks failed:\n" + String.join("\n", failures));
        helper.succeed();
    }

    // --- Helpers ---

    private static String modelName(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return NAMESPACE.equals(id.getNamespace()) ? id.getPath() : null;
    }

    private static String translationKey(Component component) {
        return component.getContents() instanceof TranslatableContents translatable
                ? translatable.getKey()
                : component.getString();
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
            String elementName = json.has("name") ? json.get("name").getAsString() : "<unnamed>";
            collectFlange(result, from, to, elementName, name, failures);
        }
        return result;
    }

    private static JsonObject readGeoModel(String name) {
        return readJson(GECKOLIB_MODEL_DIR + name + ".geo.json");
    }

    private static Map<Direction, Set<PipeLane>> geoFlanges(JsonObject geoModel, String name, List<String> failures) {
        Map<Direction, Set<PipeLane>> result = new EnumMap<>(Direction.class);
        JsonArray geometries = geoModel.getAsJsonArray("minecraft:geometry");
        if (geometries == null || geometries.isEmpty()) {
            return result;
        }
        JsonArray bones = geometries.get(0).getAsJsonObject().getAsJsonArray("bones");
        if (bones == null) {
            return result;
        }
        for (JsonElement boneEl : bones) {
            JsonObject bone = boneEl.getAsJsonObject();
            if (!bone.has("cubes")) {
                continue;
            }
            String boneName = bone.has("name") ? bone.get("name").getAsString() : "<bone>";
            //The pedestal flux ports are a separate connector, not brass pipe flanges.
            if (boneName.startsWith("flux_port_")) {
                continue;
            }
            int index = 0;
            for (JsonElement cubeEl : bone.getAsJsonArray("cubes")) {
                JsonObject cube = cubeEl.getAsJsonObject();
                index++;
                if (cube.has("rotation")) {
                    double[] rot = vec(cube.getAsJsonArray("rotation"));
                    if (!near(rot[0], 0) || !near(rot[1], 0) || !near(rot[2], 0)) {
                        continue;
                    }
                }
                double[] origin = vec(cube.getAsJsonArray("origin"));
                double[] size = vec(cube.getAsJsonArray("size"));
                double[] from = {8.0 - (origin[0] + size[0]), origin[1], 8.0 + origin[2]};
                double[] to = {8.0 - origin[0], origin[1] + size[1], 8.0 + origin[2] + size[2]};
                collectFlange(result, from, to, boneName + "[" + index + "]", name, failures);
            }
        }
        return result;
    }

    private static void collectFlange(Map<Direction, Set<PipeLane>> result, double[] from, double[] to,
                                      String elementName, String name, List<String> failures) {
        int thin = -1;
        int thinCount = 0;
        for (int axis = 0; axis < 3; axis++) {
            if (near(to[axis] - from[axis], 1)) {
                thin = axis;
                thinCount++;
            }
        }
        if (thinCount != 1) {
            return;
        }
        int a = (thin + 1) % 3;
        int b = (thin + 2) % 3;
        if (!near(to[a] - from[a], 6) || !near(to[b] - from[b], 6)) {
            return;
        }

        Direction face;
        if (near(from[thin], 0)) {
            face = Direction.fromAxisAndDirection(Direction.Axis.values()[thin], Direction.AxisDirection.NEGATIVE);
        } else if (near(to[thin], 16)) {
            face = Direction.fromAxisAndDirection(Direction.Axis.values()[thin], Direction.AxisDirection.POSITIVE);
        } else {
            return;
        }

        PipeLaneOffset[] offsets = new PipeLaneOffset[3];
        for (int axis = 0; axis < 3; axis++) {
            if (axis == thin) {
                offsets[axis] = PipeLaneOffset.CENTER;
                continue;
            }
            double centre = (from[axis] + to[axis]) / 2 - 8;
            if (!isLattice(centre)) {
                failures.add(name + " " + elementName + ": flange is not centred on the 3x3 lane grid");
                return;
            }
            offsets[axis] = PipeLaneOffset.fromPixels((int) Math.round(centre));
        }
        result.computeIfAbsent(face, k -> new HashSet<>()).add(new PipeLane(offsets[0], offsets[1], offsets[2]));
    }

    private static int facingTurns(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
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
