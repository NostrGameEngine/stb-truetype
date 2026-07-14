package org.ngengine.stbttf;

public record GlyphBounds(int x0, int y0, int x1, int y1) {

    public int width() {
        return x1 - x0;
    }

    public int height() {
        return y1 - y0;
    }
}
