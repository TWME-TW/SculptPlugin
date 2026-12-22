package dev.twme.sculpt.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class ArcTest {

    private static Arc arc(final double height) {
        return new Arc(new Vector3d(0.5, 0.5, 0.5), new Vector3d(8.5, 0.5, 0.5), new Vector3d(0, height, 0));
    }

    @Test
    void passesThroughBothEndsAndTheTop() {
        for (final double height : new double[]{1, 4, 6}) {
            final Arc arc = arc(height);
            final List<Vector3d> points = arc.points(32);
            assertTrue(points.getFirst().equals(arc.start(), 1e-9), "start at height " + height);
            assertTrue(points.getLast().equals(arc.end(), 1e-9), "end at height " + height);
            assertTrue(points.get(16).equals(new Vector3d(4.5, 0.5 + height, 0.5), 1e-9), "top at " + height);
            final Vector3d center = new Vector3d(4.5, 0.5 + height - arc.radius(), 0.5);
            for (final Vector3d point : points) assertEquals(arc.radius(), point.distance(center), 1e-9);
        }
    }

    @Test
    void halfTheChordIsASemicircle() {
        assertEquals(4.0, arc(4).radius(), 1e-9);
        assertEquals(Math.PI * 4, arc(4).length(), 1e-9);
    }

    @Test
    void noBulgeIsAStraightLine() {
        assertTrue(arc(0).straight());
        assertEquals(8.0, arc(0).length(), 1e-9);
        final CellVolume cells = volume();
        ShapeRasterizer.arc(arc(0), 1, cells);
        assertEquals(9, cells.cellCount());
    }

    @Test
    void endsMustDiffer() {
        assertThrows(IllegalArgumentException.class,
            () -> new Arc(new Vector3d(), new Vector3d(), new Vector3d(0, 1, 0)));
    }

    @Test
    void theSurfaceRepeatsTheArcAlongItsLength() {
        final CellVolume line = volume();
        ShapeRasterizer.arc(arc(4), 1, line);
        final CellVolume sheet = volume();
        ShapeRasterizer.arcSurface(arc(4), new Vector3d(0, 0, -3), 1, sheet);
        for (long x = 0; x <= 8; x++) {
            for (long y = 0; y <= 4; y++) {
                if (!line.contains(x, y, 0)) continue;
                for (long z = -3; z <= 0; z++) assertTrue(sheet.contains(x, y, z), x + "," + y + "," + z);
            }
        }
        assertFalse(sheet.contains(4, 1, -1), "the space under the vault stays empty");
        assertFalse(sheet.contains(4, 4, 2), "the surface ends at its length");
    }

    private static CellVolume volume() {
        return new CellVolume(1, 4096, 262_144);
    }
}
