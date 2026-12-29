// SPDX-FileCopyrightText: 2020 Commoble
// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

//See upstream https://github.com/Commoble/morered/blob/HEAD/src/main/java/commoble/morered/wire_post/SlackInterpolator.java

package com.klikli_dev.theurgy.logistics;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WireSlackHelper {
    public static Vec3[] getInterpolatedDifferences(Vec3 vector) {
        int points = 17; // 16 segments
        Vec3[] list = new Vec3[points];

        double dx = vector.x();
        double dy = vector.y();
        double dz = vector.z();

        double sag = 0.3;

        for (int point = 0; point < points; point++) {
            double startLerp = getFractionalLerp(point, points - 1);
            double startYLerp = getYLerp(startLerp, dy);
//            list[point] = new Vec3(startLerp * dx, startYLerp * dy, startLerp * dz); //Original, this leads to a straight line if start and end are the same height
            double sagFactor = sag * (1 - (4 * Math.pow(startLerp - 0.5, 2)));

            // Subtract the sag factor from the y-coordinate calculation
            double y = dy != 0 ? (startYLerp - sagFactor) * dy : -sagFactor;

            list[point] = new Vec3(startLerp * dx, y, startLerp * dz);

        }

        return list;
    }

    /**
     * The shared wire curve. Endpoints are ordered by height first so the curve (including its sag) is identical
     * regardless of the order the endpoints are passed in.
     */
    public static Vec3[] getInterpolatedPoints(Vec3 a, Vec3 b) {
        if (a.y() > b.y()) {
            Vec3 swap = a;
            a = b;
            b = swap;
        }
        return interpolateCanonical(a, b);
    }

    /**
     * The shared wire curve in the given travel direction, e.g. for pulses travelling from source to destination.
     */
    public static Vec3[] getDirectedInterpolatedPoints(Vec3 from, Vec3 to) {
        boolean reversed = from.y() > to.y();
        Vec3[] points = getInterpolatedPoints(from, to);
        if (!reversed) {
            return points;
        }
        Vec3[] directed = new Vec3[points.length];
        for (int i = 0; i < points.length; i++) {
            directed[i] = points[points.length - 1 - i];
        }
        return directed;
    }

    private static Vec3[] interpolateCanonical(Vec3 a, Vec3 b) {
        Vec3 diff = b.subtract(a);
        Vec3[] diffs = getInterpolatedDifferences(diff);
        Vec3[] points = new Vec3[diffs.length];
        for (int i = 0; i < points.length; i++) {
            points[i] = a.add(diffs[i]);
        }
        return points;
    }

    public static double polylineLength(List<Vec3> points) {
        double length = 0.0;
        for (int i = 0; i + 1 < points.size(); i++) {
            length += points.get(i).distanceTo(points.get(i + 1));
        }
        return length;
    }

    public static Vec3 pointAlong(List<Vec3> points, double totalLength, double distance) {
        double remaining = Mth.clamp((float) distance, 0.0F, (float) totalLength);
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3 a = points.get(i);
            Vec3 b = points.get(i + 1);
            double segment = a.distanceTo(b);
            if (segment <= 1.0e-6) {
                continue;
            }
            if (remaining <= segment || i + 2 == points.size()) {
                return a.lerp(b, Mth.clamp((float) (remaining / segment), 0.0F, 1.0F));
            }
            remaining -= segment;
        }
        return points.getLast();
    }

    public static double getFractionalLerp(int current, int max) {
        return (double) current / (double) max;
    }

    public static double getYLerp(double lerp, double dY) {
        return Math.pow(lerp, Math.log(Math.abs(dY) + 3));
    }
}
