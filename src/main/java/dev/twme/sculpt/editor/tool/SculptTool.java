package dev.twme.sculpt.editor.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.joml.Vector3d;
import org.joml.Vector3f;

import dev.twme.sculpt.building.Arc;
import dev.twme.sculpt.building.BlockCellEdit;
import dev.twme.sculpt.building.BuildLimits;
import dev.twme.sculpt.building.CellEdits;
import dev.twme.sculpt.building.CellVolume;
import dev.twme.sculpt.building.ShapeRasterizer;
import dev.twme.sculpt.core.CellMaterial;
import dev.twme.sculpt.editor.CellTarget;
import dev.twme.sculpt.editor.EditorSession;
import dev.twme.sculpt.editor.ToolId;
import dev.twme.sculpt.editor.VoxelBox;
import dev.twme.sculpt.editor.preview.Colors;
import dev.twme.sculpt.editor.ui.EditorDialogs;
import dev.twme.sculpt.plugin.SculptPermissions;
import dev.twme.sculpt.util.MessageUtil;

/**
 * Left click removes, right click places. {@link DrawForm} decides what: a
 * single cell per click, or a box, arc, or arc surface drawn with several
 * clicks of the same button. The other button drops an unfinished drawing.
 *
 * <p>{@code Shift}+scroll chooses the form, or the depth or thickness while
 * drawing.</p>
 */
public final class SculptTool implements Tool {

    private static final String PREFIX = "sculpt.";
    private static final String CURSOR = PREFIX + "cursor";
    private static final String DRAW = PREFIX + "draw.";
    /**
     * A held button repeats: every 6 ticks when breaking in creative, every 4
     * when using. Clicks that follow this closely belong to the same press.
     */
    static final int HOLD_TICKS_LEFT = 7;
    static final int HOLD_TICKS_RIGHT = 5;
    private static final int ARC_SEGMENTS = 24;
    private static final int SURFACE_LINES = 5;

    private DrawForm form = DrawForm.CELL;
    private int thickness = 1;
    private DrawStroke stroke;
    private long lastLeft = Long.MIN_VALUE / 2;
    private long lastRight = Long.MIN_VALUE / 2;

    @Override
    public ToolId id() {
        return ToolId.SCULPT;
    }

    public DrawForm form() {
        return form;
    }

    public int thickness() {
        return thickness;
    }

    /** Points of the unfinished drawing that are already fixed. */
    public int placed() {
        return stroke == null ? 0 : stroke.placed();
    }

    /** Whether the player may draw more than one cell at a time. */
    public static boolean canDraw(final EditorSession session) {
        return session.player().hasPermission(SculptPermissions.EDITOR_DRAW);
    }

    public void configure(final EditorSession session, final DrawForm newForm, final int newThickness) {
        if (newForm != form) drop(session);
        form = newForm;
        thickness = Math.clamp(newThickness, 1, limits(session).maxThickness());
    }

    // =====================================================================
    //  Input
    // =====================================================================

    @Override
    public void primary(final EditorSession session) {
        final boolean held = session.ticks() - lastLeft <= HOLD_TICKS_LEFT;
        lastLeft = session.ticks();
        click(session, false, held);
    }

    @Override
    public void secondary(final EditorSession session) {
        final boolean held = session.ticks() - lastRight <= HOLD_TICKS_RIGHT;
        lastRight = session.ticks();
        click(session, true, held);
    }

    private void click(final EditorSession session, final boolean adding, final boolean held) {
        if (form != DrawForm.CELL && !canDraw(session)) {
            // The permission was taken away while the form was active.
            drop(session);
            form = DrawForm.CELL;
        }
        if (form == DrawForm.CELL) {
            cell(session, adding);
            return;
        }
        if (held) return;
        if (stroke == null) {
            begin(session, adding);
            return;
        }
        if (stroke.adding() != adding) {
            drop(session);
            session.flash("editor.draw.dropped");
            return;
        }
        aim(session);
        if (!stroke.placeable()) {
            session.flash("editor.draw.same_point");
            return;
        }
        if (!stroke.place()) {
            hint(session);
        } else if (commit(session)) {
            drop(session);
        } else {
            stroke.back();
        }
    }

    private static void cell(final EditorSession session, final boolean adding) {
        final CellTarget target = session.target();
        if (target == null) return;
        final CellMaterial material = adding ? session.usableMaterial() : null;
        if (adding && material == null) return;
        final CellVolume cell = new CellVolume(target.grid(), 1, 1);
        if (adding) cell.add(target.adjacentX(), target.adjacentY(), target.adjacentZ());
        else cell.add(target.x(), target.y(), target.z());
        session.commit("sculpt", CellEdits.of(cell, operation(adding), material), color(adding));
    }

    private void begin(final EditorSession session, final boolean adding) {
        final CellTarget target = session.target();
        if (target == null) return;
        stroke = new DrawStroke(form, adding, target.cell(adding),
            target.faceX(), target.faceY(), target.faceZ());
        hint(session);
    }

    /** Build the finished drawing; returns whether it was started. */
    private boolean commit(final EditorSession session) {
        final boolean adding = stroke.adding();
        final CellMaterial material = adding ? session.usableMaterial() : null;
        if (adding && material == null) return false;
        final BuildLimits limits = limits(session);
        final Supplier<CellVolume> cells;
        if (form == DrawForm.BOX) {
            final VoxelBox box = stroke.box(thickness, session.cellSide());
            // Textured heads cannot fill whole blocks, so keep the player's grid for them.
            final int coarsest = adding && material.isTexturedPlayerHead() ? session.cellSide() : 16;
            cells = () -> SelectionActions.cells(box, limits, coarsest);
        } else {
            final Arc arc = stroke.arc();
            final Vector3d extrusion = stroke.extrusion();
            final boolean surface = form == DrawForm.ARC_SURFACE && extrusion.lengthSquared() > 0;
            final int grid = session.grid();
            final int width = thickness;
            cells = () -> {
                final CellVolume volume = new CellVolume(grid, limits.maxBlocks(), limits.maxCells());
                if (surface) ShapeRasterizer.arcSurface(arc, extrusion, width, volume);
                else ShapeRasterizer.arc(arc, width, volume);
                return volume;
            };
        }
        return session.commitAsync(form.id(),
            () -> CellEdits.of(cells.get(), operation(adding), material), color(adding));
    }

    @Override
    public void adjust(final EditorSession session, final int delta) {
        if (stroke != null) {
            thickness = Math.clamp(thickness + delta, 1, limits(session).maxThickness());
            return;
        }
        if (delta == 0) return;
        if (!canDraw(session)) {
            session.flash("editor.draw.no_permission");
            return;
        }
        form = form.step(delta);
        session.flash("editor.draw.form", formName(session));
    }

    /** {@code Q} takes back the last point. */
    @Override
    public boolean cancel(final EditorSession session) {
        if (stroke == null) return false;
        if (stroke.back()) {
            hint(session);
        } else {
            drop(session);
            session.flash("editor.draw.dropped");
        }
        return true;
    }

    @Override
    public boolean clear(final EditorSession session) {
        if (stroke == null) return false;
        drop(session);
        session.flash("editor.draw.dropped");
        return true;
    }

    @Override
    public void openSettings(final EditorSession session) {
        if (canDraw(session)) EditorDialogs.sculpt(session, this);
        else session.flash("editor.draw.no_permission");
    }

    @Override
    public void deactivate(final EditorSession session) {
        stroke = null;
        session.scene().removePrefix(PREFIX);
    }

    private void drop(final EditorSession session) {
        stroke = null;
        session.scene().removePrefix(DRAW);
    }

    /** Say what the next click sets. */
    private void hint(final EditorSession session) {
        session.flash("editor.draw." + form.id() + ".step" + (stroke.placed() + 1));
    }

    // =====================================================================
    //  Preview
    // =====================================================================

    @Override
    public void preview(final EditorSession session) {
        if (stroke == null) {
            Previews.cell(session, CURSOR, false, Colors.CURSOR);
            return;
        }
        session.scene().remove(CURSOR);
        aim(session);
        final int color = color(stroke.adding());
        if (form == DrawForm.BOX) {
            final VoxelBox box = stroke.box(thickness, session.cellSide());
            session.scene().outline(DRAW + "box", box.min(), box.max(), color);
            session.scene().faces(DRAW + "faces", box.min(), box.max(), Colors.withAlpha(color, 0x30));
            return;
        }
        session.scene().outline(DRAW + "start", stroke.first().min(), stroke.first().max(), color);
        session.scene().outline(DRAW + "end", stroke.second().min(), stroke.second().max(), color);
        if (!stroke.placeable()) {
            session.scene().removePrefix(DRAW + "arc");
            return;
        }
        previewArc(session, color);
    }

    private void previewArc(final EditorSession session, final int color) {
        // Before the height is chosen the arc is still the straight chord.
        final List<Vector3d> near = stroke.arc().points(ARC_SEGMENTS);
        session.scene().polyline(DRAW + "arc", floats(near, new Vector3d()), false, 0.03f, color);
        if (stroke.placed() < 3 || stroke.extrusion().lengthSquared() == 0) {
            session.scene().removePrefix(DRAW + "arc.");
            return;
        }
        final Vector3d extrusion = stroke.extrusion();
        for (int line = 1; line < SURFACE_LINES; line++) {
            session.scene().polyline(DRAW + "arc.u" + line, floats(near,
                new Vector3d(extrusion).mul((double) line / (SURFACE_LINES - 1))), false, 0.02f, color);
        }
        for (int line = 0; line < SURFACE_LINES; line++) {
            final Vector3d from = near.get(line * (near.size() - 1) / (SURFACE_LINES - 1));
            session.scene().polyline(DRAW + "arc.v" + line, List.of(
                new Vector3f(from), new Vector3f(new Vector3d(from).add(extrusion))), false, 0.02f, color);
        }
    }

    private void aim(final EditorSession session) {
        final Location eye = session.player().getEyeLocation();
        final org.bukkit.util.Vector direction = eye.getDirection();
        final CellTarget target = session.target();
        stroke.aim(new Vector3d(eye.getX(), eye.getY(), eye.getZ()),
            new Vector3d(direction.getX(), direction.getY(), direction.getZ()).normalize(),
            target == null ? null : target.cell(stroke.adding()),
            session.cellSide(), session.service().config().reach() * 2);
    }

    private static List<Vector3f> floats(final List<Vector3d> points, final Vector3d offset) {
        final List<Vector3f> output = new ArrayList<>(points.size());
        for (final Vector3d point : points) output.add(new Vector3f(new Vector3d(point).add(offset)));
        return output;
    }

    // =====================================================================
    //  Status
    // =====================================================================

    @Override
    public String status(final EditorSession session) {
        final String name = formName(session);
        if (stroke == null) {
            return MessageUtil.getTranslated(session.player(), "editor.status.draw", name);
        }
        if (form == DrawForm.BOX) {
            final VoxelBox box = stroke.box(thickness, session.cellSide());
            return MessageUtil.getTranslated(session.player(), "editor.status.draw_box", name,
                VoxelBox.blocks(box.sizeX()), VoxelBox.blocks(box.sizeY()),
                VoxelBox.blocks(box.sizeZ()), thickness);
        }
        final double radius = stroke.placed() < 2 ? Double.POSITIVE_INFINITY : stroke.arc().radius();
        return MessageUtil.getTranslated(session.player(), "editor.status.draw_arc", name,
            Double.isInfinite(radius) ? "–" : String.format(Locale.ROOT, "%.2f", radius), thickness);
    }

    private String formName(final EditorSession session) {
        return MessageUtil.getTranslated(session.player(), "editor.draw_form." + form.id());
    }

    private static BlockCellEdit.Operation operation(final boolean adding) {
        return adding ? BlockCellEdit.Operation.ADD : BlockCellEdit.Operation.CARVE;
    }

    private static int color(final boolean adding) {
        return adding ? Colors.ADD : Colors.REMOVE;
    }

    private static BuildLimits limits(final EditorSession session) {
        return session.service().engine().limits();
    }
}
