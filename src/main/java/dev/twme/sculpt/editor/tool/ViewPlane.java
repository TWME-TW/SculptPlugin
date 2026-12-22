package dev.twme.sculpt.editor.tool;

import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Turns the view ray into a point in empty space by meeting it with a plane
 * through something already drawn. Of the possible planes, the one the player
 * faces most squarely is used, so a small mouse movement stays a small movement.
 */
final class ViewPlane {

    private static final double EPSILON = 1e-6;
    private static final Vector3dc X = new Vector3d(1, 0, 0);
    private static final Vector3dc Y = new Vector3d(0, 1, 0);
    private static final Vector3dc Z = new Vector3d(0, 0, 1);

    /** The point on the plane, and the plane's unit normal. */
    record Hit(Vector3d point, Vector3d normal) {}

    private ViewPlane() {
    }

    /**
     * @param axis        a unit direction the plane must contain, or
     *                    {@code null} for any of the three world planes
     * @param maxDistance how far along the ray the point may lie
     */
    static Hit hit(
            final Vector3dc eye,
            final Vector3dc direction,
            final Vector3dc origin,
            final Vector3dc axis,
            final double maxDistance) {
        Vector3dc normal = null;
        double facing = -1.0;
        for (final Vector3dc candidate : normals(axis)) {
            final double dot = Math.abs(candidate.dot(direction));
            if (dot > facing + EPSILON) {
                facing = dot;
                normal = candidate;
            }
        }
        final Vector3d toPlane = new Vector3d(origin).sub(eye);
        double distance = facing < EPSILON ? maxDistance
            : toPlane.dot(normal) / direction.dot(normal);
        if (distance <= 0.0 || distance > maxDistance) distance = maxDistance;
        final Vector3d point = new Vector3d(direction).mul(distance).add(eye);
        // A clamped ray ends off the plane; drop it back on.
        final double off = new Vector3d(point).sub(origin).dot(normal);
        point.sub(new Vector3d(normal).mul(off));
        return new Hit(point, new Vector3d(normal));
    }

    private static List<Vector3dc> normals(final Vector3dc axis) {
        if (axis == null) return List.of(X, Y, Z);
        if (Math.abs(axis.y()) > 1.0 - EPSILON) return List.of(X, Z);
        final Vector3d side = new Vector3d(axis).cross(Y).normalize();
        return List.of(side, new Vector3d(side).cross(axis).normalize());
    }
}
