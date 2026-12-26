package me.myogoo.appliedterminalmodules.client;

/** Coordinates relative to a panel. The same grid drives drawing, hit testing and pagination. */
record PanelGrid(int left, int top, int columns, int rows, int pitchX, int pitchY) {
    static final int SLOT_SIZE = 18;

    PanelGrid {
        if (columns < 1 || rows < 1 || pitchX < SLOT_SIZE || pitchY < SLOT_SIZE) {
            throw new IllegalArgumentException("A panel grid must fit at least one 18x18 slot per cell");
        }
    }

    static PanelGrid slots(int x, int y, int width, int height) {
        return new PanelGrid(x, y, width / SLOT_SIZE, height / SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
    }

    int capacity() {
        return columns * rows;
    }

    int x(int cell) {
        return left + cell % columns * pitchX + (pitchX - SLOT_SIZE) / 2;
    }

    int y(int cell) {
        return top + cell / columns * pitchY + (pitchY - SLOT_SIZE) / 2;
    }

    int cellAt(int x, int y) {
        int dx = x - left;
        int dy = y - top;
        if (dx < 0 || dy < 0 || dx >= columns * pitchX || dy >= rows * pitchY) return -1;
        return dy / pitchY * columns + dx / pitchX;
    }

    int lastPage(int count) {
        return count == 0 ? 0 : (count - 1) / capacity();
    }

    /** Reserve one row for an empty-state message. */
    int visibleRows(int count) {
        return Math.max(1, Math.min(rows, (count + columns - 1) / columns));
    }

    /** Keep the leading slot visible, or stay at the bottom if the last row was in view. */
    int reflowRow(int row, int count, PanelGrid next) {
        if (row <= 0) return 0;
        int last = next.scrollRows(count);
        return row >= scrollRows(count) ? last : Math.min(last, row * columns / next.columns);
    }

    int scrollRows(int count) {
        return Math.max(0, (count + columns - 1) / columns - rows);
    }
}
