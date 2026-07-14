package org.ngengine.stbttf;

public class StbttKerningEntry {
    public int glyph1;
    public int glyph2;
    public int advance;

    public StbttKerningEntry() {
    }

    public StbttKerningEntry(int g1, int g2, int adv) {
        this.glyph1 = g1;
        this.glyph2 = g2;
        this.advance = adv;
    }
}
