package org.ngengine.stbttf;

import java.nio.ByteBuffer;

/**
 * Result container for STB TrueType bitmap outputs.
 *
 * The default stride is {@code width}, matching tightly packed stbtt_Get*GlyphBitmap
 * results. Callers that wrap externally supplied output can preserve a larger
 * row stride with the stride-aware constructor.
 */
public final class GlyphBitmap {
    final int width;
    final int height;
    final int xoff;
    final int yoff;
    final int stride;
    final ByteBuffer data;

    public GlyphBitmap(int width, int height, int xoff, int yoff, ByteBuffer data) {
        this(width, height, xoff, yoff, width, data);
    }

    public GlyphBitmap(int width, int height, int xoff, int yoff, int stride, ByteBuffer data) {
        this.width = width;
        this.height = height;
        this.xoff = xoff;
        this.yoff = yoff;
        int rowWidth = Math.max(0, width);
        this.stride = stride <= 0 ? rowWidth : Math.max(rowWidth, stride);
        this.data = data;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getXOffset() {
        return xoff;
    }

    public int getYOffset() {
        return yoff;
    }

    public int getStride() {
        return stride;
    }

    /** Returns a duplicate view so cursor changes do not mutate this result. */
    public ByteBuffer getData() {
        return data == null ? null : data.duplicate();
    }

    public boolean isEmpty() {
        return width <= 0 || height <= 0 || data == null || !data.hasRemaining();
    }
}
