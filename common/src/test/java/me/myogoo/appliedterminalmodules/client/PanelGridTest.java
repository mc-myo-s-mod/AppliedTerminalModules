package me.myogoo.appliedterminalmodules.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PanelGridTest {
    @Test
    void resizingChestKeepsTheSameInventoryRegionInView() {
        var wide = PanelGrid.slots(5, 22, 9 * 18, 54);
        var narrow = PanelGrid.slots(5, 22, 6 * 18, 54);
        var compact = PanelGrid.slots(7, 22, 4 * 18, 36);
        var grids = new PanelGrid[] { wide, narrow, compact };
        for (var from : grids) {
            for (var to : grids) {
                checkReflow(from, to);
            }
        }
    }

    private static void checkReflow(PanelGrid from, PanelGrid to) {
        for (int count = 0; count <= 54; count++) {
            int end = from.scrollRows(count);
            assertEquals(0, from.reflowRow(0, count, to));
            if (end > 0) assertEquals(to.scrollRows(count), from.reflowRow(end, count, to));
            for (int row = 1; row < end; row++) {
                int first = from.columns() * row;
                int mapped = from.reflowRow(row, count, to) * to.columns();
                assertTrue(mapped <= first && first < mapped + to.capacity());
            }
        }
    }

    @Test
    void chestHeightAndLastRowTrackTheRealInventory() {
        for (int columns : new int[] { 4, 6, 9 }) {
            var grid = PanelGrid.slots(5, 22, columns * 18, columns == 4 ? 36 : 54);
            assertEquals(1, grid.visibleRows(0));
            assertEquals(1, grid.visibleRows(columns));
            assertEquals(2, grid.visibleRows(columns + 1));
            assertEquals(grid.rows(), grid.visibleRows(27));
            for (int count = 1; count <= 54; count++) {
                int first = grid.scrollRows(count) * columns;
                int last = count - 1 - first;
                assertTrue(last >= 0 && last < grid.capacity());
                assertEquals(last, grid.cellAt(grid.x(last) + 8, grid.y(last) + 8));
                assertEquals(last / columns + 1, grid.visibleRows(count));
            }
        }
    }

    @Test
    void nativeGearSlotsScrollOneRowAtATime() {
        var gear = PanelGrid.slots(8, 23, 90, 36);
        assertEquals(10, gear.capacity());
        assertEquals(0, gear.scrollRows(0));
        assertEquals(0, gear.scrollRows(10));
        assertEquals(1, gear.scrollRows(11));
        assertEquals(1, gear.scrollRows(15));
        assertEquals(2, gear.scrollRows(16));
        assertEquals(80, gear.x(9));
        assertEquals(41, gear.y(9));
    }

    @Test
    void previewsMatchTheirClickableCellsIncludingRestockSpacing() {
        for (var grid : new PanelGrid[] {
                PanelGrid.slots(9, 53, 108, 36), PanelGrid.slots(9, 53, 108, 54),
                new PanelGrid(8, 22, 3, 3, 20, 20) }) {
            for (int cell = 0; cell < grid.capacity(); cell++) {
                assertEquals(cell, grid.cellAt(grid.x(cell), grid.y(cell)));
                assertEquals(cell, grid.cellAt(grid.x(cell) + 17, grid.y(cell) + 17));
            }
            assertEquals(0, grid.cellAt(grid.left(), grid.top()));
            assertEquals(-1, grid.cellAt(grid.left() - 1, grid.top()));
            assertEquals(-1, grid.cellAt(grid.left(), grid.top() - 1));
            assertEquals(-1, grid.cellAt(grid.left() + grid.columns() * grid.pitchX(), grid.top()));
            assertEquals(-1, grid.cellAt(grid.left(), grid.top() + grid.rows() * grid.pitchY()));
        }
    }

    @Test
    void pageLimitsTrackTheCurrentRecipeCount() {
        var cutter = PanelGrid.slots(9, 53, 108, 36);
        var loom = PanelGrid.slots(9, 53, 108, 54);
        assertEquals(0, cutter.lastPage(0));
        assertEquals(0, cutter.lastPage(12));
        assertEquals(1, cutter.lastPage(13));
        assertEquals(1, loom.lastPage(36));
        assertEquals(2, loom.lastPage(37));
        assertThrows(IllegalArgumentException.class, () -> PanelGrid.slots(1, 1, 17, 18));
    }
}
