package org.ngengine.stbttf;

public final class ScaledFontMetrics {
    private final float ascent;
    private final float descent;
    private final float lineGap;

    public ScaledFontMetrics(float ascent, float descent, float lineGap) {
        this.ascent = ascent;
        this.descent = descent;
        this.lineGap = lineGap;
    }

    public float ascent() { return ascent; }
    public float descent() { return descent; }
    public float lineGap() { return lineGap; }
}
