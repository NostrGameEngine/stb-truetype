package org.ngengine.stbttf;

public final class GlyphMetrics {
    private final int advanceWidth;
    private final int leftSideBearing;

    public GlyphMetrics(int advanceWidth, int leftSideBearing) {
        this.advanceWidth = advanceWidth;
        this.leftSideBearing = leftSideBearing;
    }

    public int advanceWidth() { return advanceWidth; }
    public int leftSideBearing() { return leftSideBearing; }
}
