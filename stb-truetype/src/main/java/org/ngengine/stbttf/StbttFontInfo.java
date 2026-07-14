package org.ngengine.stbttf;

import java.nio.ByteBuffer;

/**
 * Lightweight Java representation of stbtt_fontinfo.
 */
public class StbttFontInfo {
    ByteBuffer data;

    int headOffset;
    int hheaOffset;
    int cmapOffset;
    int indexMapOffset;
    int indexMapOffsetFull;
    int hmtxOffset;
    int hmtxLength;
    int locaOffset;
    int locaLength;
    int glyfOffset;
    int glyfLength;
    int maxpOffset;
    int os2Offset;
    int kernOffset;
    int gposOffset;

    StbttCffBuffer cff;
    StbttCffBuffer charstrings;
    StbttCffBuffer gsubrs;
    StbttCffBuffer subrs;
    StbttCffBuffer fontdicts;
    StbttCffBuffer fdselect;
    int cffCharstringCount;

    int indexToLocFormat;
    int unitsPerEm;
    int numGlyphs;
    int numHMetrics;

    int ascent;
    int descent;
    int lineGap;

    int vAscent;
    int vDescent;
    int vLineGap;

    int fontstart;

    public boolean isInitialized() {
        return data != null;
    }
}

final class StbttCffBuffer {
    final ByteBuffer data;
    final int start;
    final int size;
    int cursor;

    StbttCffBuffer(ByteBuffer data, int start, int size) {
        this.data = data;
        this.start = start;
        this.size = Math.max(0, size);
    }
}
