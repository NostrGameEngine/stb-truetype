package org.ngengine.stbttf;

public final class GlyphBitmapMetrics {
    private final int width;
    private final int height;
    private final int xOffset;
    private final int yOffset;

    public GlyphBitmapMetrics(int width, int height, int xOffset, int yOffset) {
        this.width = width;
        this.height = height;
        this.xOffset = xOffset;
        this.yOffset = yOffset;
    }

    public int width() { return width; }
    public int height() { return height; }
    public int xOffset() { return xOffset; }
    public int yOffset() { return yOffset; }
    public boolean isEmpty() { return width == 0 || height == 0; }
}
