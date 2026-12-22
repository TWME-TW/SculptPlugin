package dev.twme.sculpt.building;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * A circular arc from {@code start} to {@code end}. {@code bulge} reaches from
 * the middle of the chord to the top of the arc and is perpendicular to the
 * chord. Half the chord length gives a semicircle, more gives a horseshoe, and
 * a zero bulge is the straight line.
 */
public record Arc(Vector3dc start, Vector3dc end, Vector3dc bulge) {

    private static final double EPSILON = 1e-9;

    public Arc {
        if (start.distanceSquared(end) < EPSILON) {
            throw new IllegalArgumentException("arc ends must differ");
        }
    }

    public boolean straight() {
        return bulge.lengthSquared() < EPSILON;
    }

    /** Radius of the circle the arc lies on; infinite for a straight line. */
    public double radius() {
        if (straight()) return Double.POSITIVE_INFINITY;
        final double height = bulge.length();
        final double half = start.distance(end) / 2.0;
        return (height * height + half * half) / (2.0 * height);
    }

    public double length() {
        return straight() ? start.distance(end) : 2.0 * radius() * halfAngle();
    }

    /** {@code segments + 1} evenly spaced points; a straight line is just its two ends. */
    public List<Vector3d> points(final int segments) {
        if (straight()) return List.of(new Vector3d(start), new Vector3d(end));
        final double radius = radius();
        final double half = halfAngle();
        final Vector3d up = new Vector3d(bulge).normalize();
        final Vector3d along = new Vector3d(end).sub(start).normalize();
        final Vector3d center = new Vector3d(start).add(end).mul(0.5)
            .add(bulge).sub(new Vector3d(up).mul(radius));
        final int count = Math.max(2, segments);
        final List<Vector3d> points = new ArrayList<>(count + 1);
        for (int index = 0; index <= count; index++) {
            final double angle = half * (2.0 * index / count - 1.0);
            points.add(new Vector3d(center)
                .add(new Vector3d(up).mul(radius * Math.cos(angle)))
                .add(new Vector3d(along).mul(radius * Math.sin(angle))));
        }
        return points;
    }

    private double halfAngle() {
        return 2.0 * Math.atan2(bulge.length(), start.distance(end) / 2.0);
    }
}
