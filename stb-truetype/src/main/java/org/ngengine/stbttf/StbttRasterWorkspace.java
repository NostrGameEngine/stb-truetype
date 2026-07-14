package org.ngengine.stbttf;

/**
 * Caller-owned temporary storage for bitmap rasterization from precomputed shapes.
 *
 * All arrays are optional for convenience paths, but the workspace-aware raster
 * APIs require each array to be non-null and large enough for the glyph being
 * rasterized. If any array is too small, those APIs fail without allocating or
 * growing the workspace.
 */
public final class StbttRasterWorkspace {
    public float[] edgeX0;
    public float[] edgeY0;
    public float[] edgeX1;
    public float[] edgeY1;
    public int[] edgeDir;
    public float[] scanX;
    public int[] scanDir;
    public float[] rowCoverage;

    public StbttRasterWorkspace() {
    }

    public StbttRasterWorkspace(float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1, int[] edgeDir,
                                  float[] scanX, int[] scanDir, float[] rowCoverage) {
        this.edgeX0 = edgeX0;
        this.edgeY0 = edgeY0;
        this.edgeX1 = edgeX1;
        this.edgeY1 = edgeY1;
        this.edgeDir = edgeDir;
        this.scanX = scanX;
        this.scanDir = scanDir;
        this.rowCoverage = rowCoverage;
    }

    public StbttRasterWorkspace set(float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1, int[] edgeDir,
                                      float[] scanX, int[] scanDir, float[] rowCoverage) {
        this.edgeX0 = edgeX0;
        this.edgeY0 = edgeY0;
        this.edgeX1 = edgeX1;
        this.edgeY1 = edgeY1;
        this.edgeDir = edgeDir;
        this.scanX = scanX;
        this.scanDir = scanDir;
        this.rowCoverage = rowCoverage;
        return this;
    }

    public void reset() {
        edgeX0 = null;
        edgeY0 = null;
        edgeX1 = null;
        edgeY1 = null;
        edgeDir = null;
        scanX = null;
        scanDir = null;
        rowCoverage = null;
    }

    public int edgeCapacity() {
        if (edgeX0 == null || edgeY0 == null || edgeX1 == null || edgeY1 == null || edgeDir == null) {
            return 0;
        }
        return Math.min(Math.min(Math.min(edgeX0.length, edgeY0.length), Math.min(edgeX1.length, edgeY1.length)), edgeDir.length);
    }

    public int scanCapacity() {
        if (scanX == null || scanDir == null) {
            return 0;
        }
        return Math.min(scanX.length, scanDir.length);
    }

    public int rowCoverageCapacity() {
        return rowCoverage == null ? 0 : rowCoverage.length;
    }
}
