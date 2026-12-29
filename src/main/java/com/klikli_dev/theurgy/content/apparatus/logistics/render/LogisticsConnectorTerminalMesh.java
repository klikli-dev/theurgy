// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the shared floating terminal block model once and converts its elements into ready-to-draw vertex arrays,
 * grouped per texture. Coordinates are block-local (model pixels / 16) with the terminal centred on the block centre
 * (0.5, 0.5, 0.5), so the renderer can rotate it around the facing axis and translate it to its anchor.
 */
public final class LogisticsConnectorTerminalMesh {

    private static final String MODEL_PATH = "/assets/theurgy/models/block/logistics_connector_terminal.json";

    private static volatile LogisticsConnectorTerminalMesh instance;

    private final List<Part> parts;

    private LogisticsConnectorTerminalMesh(List<Part> parts) {
        this.parts = parts;
    }

    public static LogisticsConnectorTerminalMesh get() {
        LogisticsConnectorTerminalMesh mesh = instance;
        if (mesh == null) {
            synchronized (LogisticsConnectorTerminalMesh.class) {
                mesh = instance;
                if (mesh == null) {
                    mesh = load();
                    instance = mesh;
                }
            }
        }
        return mesh;
    }

    private static LogisticsConnectorTerminalMesh load() {
        try (InputStream stream = LogisticsConnectorTerminalMesh.class.getResourceAsStream(MODEL_PATH)) {
            if (stream == null) {
                Theurgy.LOGGER.warn("Missing terminal model resource {}", MODEL_PATH);
                return new LogisticsConnectorTerminalMesh(List.of());
            }
            JsonObject model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, String> textures = new LinkedHashMap<>();
            if (model.has("textures")) {
                JsonObject textureObject = model.getAsJsonObject("textures");
                for (String key : textureObject.keySet()) {
                    textures.put(key, textureObject.get(key).getAsString());
                }
            }
            Map<Identifier, List<Float>> grouped = new LinkedHashMap<>();
            if (model.has("elements")) {
                for (var element : model.getAsJsonArray("elements")) {
                    parseElement(element.getAsJsonObject(), textures, grouped);
                }
            }
            List<Part> parts = new ArrayList<>(grouped.size());
            for (var entry : grouped.entrySet()) {
                List<Float> list = entry.getValue();
                float[] vertices = new float[list.size()];
                for (int i = 0; i < vertices.length; i++) {
                    vertices[i] = list.get(i);
                }
                parts.add(new Part(entry.getKey(), vertices));
            }
            return new LogisticsConnectorTerminalMesh(List.copyOf(parts));
        } catch (Exception exception) {
            Theurgy.LOGGER.error("Failed to load terminal model {}", MODEL_PATH, exception);
            return new LogisticsConnectorTerminalMesh(List.of());
        }
    }

    private static void parseElement(JsonObject element, Map<String, String> textures, Map<Identifier, List<Float>> grouped) {
        JsonArray from = element.getAsJsonArray("from");
        JsonArray to = element.getAsJsonArray("to");
        double[] lo = {from.get(0).getAsDouble(), from.get(1).getAsDouble(), from.get(2).getAsDouble()};
        double[] hi = {to.get(0).getAsDouble(), to.get(1).getAsDouble(), to.get(2).getAsDouble()};
        double[][] rotation = null;
        double[] origin = null;
        if (element.has("rotation")) {
            JsonObject rot = element.getAsJsonObject("rotation");
            double rx = rot.has("x") ? rot.get("x").getAsDouble() : 0;
            double ry = rot.has("y") ? rot.get("y").getAsDouble() : 0;
            double rz = rot.has("z") ? rot.get("z").getAsDouble() : 0;
            rotation = rotationMatrix(rx, ry, rz);
            JsonArray originArray = rot.getAsJsonArray("origin");
            origin = new double[]{originArray.get(0).getAsDouble(), originArray.get(1).getAsDouble(), originArray.get(2).getAsDouble()};
        }
        if (!element.has("faces")) {
            return;
        }
        JsonObject faces = element.getAsJsonObject("faces");
        for (String faceName : faces.keySet()) {
            JsonObject face = faces.getAsJsonObject(faceName);
            String textureRef = face.get("texture").getAsString();
            String textureKey = textureRef.startsWith("#") ? textureRef.substring(1) : textureRef;
            String textureId = textures.getOrDefault(textureKey, textureRef);
            Identifier textureLocation = toTextureLocation(textureId);
            JsonArray uvArray = face.getAsJsonArray("uv");
            float u0 = uvArray.get(0).getAsFloat() / 16.0F;
            float v0 = uvArray.get(1).getAsFloat() / 16.0F;
            float u1 = uvArray.get(2).getAsFloat() / 16.0F;
            float v1 = uvArray.get(3).getAsFloat() / 16.0F;
            double[][] corners = faceCorners(faceName, lo, hi);
            if (rotation != null) {
                for (double[] corner : corners) {
                    double x = corner[0] - origin[0];
                    double y = corner[1] - origin[1];
                    double z = corner[2] - origin[2];
                    corner[0] = rotation[0][0] * x + rotation[0][1] * y + rotation[0][2] * z + origin[0];
                    corner[1] = rotation[1][0] * x + rotation[1][1] * y + rotation[1][2] * z + origin[1];
                    corner[2] = rotation[2][0] * x + rotation[2][1] * y + rotation[2][2] * z + origin[2];
                }
            }
            double ax = corners[1][0] - corners[0][0];
            double ay = corners[1][1] - corners[0][1];
            double az = corners[1][2] - corners[0][2];
            double bx = corners[2][0] - corners[0][0];
            double by = corners[2][1] - corners[0][1];
            double bz = corners[2][2] - corners[0][2];
            double nx = ay * bz - az * by;
            double ny = az * bx - ax * bz;
            double nz = ax * by - ay * bx;
            double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (nl < 1.0e-9) {
                continue;
            }
            nx /= nl;
            ny /= nl;
            nz /= nl;
            List<Float> target = grouped.computeIfAbsent(textureLocation, ignored -> new ArrayList<>());
            float[] us = {u0, u0, u1, u1};
            float[] vs = {v0, v1, v1, v0};
            for (int i = 0; i < 4; i++) {
                target.add((float) (corners[i][0] / 16.0));
                target.add((float) (corners[i][1] / 16.0));
                target.add((float) (corners[i][2] / 16.0));
                target.add(us[i]);
                target.add(vs[i]);
                target.add((float) nx);
                target.add((float) ny);
                target.add((float) nz);
            }
        }
    }

    private static Identifier toTextureLocation(String textureId) {
        Identifier id = Identifier.parse(textureId);
        return Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/" + id.getPath() + ".png");
    }

    private static double[][] faceCorners(String face, double[] a, double[] b) {
        double x0 = a[0], y0 = a[1], z0 = a[2];
        double x1 = b[0], y1 = b[1], z1 = b[2];
        return switch (face) {
            case "north" -> new double[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case "south" -> new double[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case "east" -> new double[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
            case "west" -> new double[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case "up" -> new double[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case "down" -> new double[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            default -> throw new IllegalArgumentException("Unknown face " + face);
        };
    }

    private static double[][] rotationMatrix(double rotX, double rotY, double rotZ) {
        double x = Math.toRadians(rotX);
        double y = Math.toRadians(rotY);
        double z = Math.toRadians(rotZ);
        double[][] mx = {{1, 0, 0}, {0, Math.cos(x), -Math.sin(x)}, {0, Math.sin(x), Math.cos(x)}};
        double[][] my = {{Math.cos(y), 0, Math.sin(y)}, {0, 1, 0}, {-Math.sin(y), 0, Math.cos(y)}};
        double[][] mz = {{Math.cos(z), -Math.sin(z), 0}, {Math.sin(z), Math.cos(z), 0}, {0, 0, 1}};
        return multiply(mz, multiply(my, mx));
    }

    private static double[][] multiply(double[][] a, double[][] b) {
        double[][] result = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                result[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j];
            }
        }
        return result;
    }

    public List<Part> parts() {
        return this.parts;
    }

    /**
     * Vertex layout: x, y, z, u, v, nx, ny, nz.
     */
    public record Part(Identifier texture, float[] vertices) {
    }
}
