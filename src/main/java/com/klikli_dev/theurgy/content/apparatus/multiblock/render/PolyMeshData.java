// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-free reader for Bedrock {@code poly_mesh} data.
 * <p>
 * Polygons use the same handedness as Bedrock cube faces in model space: viewed from outside the model, vertices are
 * clockwise. GeckoLib reflects model space on X (as it does for cubes), which turns that winding into the outward
 * winding used by the renderer. Normals are authored pointing outwards in model space and have their X component
 * negated for the render space.
 */
public final class PolyMeshData {

    /**
     * A single polygon vertex in render space.
     *
     * @param position render-space position in blocks (x reflected, model pixels divided by 16)
     * @param u        normalized texture U
     * @param v        normalized texture V
     */
    public record Vertex(Vec3 position, float u, float v) {
    }

    /**
     * A triangle or quad face in render space.
     *
     * @param vertices      the four render vertices (triangles repeat their last vertex)
     * @param normal        the outward unit normal in render space
     * @param vertexCount   the real vertex count (3 or 4)
     * @param modelNormal   the outward unit normal in model space, for validation
     * @param modelVertices the face vertices in model space (pixels), for validation
     */
    public record Face(Vertex[] vertices, Vec3 normal, int vertexCount, Vec3 modelNormal, Vec3[] modelVertices) {
    }

    private PolyMeshData() {
    }

    /**
     * Collects the raw {@code poly_mesh} objects of all bones in a Bedrock geometry file, keyed by bone name.
     */
    public static Map<String, JsonObject> extractPolyMeshes(JsonObject raw) {
        Map<String, JsonObject> meshes = new LinkedHashMap<>();
        JsonArray geometries = raw.getAsJsonArray("minecraft:geometry");
        if (geometries == null || geometries.isEmpty()) {
            return meshes;
        }
        JsonArray bones = geometries.get(0).getAsJsonObject().getAsJsonArray("bones");
        if (bones == null) {
            return meshes;
        }
        for (var entry : bones) {
            if (!entry.isJsonObject()) {
                continue;
            }
            JsonObject bone = entry.getAsJsonObject();
            if (bone.has("poly_mesh") && bone.get("poly_mesh").isJsonObject()) {
                meshes.put(bone.get("name").getAsString(), bone.getAsJsonObject("poly_mesh"));
            }
        }
        return meshes;
    }

    /**
     * Removes the {@code poly_mesh} section from each bone of a geometry JSON copy so GeckoLib's cube parser can read
     * the rest of the file.
     */
    public static void stripPolyMeshes(JsonObject raw) {
        JsonArray geometries = raw.getAsJsonArray("minecraft:geometry");
        if (geometries == null || geometries.isEmpty()) {
            return;
        }
        JsonArray bones = geometries.get(0).getAsJsonObject().getAsJsonArray("bones");
        if (bones == null) {
            return;
        }
        for (var bone : bones) {
            if (bone.isJsonObject()) {
                bone.getAsJsonObject().remove("poly_mesh");
            }
        }
    }

    /**
     * Parses the {@code poly_mesh} object of a bone directly from JSON.
     */
    public static List<Face> fromJson(JsonObject mesh, int textureWidth, int textureHeight, boolean mirror) {
        boolean normalizedUvs = !mesh.has("normalized_uvs") || mesh.get("normalized_uvs").getAsBoolean();
        List<Vec3> positions = readVectors(mesh.getAsJsonArray("positions"));
        List<Vec3> normals = mesh.has("normals") && !mesh.get("normals").isJsonNull()
                ? readVectors(mesh.getAsJsonArray("normals"))
                : List.of();
        List<float[]> uvs = readUvs(mesh.getAsJsonArray("uvs"));
        List<int[][]> polys = readPolys(mesh.getAsJsonArray("polys"));
        return build(positions, normals, uvs, polys, normalizedUvs, textureWidth, textureHeight, mirror);
    }

    private static List<Face> build(List<Vec3> positions, List<Vec3> normals, List<float[]> uvs, List<int[][]> polys,
                                    boolean normalizedUvs, int textureWidth, int textureHeight, boolean mirror) {
        List<Face> faces = new ArrayList<>();
        if (positions.isEmpty()) {
            return faces;
        }
        for (int[][] poly : polys) {
            int count = poly.length;
            if (count < 3) {
                continue;
            }
            int renderCount = Math.min(count, 4);
            Vec3[] modelVertices = new Vec3[count];
            Vertex[] renderVertices = new Vertex[4];
            boolean valid = true;
            for (int i = 0; i < count; i++) {
                int[] corner = poly[i];
                int positionIndex = corner.length > 0 ? corner[0] : -1;
                int uvIndex = corner.length > 2 ? corner[2] : -1;
                if (positionIndex < 0 || positionIndex >= positions.size()) {
                    valid = false;
                    break;
                }
                Vec3 position = positions.get(positionIndex);
                if (mirror) {
                    position = new Vec3(-position.x, position.y, position.z);
                }
                modelVertices[i] = position;
                float u = 0;
                float v = 0;
                if (uvIndex >= 0 && uvIndex < uvs.size()) {
                    float[] uv = uvs.get(uvIndex);
                    u = uv[0];
                    v = uv[1];
                    if (!normalizedUvs) {
                        u /= textureWidth;
                        v /= textureHeight;
                    }
                    if (mirror) {
                        u = 1.0F - u;
                    }
                }
                if (i < renderCount) {
                    renderVertices[i] = toRenderVertex(position, u, v);
                }
            }
            if (!valid) {
                continue;
            }
            // Repeat the last corner for triangles so the face can be emitted as a render quad.
            for (int i = renderCount; i < 4; i++) {
                renderVertices[i] = renderVertices[renderCount - 1];
            }
            Vec3 edgeA = modelVertices[1].subtract(modelVertices[0]);
            Vec3 edgeB = modelVertices[2].subtract(modelVertices[0]);
            Vec3 cross = edgeA.cross(edgeB);
            if (cross.lengthSqr() < 1.0e-12) {
                continue;
            }
            // Bedrock winding is clockwise seen from outside, so the right-hand cross points inwards.
            Vec3 computedModelNormal = cross.normalize().scale(-1.0);
            Vec3 modelNormal = null;
            int normalIndex = poly[0].length > 1 ? poly[0][1] : -1;
            if (normalIndex >= 0 && normalIndex < normals.size()) {
                Vec3 supplied = normals.get(normalIndex);
                if (supplied.lengthSqr() > 1.0e-12) {
                    modelNormal = supplied.normalize();
                }
            }
            if (modelNormal == null) {
                modelNormal = computedModelNormal;
            }
            if (mirror) {
                modelNormal = new Vec3(-modelNormal.x, modelNormal.y, modelNormal.z);
            }
            Vec3 renderNormal = new Vec3(-modelNormal.x, modelNormal.y, modelNormal.z).normalize();
            faces.add(new Face(renderVertices, renderNormal, renderCount, modelNormal, modelVertices));
        }
        return faces;
    }

    private static Vertex toRenderVertex(Vec3 modelPosition, float u, float v) {
        return new Vertex(new Vec3(-modelPosition.x / 16.0, modelPosition.y / 16.0, modelPosition.z / 16.0), u, v);
    }

    private static List<Vec3> readVectors(@Nullable JsonArray array) {
        List<Vec3> result = new ArrayList<>();
        if (array == null) {
            return result;
        }
        for (JsonElement element : array) {
            JsonArray vec = element.getAsJsonArray();
            result.add(new Vec3(vec.get(0).getAsDouble(), vec.get(1).getAsDouble(), vec.get(2).getAsDouble()));
        }
        return result;
    }

    private static List<float[]> readUvs(@Nullable JsonArray array) {
        List<float[]> result = new ArrayList<>();
        if (array == null) {
            return result;
        }
        for (JsonElement element : array) {
            JsonArray uv = element.isJsonArray() ? element.getAsJsonArray() : element.getAsJsonObject().getAsJsonArray("uv");
            result.add(new float[]{uv.get(0).getAsFloat(), uv.get(1).getAsFloat()});
        }
        return result;
    }

    private static List<int[][]> readPolys(@Nullable JsonArray array) {
        List<int[][]> result = new ArrayList<>();
        if (array == null) {
            return result;
        }
        for (JsonElement polyElement : array) {
            JsonArray polyArray = polyElement.getAsJsonArray();
            int[][] poly = new int[polyArray.size()][];
            for (int i = 0; i < polyArray.size(); i++) {
                JsonArray cornerArray = polyArray.get(i).getAsJsonArray();
                poly[i] = new int[cornerArray.size()];
                for (int j = 0; j < cornerArray.size(); j++) {
                    poly[i][j] = Math.round(cornerArray.get(j).getAsFloat());
                }
            }
            result.add(poly);
        }
        return result;
    }
}
