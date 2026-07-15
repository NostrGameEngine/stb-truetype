package org.ngengine.stbttf;

public final class GlyphBounds {
    private final int x0;
    private final int y0;
    private final int x1;
    private final int y1;

    public GlyphBounds(int x0, int y0, int x1, int y1) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
    }

    public int x0() { return x0; }
    public int y0() { return y0; }
    public int x1() { return x1; }
    public int y1() { return y1; }
    public int width() { return x1 - x0; }
    public int height() { return y1 - y0; }
}
