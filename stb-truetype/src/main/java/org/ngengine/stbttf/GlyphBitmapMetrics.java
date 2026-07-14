package org.ngengine.stbttf;

public record GlyphBitmapMetrics(int width, int height, int xOffset, int yOffset) {

    public boolean isEmpty() {
        return width == 0 || height == 0;
    }
}
