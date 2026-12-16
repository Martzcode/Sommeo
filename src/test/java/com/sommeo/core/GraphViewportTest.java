package com.sommeo.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphViewportTest {

    private static final double EPSILON = 1e-9;

    @Test
    void convertsCoordinatesInBothDirections() {
        GraphViewport viewport = new GraphViewport();
        assertEquals(400, viewport.toScreenX(0, 800), EPSILON);
        assertEquals(300, viewport.toScreenY(0, 600), EPSILON);
        assertEquals(400 + 2.5 * GraphViewport.DEFAULT_PIXELS_PER_UNIT,
                viewport.toScreenX(2.5, 800), EPSILON);
        assertEquals(300 - 2.5 * GraphViewport.DEFAULT_PIXELS_PER_UNIT,
                viewport.toScreenY(2.5, 600), EPSILON);

        double x = viewport.toWorldX(137, 800);
        double y = viewport.toWorldY(241, 600);
        assertEquals(137, viewport.toScreenX(x, 800), EPSILON);
        assertEquals(241, viewport.toScreenY(y, 600), EPSILON);
    }

    @Test
    void pansViewportFromPixelOffsets() {
        GraphViewport viewport = new GraphViewport();
        viewport.panByPixels(40, -40);
        assertEquals(-1, viewport.getCenterX(), EPSILON);
        assertEquals(-1, viewport.getCenterY(), EPSILON);
    }

    @Test
    void zoomKeepsAnchorPointStable() {
        GraphViewport viewport = new GraphViewport();
        double worldX = viewport.toWorldX(120, 800);
        double worldY = viewport.toWorldY(80, 600);
        viewport.zoomAt(2, 120, 80, 800, 600);
        assertEquals(worldX, viewport.toWorldX(120, 800), EPSILON);
        assertEquals(worldY, viewport.toWorldY(80, 600), EPSILON);
        assertEquals(GraphViewport.DEFAULT_PIXELS_PER_UNIT * 2, viewport.getPixelsPerUnit(), EPSILON);
    }

    @Test
    void clampsZoomLevels() {
        GraphViewport viewport = new GraphViewport();
        for (int i = 0; i < 100; i++) {
            viewport.zoomBy(10);
        }
        assertEquals(GraphViewport.MAX_PIXELS_PER_UNIT, viewport.getPixelsPerUnit(), EPSILON);

        for (int i = 0; i < 200; i++) {
            viewport.zoomBy(0.1);
        }
        assertEquals(GraphViewport.MIN_PIXELS_PER_UNIT, viewport.getPixelsPerUnit(), EPSILON);
    }

    @Test
    void computesNiceGridSteps() {
        assertEquals(1, GraphViewport.niceStep(0.8), EPSILON);
        assertEquals(2, GraphViewport.niceStep(1.6), EPSILON);
        assertEquals(5, GraphViewport.niceStep(3.5), EPSILON);
        assertEquals(10, GraphViewport.niceStep(8), EPSILON);
        assertEquals(0.5, GraphViewport.niceStep(0.4), EPSILON);
        assertEquals(1, GraphViewport.niceStep(0), EPSILON);
    }

    @Test
    void formatsTickLabelsInFrenchStyle() {
        assertEquals("0", GraphViewport.formatTick(0, 1));
        assertEquals("2", GraphViewport.formatTick(2, 1));
        assertEquals("1,5", GraphViewport.formatTick(1.5, 0.5));
        assertEquals("0,05", GraphViewport.formatTick(0.05, 0.05));
    }

    @Test
    void resetRestoresDefaultView() {
        GraphViewport viewport = new GraphViewport();
        viewport.panByPixels(100, 100);
        viewport.zoomBy(4);
        viewport.reset();
        assertEquals(0, viewport.getCenterX(), EPSILON);
        assertEquals(0, viewport.getCenterY(), EPSILON);
        assertEquals(GraphViewport.DEFAULT_PIXELS_PER_UNIT, viewport.getPixelsPerUnit(), EPSILON);
    }
}
