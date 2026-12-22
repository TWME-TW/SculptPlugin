package dev.twme.sculpt.editor.tool;

import java.util.Locale;

/** What the Sculpt tool draws, and how many clicks it takes. */
public enum DrawForm {
    /** One click edits one cell. */
    CELL(1),
    /** Two opposite corners. */
    BOX(2),
    /** Both ends, then the height of the arc. */
    ARC(3),
    /** An arc, then the length it is swept along. */
    ARC_SURFACE(4);

    private final int clicks;

    DrawForm(final int clicks) {
        this.clicks = clicks;
    }

    public int clicks() {
        return clicks;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    DrawForm step(final int delta) {
        return values()[Math.floorMod(ordinal() + delta, values().length)];
    }
}
