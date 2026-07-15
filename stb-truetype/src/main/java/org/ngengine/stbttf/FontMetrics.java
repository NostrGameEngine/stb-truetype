package org.ngengine.stbttf;

public final class FontMetrics {
    private final int ascent;
    private final int descent;
    private final int lineGap;

    public FontMetrics(int ascent, int descent, int lineGap) {
        this.ascent = ascent;
        this.descent = descent;
        this.lineGap = lineGap;
    }

    public int ascent() { return ascent; }
    public int descent() { return descent; }
    public int lineGap() { return lineGap; }
}
