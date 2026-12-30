// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.GeckoLibConstants;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.loading.definition.geometry.GeometryBone;
import com.geckolib.loading.definition.geometry.GeometryDefinition;
import com.geckolib.loading.definition.geometry.GeometryDescription;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.loader.GeckoLibLoader;
import com.geckolib.loading.math.MathParser;
import com.geckolib.util.GeckoLibUtil;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GeckoLib resource loader that adds rendering support for the {@code poly_mesh} section of Bedrock geometry files.
 * <p>
 * Registered through {@link GeckoLibUtil#addResourceLoader}. Models without a {@code poly_mesh} are baked through the
 * regular GeckoLib Gson loader unchanged; models with one are baked with {@link PolyMeshGeoBone}s, which render cubes
 * and polygons through the same bone animation, snapshot and layering pipeline.
 */
public final class PolyMeshGeoLoader implements GeckoLibLoader<JsonObject> {

    private static final PolyMeshGeoLoader INSTANCE = new PolyMeshGeoLoader();
    private static final GeckoLibGsonLoader DEFAULT_LOADER = new GeckoLibGsonLoader();

    private PolyMeshGeoLoader() {
    }

    public static void register() {
        GeckoLibUtil.addResourceLoader(
                (id, resource) -> id.getNamespace().equals(Theurgy.MODID) && id.getPath().startsWith("geckolib/models/"),
                INSTANCE
        );
    }

    @Override
    public String[] supportedExtensions() {
        return new String[]{"json"};
    }

    @Override
    public JsonObject deserializeGeckoLibModelFile(Identifier id, Resource resource) throws RuntimeException {
        return readJson(id, resource);
    }

    @Override
    public JsonObject deserializeGeckoLibAnimationFile(Identifier id, Resource resource) throws RuntimeException {
        return readJson(id, resource);
    }

    @Override
    public BakedGeoModel bakeGeckoLibModelFile(Identifier id, JsonObject raw) throws RuntimeException {
        Map<String, JsonObject> meshes = PolyMeshData.extractPolyMeshes(raw);
        if (meshes.isEmpty()) {
            return DEFAULT_LOADER.bakeGeckoLibModelFile(id, raw);
        }
        // GeckoLib's poly_mesh parsing is not used by its baker; strip the section so the regular bone/cube parser
        // can read the rest of the file, and bake the meshes ourselves.
        JsonObject withoutMeshes = raw.deepCopy();
        PolyMeshData.stripPolyMeshes(withoutMeshes);
        Geometry geometry = Geometry.GSON.fromJson(withoutMeshes, Geometry.class);
        return bakeWithPolyMeshes(id, geometry, meshes);
    }

    @Override
    public BakedAnimations bakeGeckoLibAnimationsFile(Identifier id, JsonObject raw, MathParser mathParser) throws RuntimeException {
        return DEFAULT_LOADER.bakeGeckoLibAnimationsFile(id, raw, mathParser);
    }

    private static JsonObject readJson(Identifier id, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return GsonHelper.parse(reader);
        } catch (IOException ex) {
            throw new RuntimeException("Error reading GeckoLib resource " + id, ex);
        }
    }

    private static BakedGeoModel bakeWithPolyMeshes(Identifier id, Geometry geometry, Map<String, JsonObject> meshes) {
        GeometryDefinition definition = geometry.definitions()[0];
        GeometryDescription description = definition.description() == null ? GeometryDescription.EMPTY : definition.description();
        Map<String, List<GeometryBone>> children = new LinkedHashMap<>();
        List<GeometryBone> topLevel = new ArrayList<>();
        GeometryBone[] bones = definition.bones() == null ? new GeometryBone[0] : definition.bones();
        for (GeometryBone bone : bones) {
            if (bone.parent() == null) {
                topLevel.add(bone);
            } else {
                children.computeIfAbsent(bone.parent(), key -> new ArrayList<>()).add(bone);
            }
        }
        Map<String, GeoLocator> locators = new LinkedHashMap<>();
        GeoBone[] topLevelBones = new GeoBone[topLevel.size()];
        for (int i = 0; i < topLevelBones.length; i++) {
            topLevelBones[i] = bakeBone(topLevel.get(i), null, description, children, locators, meshes);
        }
        return new BakedGeoModel(topLevelBones, locators, description.bake(id));
    }

    private static GeoBone bakeBone(GeometryBone boneDefinition, GeoBone parent, GeometryDescription description,
                                    Map<String, List<GeometryBone>> children, Map<String, GeoLocator> locators,
                                    Map<String, JsonObject> meshes) {
        Vec3 pivot = boneDefinition.pivot() == null ? Vec3.ZERO : boneDefinition.pivot();
        Vec3 rotation = boneDefinition.rotation() == null ? Vec3.ZERO : boneDefinition.rotation();
        GeoCube[] cubes = new GeoCube[boneDefinition.cubes() == null ? 0 : boneDefinition.cubes().length];
        if (boneDefinition.cubes() != null) {
            for (int i = 0; i < cubes.length; i++) {
                cubes[i] = boneDefinition.cubes()[i].bake(boneDefinition, description);
            }
        }
        List<GeometryBone> childDefinitions = children.getOrDefault(boneDefinition.name(), List.of());
        GeoBone[] childBones = new GeoBone[childDefinitions.size()];
        GeoLocator[] locatorArray = new GeoLocator[boneDefinition.locators() == null ? 0 : boneDefinition.locators().size()];
        float pivotX = (float) -pivot.x;
        float pivotY = (float) pivot.y;
        float pivotZ = (float) pivot.z;
        float rotX = (float) Math.toRadians(-rotation.x);
        float rotY = (float) Math.toRadians(-rotation.y);
        float rotZ = (float) Math.toRadians(rotation.z);
        GeoBone bone;
        JsonObject mesh = meshes.get(boneDefinition.name());
        if (mesh != null) {
            List<PolyMeshData.Face> faces = PolyMeshData.fromJson(mesh, description.textureWidth(),
                    description.textureHeight(), boneDefinition.mirror() == Boolean.TRUE);
            GeoQuad[] quads = toQuads(faces);
            bone = new PolyMeshGeoBone(parent, boneDefinition.name(), childBones, locatorArray,
                    pivotX, pivotY, pivotZ, rotX, rotY, rotZ, cubes, quads);
        } else {
            bone = new CuboidGeoBone(parent, boneDefinition.name(), childBones, cubes, locatorArray,
                    pivotX, pivotY, pivotZ, rotX, rotY, rotZ);
        }
        if (boneDefinition.locators() != null) {
            int index = 0;
            for (var entry : boneDefinition.locators().entrySet()) {
                GeoLocator locator = entry.getValue().bake(entry.getKey(), bone);
                locatorArray[index++] = locator;
                if (locators.put(locator.name(), locator) != null) {
                    GeckoLibConstants.LOGGER.error("Duplicate locator name found in bone '{}': '{}'", bone.name(), locator.name());
                }
            }
        }
        for (int i = 0; i < childDefinitions.size(); i++) {
            childBones[i] = bakeBone(childDefinitions.get(i), bone, description, children, locators, meshes);
        }
        return bone;
    }

    private static GeoQuad[] toQuads(List<PolyMeshData.Face> faces) {
        GeoQuad[] quads = new GeoQuad[faces.size()];
        for (int i = 0; i < faces.size(); i++) {
            PolyMeshData.Face face = faces.get(i);
            GeoVertex[] vertices = new GeoVertex[4];
            PolyMeshData.Vertex[] faceVertices = face.vertices();
            for (int v = 0; v < 4; v++) {
                PolyMeshData.Vertex vertex = faceVertices[v];
                vertices[v] = new GeoVertex((float) vertex.position().x, (float) vertex.position().y,
                        (float) vertex.position().z, vertex.u(), vertex.v());
            }
            Vec3 normal = face.normal();
            quads[i] = new GeoQuad(vertices, (float) normal.x, (float) normal.y, (float) normal.z,
                    Direction.getApproximateNearest(normal.x, normal.y, normal.z));
        }
        return quads;
    }
}
