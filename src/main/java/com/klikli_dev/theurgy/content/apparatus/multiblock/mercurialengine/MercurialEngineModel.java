// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * Moving parts of the mercurial engine: the outer ring (turns around Y) and the inner ring (turns around X).
 * <p>
 * Coordinates are in pixels of the north-facing block model, like the block model JSON they were ported from. Both rings
 * rotate around {@link #PIVOT_X} / {@link #PIVOT_Y} / {@link #PIVOT_Z}; the renderer applies the rotations.
 */
public final class MercurialEngineModel {

    public static final String OUTER_RING = "outer_ring";
    public static final String INNER_RING = "inner_ring";

    public static final float PIVOT_X = 8;
    public static final float PIVOT_Y = 9;
    public static final float PIVOT_Z = 8;

    private MercurialEngineModel() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition outer = root.addOrReplaceChild(OUTER_RING, CubeListBuilder.create(), PartPose.ZERO);
        box(outer, "ring_outer_a", 5.1419F, 15, 7.5F, 10.8581F, 15.9F, 8.5F);
        box(outer, "ring_outer_b", 5.1419F, 2.1F, 7.5F, 10.8581F, 3, 8.5F);
        box(outer, "ring_outer_c", 1.1F, 6.1419F, 7.5F, 2, 11.8581F, 8.5F);
        box(outer, "ring_outer_d", 14, 6.1419F, 7.5F, 14.9F, 11.8581F, 8.5F);
        box(outer, "pole_top", 7.5F, 15.4F, 7.5F, 8.5F, 16, 8.5F);
        box(outer, "pole_bottom", 7.5F, 2, 7.5F, 8.5F, 2.6F, 8.5F);
        rotatedAroundZ(outer, "ring_outer_ap", 5.1419F, 15, 7.5F, 10.8581F, 15.9F, 8.5F, 45);
        rotatedAroundZ(outer, "ring_outer_an", 5.1419F, 15, 7.5F, 10.8581F, 15.9F, 8.5F, -45);
        rotatedAroundZ(outer, "ring_outer_bp", 5.1419F, 2.1F, 7.5F, 10.8581F, 3, 8.5F, 45);
        rotatedAroundZ(outer, "ring_outer_bn", 5.1419F, 2.1F, 7.5F, 10.8581F, 3, 8.5F, -45);

        PartDefinition inner = root.addOrReplaceChild(INNER_RING, CubeListBuilder.create(), PartPose.ZERO);
        box(inner, "ring_inner_a", 5.7218F, 8.5F, 2.5F, 10.2782F, 9.5F, 3.4F);
        box(inner, "ring_inner_b", 5.7218F, 8.5F, 12.6F, 10.2782F, 9.5F, 13.5F);
        box(inner, "ring_inner_c", 2.5F, 8.5F, 5.7218F, 3.4F, 9.5F, 10.2782F);
        box(inner, "ring_inner_d", 12.6F, 8.5F, 5.7218F, 13.5F, 9.5F, 10.2782F);
        rotatedAroundY(inner, "ring_inner_ap", 5.7218F, 8.5F, 2.5F, 10.2782F, 9.5F, 3.4F, 45);
        rotatedAroundY(inner, "ring_inner_an", 5.7218F, 8.5F, 2.5F, 10.2782F, 9.5F, 3.4F, -45);
        rotatedAroundY(inner, "ring_inner_bp", 5.7218F, 8.5F, 12.6F, 10.2782F, 9.5F, 13.5F, 45);
        rotatedAroundY(inner, "ring_inner_bn", 5.7218F, 8.5F, 12.6F, 10.2782F, 9.5F, 13.5F, -45);

        return LayerDefinition.create(mesh, 16, 16);
    }

    private static void box(PartDefinition parent, String name, float x0, float y0, float z0, float x1, float y1, float z1) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 0).addBox(x0, y0, z0, x1 - x0, y1 - y0, z1 - z0),
                PartPose.ZERO);
    }

    private static void rotatedAroundZ(PartDefinition parent, String name, float x0, float y0, float z0, float x1, float y1, float z1, float degrees) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 0).addBox(x0 - PIVOT_X, y0 - PIVOT_Y, z0 - PIVOT_Z, x1 - x0, y1 - y0, z1 - z0),
                PartPose.offsetAndRotation(PIVOT_X, PIVOT_Y, PIVOT_Z, 0, 0, (float) Math.toRadians(degrees)));
    }

    private static void rotatedAroundY(PartDefinition parent, String name, float x0, float y0, float z0, float x1, float y1, float z1, float degrees) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 0).addBox(x0 - PIVOT_X, y0 - PIVOT_Y, z0 - PIVOT_Z, x1 - x0, y1 - y0, z1 - z0),
                PartPose.offsetAndRotation(PIVOT_X, PIVOT_Y, PIVOT_Z, 0, (float) Math.toRadians(degrees), 0));
    }
}
