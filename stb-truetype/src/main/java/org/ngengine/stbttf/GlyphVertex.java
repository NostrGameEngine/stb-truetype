package org.ngengine.stbttf;

public class GlyphVertex {
    public int x;
    public int y;
    public int cx;
    public int cy;
    public int cx1;
    public int cy1;
    public byte type;

    public static final byte STBTT_vmove = 1;
    public static final byte STBTT_vline = 2;
    public static final byte STBTT_vcurve = 3;
    public static final byte STBTT_vcubic = 4;
}
