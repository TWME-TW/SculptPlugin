package dev.twme.sculpt.editor.tool;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import dev.twme.sculpt.building.Arc;
import dev.twme.sculpt.editor.VoxelBox;

/**
 * One drawing in progress. {@link #aim} moves the next point to the cursor and
 * {@link #place} fixes it, so what is previewed is exactly what gets built.
 *
 * <p>Points are kept in voxels or world coordinates, independent of the
 * editing resolution, which may change between clicks.</p>
 */
final class DrawStroke {

    /** How close, in cells, an arc must be to a semicircle to become one. */
    private static final double SEMICIRCLE_SNAP = 0.3;

    private final DrawForm form;
    private final boolean adding;
    private final int faceX;
    private final int faceY;
    private final int faceZ;
    private final VoxelBox first;
    private VoxelBox second;
    private Vector3d bulge = new Vector3d();
    private Vector3d normal = new Vector3d();
    private Vector3d extrusion = new Vector3d();
    private int placed = 1;

    /** Start at a cell; the face normal is the direction box depth grows in when adding. */
    DrawStroke(final DrawForm form, final boolean adding, final VoxelBox first,
               final int faceX, final int faceY, final int faceZ) {
        this.form = form;
        this.adding = adding;
        this.first = first;
        this.second = first;
        this.faceX = faceX;
        this.faceY = faceY;
        this.faceZ = faceZ;
    }

    DrawForm form() {
        return form;
    }

    boolean adding() {
        return adding;
    }

    int placed() {
        return placed;
    }

    VoxelBox first() {
        return first;
    }

    VoxelBox second() {
        return second;
    }

    /**
     * Move the point being chosen to the cursor.
     *
     * @param target   the cell under the cursor, or {@code null} in the air
     * @param cellSide voxels per cell at the current resolution
     */
    void aim(final Vector3dc eye, final Vector3dc direction, final VoxelBox target,
             final int cellSide, final double maxDistance) {
        final double cell = cellSide / 16.0;
        switch (placed) {
            case 1 -> second = target != null ? target
                : cellAt(ViewPlane.hit(eye, direction, first.center(), null, maxDistance).point(), cellSide);
            case 2 -> {
                // Always free of the blocks behind: an arc in front of a wall
                // must not jump onto the wall.
                final Vector3d along = new Vector3d(second.center()).sub(first.center()).normalize();
                final ViewPlane.Hit hit = ViewPlane.hit(eye, direction, middle(), along, maxDistance);
                final Vector3d up = new Vector3d(hit.normal()).cross(along).normalize();
                normal = hit.normal();
                bulge = up.mul(snapHeight(hit.point().sub(middle()).dot(up), cell));
            }
            case 3 -> {
                final Vector3d point = target != null ? target.center()
                    : ViewPlane.hit(eye, direction, middle(), normal, maxDistance).point();
                final double length = point.sub(middle()).dot(normal);
                extrusion = new Vector3d(normal).mul(Math.rint(length / cell) * cell);
            }
            default -> { }
        }
    }

    /** Whether the aimed point can be placed; an arc needs two different ends. */
    boolean placeable() {
        return placed != 1 || form == DrawForm.BOX || !second.center().equals(first.center(), 1e-9);
    }

    /** Fix the aimed point; returns whether the drawing is complete. */
    boolean place() {
        placed++;
        return complete();
    }

    boolean complete() {
        return placed >= form.clicks();
    }

    /** Take back the last point; returns whether any point is left. */
    boolean back() {
        placed--;
        return placed > 0;
    }

    /**
     * The box between both corners, {@code depth} cells deep: outwards from
     * the clicked face when adding, into it when carving.
     */
    VoxelBox box(final int depth, final int cellSide) {
        final VoxelBox box = first.union(second);
        final long extra = (long) (depth - 1) * cellSide * (adding ? 1 : -1);
        return box.union(box.offset(faceX * extra, faceY * extra, faceZ * extra));
    }

    Arc arc() {
        return new Arc(first.center(), second.center(), new Vector3d(bulge));
    }

    Vector3d extrusion() {
        return new Vector3d(extrusion);
    }

    private Vector3d middle() {
        return first.center().add(second.center()).mul(0.5);
    }

    /** Snap to half cells, and to the exact semicircle when next to it. */
    private double snapHeight(final double height, final double cell) {
        final double half = first.center().distance(second.center()) / 2.0;
        if (Math.abs(Math.abs(height) - half) <= SEMICIRCLE_SNAP * cell) return Math.copySign(half, height);
        return Math.rint(height / cell * 2.0) * cell / 2.0;
    }

    private static VoxelBox cellAt(final Vector3dc point, final int side) {
        return VoxelBox.of(
            (long) Math.floor(point.x() * 16.0 / side) * side,
            (long) Math.floor(point.y() * 16.0 / side) * side,
            (long) Math.floor(point.z() * 16.0 / side) * side, side);
    }
}
