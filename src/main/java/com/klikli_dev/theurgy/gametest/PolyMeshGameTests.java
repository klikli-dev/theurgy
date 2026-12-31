// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.PolyMeshData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates the faceted {@code poly_mesh} and OBJ replacement geometry in the GeckoLib and baked models:
 * every edge is shared by exactly two faces, the winding is outward, and the mesh parser used by the client loader
 * produces the expected faces.
 */
public class PolyMeshGameTests {

    private static final String GECKOLIB_DIR = "/assets/theurgy/geckolib/models/block/";
    private static final String MODEL_DIR = "/assets/theurgy/models/block/";

    private record ExpectedMesh(String model, String bone, int faces, boolean convex, int keptCubes) {
    }

    private PolyMeshGameTests() {
    }

    public static void closedWoundOutwardAndBaked(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        List<ExpectedMesh> expected = List.of(
                new ExpectedMesh("excitation_coil", "crystal", 90, true, 0),
                new ExpectedMesh("excitation_coil", "shard", 52, true, 0),
                new ExpectedMesh("mercury_flux_relay", "crystal", 28, true, 0),
                new ExpectedMesh("mercury_flux_relay", "lens", 9, true, 0),
                new ExpectedMesh("mercury_flux_relay", "base", 74, false, 10),
                new ExpectedMesh("mercury_flux_transmitter", "crystal", 58, true, 0),
                new ExpectedMesh("mercury_flux_transmitter", "base", 76, false, 14),
                new ExpectedMesh("mercury_flux_receiver", "base", 64, false, 2),
                new ExpectedMesh("mercury_flux_receiver", "head", 144, false, 0),
                new ExpectedMesh("mercury_flux_receiver", "lens", 56, true, 0),
                new ExpectedMesh("flux_coil", "windings", 128, false, 0),
                new ExpectedMesh("flux_coil", "core_glow", 24, true, 0)
        );
        for (ExpectedMesh entry : expected) {
            try {
                JsonObject root = readJson(GECKOLIB_DIR + entry.model() + ".geo.json");
                JsonObject geometry = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
                JsonObject bones = new JsonObject();
                for (var candidate : geometry.getAsJsonArray("bones")) {
                    bones.add(candidate.getAsJsonObject().get("name").getAsString(), candidate.getAsJsonObject());
                }
                JsonObject bone = bones.getAsJsonObject(entry.bone());
                if (bone == null) {
                    failures.add(entry.model() + "/" + entry.bone() + ": missing bone");
                    continue;
                }
                if (!bone.has("poly_mesh")) {
                    failures.add(entry.model() + "/" + entry.bone() + ": no poly_mesh");
                    continue;
                }
                Map<String, JsonObject> loaderMeshes = PolyMeshData.extractPolyMeshes(root);
                if (!loaderMeshes.containsKey(entry.bone())) {
                    failures.add(entry.model() + "/" + entry.bone() + ": loader cannot find poly_mesh");
                    continue;
                }
                int keptCubes = bone.has("cubes") ? bone.getAsJsonArray("cubes").size() : 0;
                if (keptCubes != entry.keptCubes()) {
                    failures.add(entry.model() + "/" + entry.bone() + ": expected " + entry.keptCubes()
                            + " cubes kept, found " + keptCubes);
                }
                JsonObject mesh = loaderMeshes.get(entry.bone());
                int textureWidth = geometry.getAsJsonObject("description").get("texture_width").getAsInt();
                int textureHeight = geometry.getAsJsonObject("description").get("texture_height").getAsInt();
                boolean mirror = bone.has("mirror") && bone.get("mirror").getAsBoolean();
                List<PolyMeshData.Face> faces = PolyMeshData.fromJson(mesh, textureWidth, textureHeight, mirror);
                if (faces.size() != entry.faces()) {
                    failures.add(entry.model() + "/" + entry.bone() + ": expected " + entry.faces()
                            + " parsed faces, found " + faces.size());
                }
                if (mesh.has("polys") && mesh.getAsJsonArray("polys").size() != faces.size()) {
                    failures.add(entry.model() + "/" + entry.bone() + ": parser dropped faces ("
                            + faces.size() + "/" + mesh.getAsJsonArray("polys").size() + ")");
                }
                validateTopology(entry.model() + "/" + entry.bone(), faces, entry.convex(), failures);
            } catch (Exception ex) {
                failures.add(entry.model() + "/" + entry.bone() + ": " + ex);
            }
        }

        validateConnector(failures);

        if (!failures.isEmpty()) {
            helper.fail("Mesh geometry validation failed:\n" + String.join("\n", failures));
            return;
        }
        helper.succeed();
    }

    private static void validateConnector(List<String> failures) {
        try {
            JsonObject composite = readJson(MODEL_DIR + "logistics_mercury_flux_connector.json");
            JsonObject activeComposite = readJson(MODEL_DIR + "logistics_mercury_flux_connector_active.json");
            JsonObject body = readJson(MODEL_DIR + "logistics_mercury_flux_connector_body.json");
            JsonObject crystalModel = readJson(MODEL_DIR + "logistics_mercury_flux_connector_crystal.json");
            JsonObject activeCrystalModel = readJson(MODEL_DIR + "logistics_mercury_flux_connector_crystal_active.json");
            for (var entry : Map.of("inactive", composite, "active", activeComposite).entrySet()) {
                if (!"neoforge:composite".equals(entry.getValue().get("loader").getAsString())) {
                    failures.add("connector " + entry.getKey() + ": not a composite model");
                }
                JsonObject children = entry.getValue().getAsJsonObject("children");
                if (!children.has("body") || !children.has("crystal")) {
                    failures.add("connector " + entry.getKey() + ": composite children incomplete");
                }
            }
            if (!"neoforge:obj".equals(crystalModel.get("loader").getAsString())
                    || !"neoforge:obj".equals(activeCrystalModel.get("loader").getAsString())) {
                failures.add("connector crystal: not an OBJ child model");
            }
            if (!activeCrystalModel.getAsJsonObject("textures").get("crystal").getAsString().endsWith("_active")) {
                failures.add("connector active crystal: wrong texture");
            }
            if (body.has("elements")) {
                for (var element : body.getAsJsonArray("elements")) {
                    if (element.getAsJsonObject().has("name")
                            && "crystal".equals(element.getAsJsonObject().get("name").getAsString())) {
                        failures.add("connector body: old crystal cube elements remain");
                        break;
                    }
                }
            }
            List<ObjFace> faces = readObj(MODEL_DIR + "logistics_mercury_flux_connector_crystal.obj");
            if (faces.size() != 22) {
                failures.add("connector OBJ: expected 22 faces, found " + faces.size());
            }
            validateObjTopology(faces, failures);
        } catch (Exception ex) {
            failures.add("connector: " + ex);
        }
    }

    private static void validateTopology(String name, List<PolyMeshData.Face> faces, boolean convex,
                                         List<String> failures) {
        Map<String, Integer> edges = new HashMap<>();
        Vec3 vertexAverage = Vec3.ZERO;
        int vertexCount = 0;
        double volume = 0;
        for (PolyMeshData.Face face : faces) {
            PolyMeshData.Vertex[] vertices = face.vertices();
            int count = face.vertexCount();
            if (count != 3 && count != 4) {
                failures.add(name + ": face with " + count + " vertices");
                continue;
            }
            for (int i = 0; i < count; i++) {
                Vec3 a = vertices[i].position();
                Vec3 b = vertices[(i + 1) % count].position();
                String key = edgeKey(a, b);
                edges.merge(key, 1, Integer::sum);
                vertexAverage = vertexAverage.add(a);
                vertexCount++;
            }
            Vec3 cross = vertices[1].position().subtract(vertices[0].position())
                    .cross(vertices[2].position().subtract(vertices[0].position()));
            if (cross.lengthSqr() < 1.0e-12) {
                failures.add(name + ": degenerate face");
                continue;
            }
            if (cross.normalize().dot(face.normal()) < 0.99) {
                failures.add(name + ": winding does not match outward normal");
            }
            Vec3 faceCenter = Vec3.ZERO;
            for (int i = 0; i < count; i++) {
                faceCenter = faceCenter.add(vertices[i].position());
            }
            faceCenter = faceCenter.scale(1.0 / count);
            if (convex) {
                // checked after the average is known
            }
            if (count == 3) {
                volume += signedVolume(vertices[0].position(), vertices[1].position(), vertices[2].position());
            } else {
                volume += signedVolume(vertices[0].position(), vertices[1].position(), vertices[2].position());
                volume += signedVolume(vertices[0].position(), vertices[2].position(), vertices[3].position());
            }
        }
        if (vertexCount > 0) {
            vertexAverage = vertexAverage.scale(1.0 / vertexCount);
        }
        if (convex && vertexCount > 0) {
            for (PolyMeshData.Face face : faces) {
                Vec3 faceCenter = Vec3.ZERO;
                for (int i = 0; i < face.vertexCount(); i++) {
                    faceCenter = faceCenter.add(face.vertices()[i].position());
                }
                faceCenter = faceCenter.scale(1.0 / face.vertexCount());
                if (face.normal().dot(faceCenter.subtract(vertexAverage)) <= 0) {
                    failures.add(name + ": face normal points inward");
                    break;
                }
            }
        }
        for (var edge : edges.entrySet()) {
            if (edge.getValue() != 2) {
                failures.add(name + ": edge shared by " + edge.getValue() + " faces");
                break;
            }
        }
        if (volume <= 0) {
            failures.add(name + ": mesh is wound inward (signed volume " + volume + ")");
        }
    }

    private static double signedVolume(Vec3 a, Vec3 b, Vec3 c) {
        return a.dot(b.cross(c)) / 6.0;
    }

    private static String edgeKey(Vec3 a, Vec3 b) {
        String ka = key(a);
        String kb = key(b);
        return ka.compareTo(kb) <= 0 ? ka + "|" + kb : kb + "|" + ka;
    }

    private static String key(Vec3 p) {
        return Math.round(p.x * 10000) + "," + Math.round(p.y * 10000) + "," + Math.round(p.z * 10000);
    }

    private static JsonObject readJson(String resource) throws IOException {
        try (InputStream stream = PolyMeshGameTests.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("missing resource " + resource);
            }
            JsonObject object = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            return object;
        }
    }

    private record ObjFace(Vec3[] positions, Vec3 normal, int count) {
    }

    private static List<ObjFace> readObj(String resource) throws IOException {
        List<Vec3> positions = new ArrayList<>();
        List<Vec3> normals = new ArrayList<>();
        List<ObjFace> faces = new ArrayList<>();
        try (InputStream stream = PolyMeshGameTests.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("missing resource " + resource);
            }
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String rawLine : text.split("\\R")) {
                String line = rawLine.trim();
                if (line.startsWith("v ")) {
                    String[] parts = line.split("\\s+");
                    positions.add(new Vec3(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3])));
                } else if (line.startsWith("vn ")) {
                    String[] parts = line.split("\\s+");
                    normals.add(new Vec3(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3])).normalize());
                } else if (line.startsWith("f ")) {
                    String[] parts = line.split("\\s+");
                    int count = parts.length - 1;
                    Vec3[] facePositions = new Vec3[count];
                    Vec3 normal = null;
                    for (int i = 0; i < count; i++) {
                        String[] corner = parts[i + 1].split("/");
                        facePositions[i] = positions.get(Integer.parseInt(corner[0]) - 1);
                        if (corner.length > 2 && !corner[2].isEmpty()) {
                            normal = normals.get(Integer.parseInt(corner[2]) - 1);
                        }
                    }
                    faces.add(new ObjFace(facePositions, normal, count));
                }
            }
        }
        return faces;
    }

    private static void validateObjTopology(List<ObjFace> faces, List<String> failures) {
        Map<String, Integer> edges = new HashMap<>();
        double volume = 0;
        for (ObjFace face : faces) {
            for (int i = 0; i < face.count(); i++) {
                edges.merge(edgeKey(face.positions()[i], face.positions()[(i + 1) % face.count()]), 1, Integer::sum);
            }
            Vec3 cross = face.positions()[1].subtract(face.positions()[0])
                    .cross(face.positions()[2].subtract(face.positions()[0]));
            if (cross.lengthSqr() < 1.0e-12) {
                failures.add("connector OBJ: degenerate face");
                continue;
            }
            if (face.normal() == null || cross.normalize().dot(face.normal()) < 0.99) {
                failures.add("connector OBJ: winding does not match outward normal");
            }
            if (face.count() != 3 && face.count() != 4) {
                failures.add("connector OBJ: face with " + face.count() + " vertices");
                continue;
            }
            if (face.count() == 3) {
                volume += signedVolume(face.positions()[0], face.positions()[1], face.positions()[2]);
            } else {
                volume += signedVolume(face.positions()[0], face.positions()[1], face.positions()[2]);
                volume += signedVolume(face.positions()[0], face.positions()[2], face.positions()[3]);
            }
        }
        for (var edge : edges.entrySet()) {
            if (edge.getValue() != 2) {
                failures.add("connector OBJ: edge shared by " + edge.getValue() + " faces");
                break;
            }
        }
        if (volume <= 0) {
            failures.add("connector OBJ: mesh is wound inward");
        }
    }
}
