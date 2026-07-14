package org.ngengine.stbttf;

public class StbttBakedChar {
    /**
     * Atlas coordinates stored with stb_truetype's unsigned-short bit pattern.
     * Read with {@code value & 0xffff} when coordinates may exceed 32767.
     */
    public short x0;
    public short y0;
    public short x1;
    public short y1;
    public float xoff;
    public float yoff;
    public float xadvance;

    public int x0u() {
        return x0 & 0xffff;
    }

    public int y0u() {
        return y0 & 0xffff;
    }

    public int x1u() {
        return x1 & 0xffff;
    }

    public int y1u() {
        return y1 & 0xffff;
    }
}
