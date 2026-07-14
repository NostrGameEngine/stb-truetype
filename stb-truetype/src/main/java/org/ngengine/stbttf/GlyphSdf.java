package org.ngengine.stbttf;

import java.nio.ByteBuffer;

/** Signed-distance-field raster and placement metadata for one glyph. */
public final class GlyphSdf {
    private final int width;
    private final int height;
    private final int xOffset;
    private final int yOffset;
    private final ByteBuffer data;

    GlyphSdf(int width, int height, int xOffset, int yOffset, ByteBuffer data) {
        this.width = width;
        this.height = height;
        this.xOffset = xOffset;
        this.yOffset = yOffset;
        this.data = data;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getXOffset() { return xOffset; }
    public int getYOffset() { return yOffset; }
    public ByteBuffer getData() { return data == null ? null : data.duplicate(); }
    public boolean isEmpty() { return width <= 0 || height <= 0 || data == null || !data.hasRemaining(); }
}
