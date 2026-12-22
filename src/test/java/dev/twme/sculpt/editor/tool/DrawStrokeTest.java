package dev.twme.sculpt.editor.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import dev.twme.sculpt.editor.VoxelBox;

/** Resolution 1, so one cell is one block and coordinates read directly. */
class DrawStrokeTest {

    private static final double REACH = 12;
    private static final Vector3d EYE = new Vector3d(4.5, 1.5, 6.5);

    private static VoxelBox cell(final long x, final long y, final long z) {
        return VoxelBox.of(x * 16, y * 16, z * 16, 16);
    }

    private static Vector3d towards(final double x, final double y, final double z) {
        return new Vector3d(x, y, z).sub(EYE).normalize();
    }

    private static DrawStroke stroke(final DrawForm form, final boolean adding) {
        return new DrawStroke(form, adding, cell(0, 0, 0), 0, 1, 0);
    }

    private static DrawStroke withEnds(final DrawForm form) {
        final DrawStroke stroke = stroke(form, true);
        stroke.aim(EYE, towards(8.5, 0.5, 0.5), cell(8, 0, 0), 16, REACH);
        assertFalse(stroke.place());
        return stroke;
    }

    @Test
    void aBoxIsDoneAfterTwoClicks() {
        final DrawStroke stroke = stroke(DrawForm.BOX, true);
        stroke.aim(EYE, towards(3, 0, 2), cell(3, 0, 2), 16, REACH);
        assertTrue(stroke.place());
        assertEquals(new VoxelBox(0, 0, 0, 64, 16, 48), stroke.box(1, 16));
    }

    @Test
    void depthGrowsOutwardsWhenAddingAndInwardsWhenCarving() {
        assertEquals(new VoxelBox(0, 0, 0, 16, 48, 16), stroke(DrawForm.BOX, true).box(3, 16));
        assertEquals(new VoxelBox(0, -32, 0, 16, 16, 16), stroke(DrawForm.BOX, false).box(3, 16));
    }

    @Test
    void aCornerCanBeSetInTheAir() {
        final DrawStroke stroke = stroke(DrawForm.BOX, true);
        stroke.aim(EYE, towards(5.5, 4.5, 0.5), null, 16, REACH);
        assertEquals(cell(5, 4, 0), stroke.second());
    }

    @Test
    void anArcNeedsTwoDifferentEnds() {
        final DrawStroke stroke = stroke(DrawForm.ARC, true);
        stroke.aim(EYE, towards(0.5, 0.5, 0.5), cell(0, 0, 0), 16, REACH);
        assertFalse(stroke.placeable());
    }

    @Test
    void lookingAheadBendsTheArcUpright() {
        final DrawStroke stroke = withEnds(DrawForm.ARC);
        // The block behind the arc must not attract it.
        stroke.aim(EYE, towards(4.5, 2.5, 0.5), cell(4, 3, -4), 16, REACH);
        assertTrue(stroke.arc().bulge().equals(new Vector3d(0, 2, 0), 1e-6), stroke.arc().toString());
        assertTrue(stroke.place());
    }

    @Test
    void lookingDownBendsTheArcFlat() {
        final DrawStroke stroke = withEnds(DrawForm.ARC);
        final Vector3d above = new Vector3d(4.5, 8.5, 2.5);
        stroke.aim(above, new Vector3d(4.5, 0.5, 3.5).sub(above).normalize(), null, 16, REACH);
        assertTrue(stroke.arc().bulge().equals(new Vector3d(0, 0, 3), 1e-6), stroke.arc().toString());
    }

    @Test
    void theArcSnapsToASemicircle() {
        final DrawStroke stroke = withEnds(DrawForm.ARC);
        stroke.aim(EYE, towards(4.5, 4.25, 0.5), null, 16, REACH);
        assertEquals(4.0, stroke.arc().radius(), 1e-9);
    }

    @Test
    void theFourthClickSetsTheLengthOfTheSurface() {
        final DrawStroke stroke = withEnds(DrawForm.ARC_SURFACE);
        stroke.aim(EYE, towards(4.5, 2.5, 0.5), null, 16, REACH);
        assertFalse(stroke.place());
        stroke.aim(EYE, towards(4.5, 0.5, -2.5), cell(4, 0, -3), 16, REACH);
        assertTrue(stroke.extrusion().equals(new Vector3d(0, 0, -3), 1e-6), stroke.extrusion().toString());
        stroke.aim(EYE, towards(4.5, 0.5, 3.5), null, 16, REACH);
        assertTrue(stroke.extrusion().equals(new Vector3d(0, 0, 3), 1e-6), stroke.extrusion().toString());
        assertTrue(stroke.place());
    }

    @Test
    void pointsCanBeTakenBack() {
        final DrawStroke stroke = withEnds(DrawForm.ARC);
        assertTrue(stroke.back());
        assertEquals(1, stroke.placed());
        assertFalse(stroke.back());
    }
}
