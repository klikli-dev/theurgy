// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine;

import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * Moving parts of the steam engine: the flywheel (iron rim and shaft, brass spokes and hub) and the piston.
 * <p>
 * Coordinates are in pixels of the north-facing block model, like the block model JSON they were ported from. The
 * renderer rotates the flywheel around {@link #FLYWHEEL_PIVOT} and slides the piston along +X by
 * {@link #STROKE} {@code * (1 - cos(angle))}.
 */
public final class SteamEngineModel {

    public static final String FLYWHEEL_IRON = "flywheel_iron";
    public static final String FLYWHEEL_BRASS = "flywheel_brass";
    public static final String PISTON = "piston";

    /**
     * Pivot of the flywheel in pixels.
     */
    public static final float PIVOT_X = 11;
    public static final float PIVOT_Y = 9;
    public static final float PIVOT_Z = 2;

    /**
     * The piston moves {@code STROKE * (1 - cos(flywheel angle))} pixels along +X.
     */
    public static final float STROKE = 1.25F;

    private SteamEngineModel() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition iron = root.addOrReplaceChild(FLYWHEEL_IRON, CubeListBuilder.create(), PartPose.ZERO);
        box(iron, "rim_a", 9.0325F, 12.5F, 1, 12.9675F, 13.75F, 3);
        box(iron, "rim_b", 9.0325F, 4.25F, 1, 12.9675F, 5.5F, 3);
        box(iron, "rim_c", 6.25F, 7.0325F, 1, 7.5F, 10.9675F, 3);
        box(iron, "rim_d", 14.5F, 7.0325F, 1, 15.75F, 10.9675F, 3);
        box(iron, "shaft", 10.25F, 8.25F, 3.5F, 11.75F, 9.75F, 6);
        rotatedBox(iron, "rim_ap", 9.0325F, 12.5F, 1, 12.9675F, 13.75F, 3, 45);
        rotatedBox(iron, "rim_an", 9.0325F, 12.5F, 1, 12.9675F, 13.75F, 3, -45);
        rotatedBox(iron, "rim_bp", 9.0325F, 4.25F, 1, 12.9675F, 5.5F, 3, 45);
        rotatedBox(iron, "rim_bn", 9.0325F, 4.25F, 1, 12.9675F, 5.5F, 3, -45);

        PartDefinition brass = root.addOrReplaceChild(FLYWHEEL_BRASS, CubeListBuilder.create(), PartPose.ZERO);
        box(brass, "spoke_h", 7.5F, 8.5F, 1.5F, 14.5F, 9.5F, 2.5F);
        box(brass, "spoke_v", 10.5F, 5.5F, 1.5F, 11.5F, 12.5F, 2.5F);
        box(brass, "hub", 10, 8, 0.5F, 12, 10, 3.5F);
        rotatedBox(brass, "spoke_d1", 7.5F, 8.5F, 1.5F, 14.5F, 9.5F, 2.5F, 45);
        rotatedBox(brass, "spoke_d2", 7.5F, 8.5F, 1.5F, 14.5F, 9.5F, 2.5F, -45);

        PartDefinition piston = root.addOrReplaceChild(PISTON, CubeListBuilder.create(), PartPose.ZERO);
        box(piston, "rod", 6, 6, 7, 12.5F, 8, 9);
        box(piston, "crosshead", 12.5F, 5, 6.5F, 13.5F, 9, 9.5F);
        box(piston, "crosshead_pin", 12.5F, 6.5F, 6, 13.5F, 7.5F, 10);

        return LayerDefinition.create(mesh, 16, 16);
    }

    /**
     * Adds a box given by its absolute pixel bounds to the parent part.
     */
    private static void box(PartDefinition parent, String name, float x0, float y0, float z0, float x1, float y1, float z1) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 0).addBox(x0, y0, z0, x1 - x0, y1 - y0, z1 - z0),
                PartPose.ZERO);
    }

    /**
     * Adds a box given by absolute pixel bounds, rotated by the given angle around the flywheel pivot (Z axis).
     */
    private static void rotatedBox(PartDefinition parent, String name, float x0, float y0, float z0, float x1, float y1, float z1, float degrees) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 0).addBox(x0 - PIVOT_X, y0 - PIVOT_Y, z0 - PIVOT_Z, x1 - x0, y1 - y0, z1 - z0),
                PartPose.offsetAndRotation(PIVOT_X, PIVOT_Y, PIVOT_Z, 0, 0, (float) Math.toRadians(degrees)));
    }
}
