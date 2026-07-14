package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Internal Java port of the stb_truetype.h algorithms.
 */
final class TrueTypeEngine {

    private static final IntFunction<ByteBuffer> DEFAULT_ALLOCATOR = ByteBuffer::allocate;
    private static final GlyphBitmap EMPTY_BITMAP = new GlyphBitmap(0, 0, 0, 0, ByteBuffer.allocate(0));
    public static final int STBTT_MACSTYLE_DONTCARE = 0;
    public static final int STBTT_MACSTYLE_BOLD = 1;
    public static final int STBTT_MACSTYLE_ITALIC = 2;
    public static final int STBTT_MACSTYLE_UNDERSCORE = 4;
    public static final int STBTT_MACSTYLE_UNDERLINE = STBTT_MACSTYLE_UNDERSCORE;
    public static final int STBTT_MACSTYLE_NONE = 8;
    private static final int STBTT_MACSTYLE_MASK = STBTT_MACSTYLE_BOLD | STBTT_MACSTYLE_ITALIC | STBTT_MACSTYLE_UNDERSCORE;
    public static final int STBTT_PLATFORM_ID_UNICODE = 0;
    public static final int STBTT_PLATFORM_ID_MAC = 1;
    public static final int STBTT_PLATFORM_ID_ISO = 2;
    public static final int STBTT_PLATFORM_ID_MICROSOFT = 3;
    public static final int STBTT_UNICODE_EID_UNICODE_1_0 = 0;
    public static final int STBTT_UNICODE_EID_UNICODE_1_1 = 1;
    public static final int STBTT_UNICODE_EID_ISO_10646 = 2;
    public static final int STBTT_UNICODE_EID_UNICODE_2_0_BMP = 3;
    public static final int STBTT_UNICODE_EID_UNICODE_2_0_FULL = 4;
    public static final int STBTT_MS_EID_SYMBOL = 0;
    public static final int STBTT_MS_EID_UNICODE_BMP = 1;
    public static final int STBTT_MS_EID_SHIFTJIS = 2;
    public static final int STBTT_MS_EID_UNICODE_FULL = 10;
    public static final int STBTT_MAC_EID_ROMAN = 0;
    public static final int STBTT_MAC_EID_JAPANESE = 1;
    public static final int STBTT_MAC_EID_CHINESE_TRAD = 2;
    public static final int STBTT_MAC_EID_KOREAN = 3;
    public static final int STBTT_MAC_EID_ARABIC = 4;
    public static final int STBTT_MAC_EID_HEBREW = 5;
    public static final int STBTT_MAC_EID_GREEK = 6;
    public static final int STBTT_MAC_EID_RUSSIAN = 7;
    public static final int STBTT_MS_LANG_ENGLISH = 0x0409;
    public static final int STBTT_MS_LANG_ITALIAN = 0x0410;
    public static final int STBTT_MS_LANG_CHINESE = 0x0804;
    public static final int STBTT_MS_LANG_JAPANESE = 0x0411;
    public static final int STBTT_MS_LANG_DUTCH = 0x0413;
    public static final int STBTT_MS_LANG_KOREAN = 0x0412;
    public static final int STBTT_MS_LANG_FRENCH = 0x040c;
    public static final int STBTT_MS_LANG_RUSSIAN = 0x0419;
    public static final int STBTT_MS_LANG_GERMAN = 0x0407;
    public static final int STBTT_MS_LANG_SPANISH = 0x0409;
    public static final int STBTT_MS_LANG_HEBREW = 0x040d;
    public static final int STBTT_MS_LANG_SWEDISH = 0x041D;
    public static final int STBTT_MAC_LANG_ENGLISH = 0;
    public static final int STBTT_MAC_LANG_FRENCH = 1;
    public static final int STBTT_MAC_LANG_GERMAN = 2;
    public static final int STBTT_MAC_LANG_ITALIAN = 3;
    public static final int STBTT_MAC_LANG_DUTCH = 4;
    public static final int STBTT_MAC_LANG_SWEDISH = 5;
    public static final int STBTT_MAC_LANG_SPANISH = 6;
    public static final int STBTT_MAC_LANG_HEBREW = 10;
    public static final int STBTT_MAC_LANG_JAPANESE = 11;
    public static final int STBTT_MAC_LANG_ARABIC = 12;
    public static final int STBTT_MAC_LANG_CHINESE_TRAD = 19;
    public static final int STBTT_MAC_LANG_KOREAN = 23;
    public static final int STBTT_MAC_LANG_RUSSIAN = 32;
    public static final int STBTT_MAC_LANG_CHINESE_SIMPLIFIED = 33;
    public static final int STBTT_MAX_OVERSAMPLE = 8;
    public static final byte STBTT_vmove = GlyphVertex.STBTT_vmove;
    public static final byte STBTT_vline = GlyphVertex.STBTT_vline;
    public static final byte STBTT_vcurve = GlyphVertex.STBTT_vcurve;
    public static final byte STBTT_vcubic = GlyphVertex.STBTT_vcubic;
    private static final int STBTT__OVER_MASK = STBTT_MAX_OVERSAMPLE - 1;
    private static final int MAX_GLYPH_VERTICES = 1 << 20;

    public static float STBTT_POINT_SIZE(float size) {
        return -size;
    }

    public static int STBTT_POINT_SIZE(int size) {
        return -size;
    }

    private static ByteBuffer allocateBytes(int size, IntFunction<ByteBuffer> allocator) {
        if (size <= 0) {
            return EMPTY_BITMAP.data;
        }
        IntFunction<ByteBuffer> alloc = allocator == null ? DEFAULT_ALLOCATOR : allocator;
        ByteBuffer out = alloc.apply(size);
        if (out == null) {
            return null;
        }
        if (out.isReadOnly()) {
            return null;
        }
        out.clear();
        if (out.capacity() < size) {
            return null;
        }
        out.limit(size);
        return out;
    }

    private static ByteBuffer writableSlice(ByteBuffer buffer) {
        if (buffer == null) {
            return null;
        }
        ByteBuffer view = buffer.slice();
        return view.isReadOnly() ? null : view;
    }

    private static GlyphBitmap emptyBitmap(AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width != null) {
            width.set(0);
        }
        if (height != null) {
            height.set(0);
        }
        if (xoff != null) {
            xoff.set(0);
        }
        if (yoff != null) {
            yoff.set(0);
        }
        return EMPTY_BITMAP;
    }

    private static int tag(String t) {
        return (t.charAt(0) << 24) | (t.charAt(1) << 16) | (t.charAt(2) << 8) | t.charAt(3);
    }

    private static int readByte(ByteBuffer d, int off) {
        return d == null || off < 0 || off >= d.limit() ? 0 : d.get(off) & 0xFF;
    }

    private static int readSignedByte(ByteBuffer d, int off) {
        return d == null || off < 0 || off >= d.limit() ? 0 : d.get(off);
    }

    private static int readUShort(byte[] d, int off) {
        return d == null || off < 0 || off > d.length - 2 ? 0 : ((d[off] & 0xFF) << 8) | (d[off + 1] & 0xFF);
    }

    private static int readUShort(ByteBuffer d, int off) {
        return d == null || off < 0 || off > d.limit() - 2 ? 0 : ((d.get(off) & 0xFF) << 8) | (d.get(off + 1) & 0xFF);
    }

    private static int readShort(byte[] d, int off) {
        return (short) readUShort(d, off);
    }

    private static int readShort(ByteBuffer d, int off) {
        return (short) readUShort(d, off);
    }

    private static long readULong(byte[] d, int off) {
        if (d == null || off < 0 || off > d.length - 4) {
            return 0;
        }
        return ((long) (d[off] & 0xFF) << 24)
                | ((long) (d[off + 1] & 0xFF) << 16)
                | ((long) (d[off + 2] & 0xFF) << 8)
                | (d[off + 3] & 0xFFL);
    }

    private static long readULong(ByteBuffer d, int off) {
        return d == null || off < 0 || off > d.limit() - 4 ? 0L
                : ((long) (d.get(off) & 0xFF) << 24)
                | ((long) (d.get(off + 1) & 0xFF) << 16)
                | ((long) (d.get(off + 2) & 0xFF) << 8)
                | (d.get(off + 3) & 0xFFL);
    }

    private static byte[] toByteArray(ByteBuffer buffer, int len) {
        if (buffer == null || len <= 0) {
            return new byte[0];
        }
        ByteBuffer view = buffer.duplicate();
        int srcPos = view.position();
        int copyLen = Math.min(len, view.remaining());
        byte[] out = new byte[copyLen];
        if (view.hasArray()) {
            int arrayOffset = view.arrayOffset();
            long arrayStart = (long) arrayOffset + srcPos;
            if (arrayStart >= 0 && arrayStart <= Integer.MAX_VALUE) {
                System.arraycopy(view.array(), (int) arrayStart, out, 0, copyLen);
                return out;
            }
        }
        for (int i = 0; i < copyLen; i++) {
            out[i] = view.get(srcPos + i);
        }
        return out;
    }

    private static byte[] toByteArray(ByteBuffer buffer, int offset, int len) {
        if (buffer == null || len <= 0 || offset < 0 || offset > buffer.limit()) {
            return new byte[0];
        }
        ByteBuffer view = buffer.duplicate();
        int srcPos = offset;
        int copyLen = Math.min(len, view.limit() - srcPos);
        byte[] out = new byte[copyLen];
        if (view.hasArray()) {
            int arrayOffset = view.arrayOffset();
            long arrayStart = (long) arrayOffset + srcPos;
            if (arrayStart >= 0 && arrayStart <= Integer.MAX_VALUE) {
                System.arraycopy(view.array(), (int) arrayStart, out, 0, copyLen);
                return out;
            }
        }
        for (int i = 0; i < copyLen; i++) {
            out[i] = view.get(srcPos + i);
        }
        return out;
    }

    private static int findTable(ByteBuffer data, int tag) {
        return findTable(data, tag, 0);
    }

    private static int findTable(ByteBuffer data, int tag, int baseOffset) {
        if (!canRead(data, baseOffset, 12)) {
            return 0;
        }
        int numTables = readUShort(data, baseOffset + 4);
        int entryOff = checkedOffset(baseOffset, 12);
        for (int i = 0; i < numTables; i++) {
            int off = checkedOffset(entryOff, 16L * i);
            if (!canRead(data, off, 16)) {
                return 0;
            }
            int seen = readUShort(data, off) << 16 | readUShort(data, off + 2);
            if (seen == tag) {
                long tableOffset = readULong(data, off + 8);
                int absolute = tableOffset > Integer.MAX_VALUE ? -1 : (int) tableOffset;
                return canRead(data, absolute, 0) ? absolute : 0;
            }
        }
        return 0;
    }

    private static int findTable(byte[] data, int tag) {
        return data == null ? 0 : findTable(ByteBuffer.wrap(data), tag);
    }

    private static int findTable(byte[] data, int tag, int baseOffset) {
        return data == null ? 0 : findTable(ByteBuffer.wrap(data), tag, baseOffset);
    }

    private static int findTableLength(ByteBuffer data, int tag) {
        return findTableLength(data, tag, 0);
    }

    private static int findTableLength(ByteBuffer data, int tag, int baseOffset) {
        if (!canRead(data, baseOffset, 12)) {
            return 0;
        }
        int numTables = readUShort(data, baseOffset + 4);
        int entryOff = checkedOffset(baseOffset, 12);
        for (int i = 0; i < numTables; i++) {
            int off = checkedOffset(entryOff, 16L * i);
            if (!canRead(data, off, 16)) {
                return 0;
            }
            int seen = readUShort(data, off) << 16 | readUShort(data, off + 2);
            if (seen == tag) {
                long tableOffset = readULong(data, off + 8);
                long tableLength = readULong(data, off + 12);
                int absolute = tableOffset > Integer.MAX_VALUE ? -1 : (int) tableOffset;
                if (tableLength > Integer.MAX_VALUE || !canRead(data, absolute, (int) tableLength)) {
                    return 0;
                }
                return (int) tableLength;
            }
        }
        return 0;
    }

    private static int findTableLength(byte[] data, int tag) {
        return data == null ? 0 : findTableLength(ByteBuffer.wrap(data), tag);
    }

    private static int findTableLength(byte[] data, int tag, int baseOffset) {
        return data == null ? 0 : findTableLength(ByteBuffer.wrap(data), tag, baseOffset);
    }

    private static boolean selectCmapOffsets(ByteBuffer data, int cmap, StbttFontInfo info) {
        if (info == null) {
            return false;
        }
        info.indexMapOffset = -1;
        info.indexMapOffsetFull = -1;
        if (!canRead(data, cmap, 4)) {
            return false;
        }
        int numTables = readUShort(data, cmap + 2);
        for (int i = 0; i < numTables; i++) {
            long entryLong = (long) cmap + 4L + (long) i * 8L;
            if (entryLong > Integer.MAX_VALUE || !canRead(data, (int) entryLong, 8)) {
                if (info != null) {
                    info.indexMapOffset = -1;
                    info.indexMapOffsetFull = -1;
                }
                return false;
            }
            int entry = (int) entryLong;
            int platform = readUShort(data, entry);
            int encoding = readUShort(data, entry + 2);
            long subtable = readULong(data, entry + 4);
            long subtableStart = (long) cmap + subtable;
            if (subtable > Integer.MAX_VALUE || subtableStart > Integer.MAX_VALUE || !canRead(data, (int) subtableStart, 2)) {
                continue;
            }
            int subtableOffset = (int) subtable;
            if (platform == 3 && (encoding == 1 || encoding == 10)) {
                info.indexMapOffset = subtableOffset;
                if (encoding == 10) {
                    info.indexMapOffsetFull = subtableOffset;
                }
            } else if (platform == 0) {
                info.indexMapOffset = subtableOffset;
            }
        }
        return info != null && info.indexMapOffset >= 0;
    }

    private static StbttCffBuffer cffEmpty() {
        return new StbttCffBuffer(null, 0, 0);
    }

    private static StbttCffBuffer cffBuf(ByteBuffer data, int start, int size) {
        if (data == null || start < 0 || size <= 0 || start > data.limit()) {
            return cffEmpty();
        }
        return new StbttCffBuffer(data, start, Math.min(size, data.limit() - start));
    }

    private static StbttCffBuffer cffCopy(StbttCffBuffer b) {
        if (b == null || b.data == null || b.size <= 0) {
            return cffEmpty();
        }
        StbttCffBuffer out = new StbttCffBuffer(b.data, b.start, b.size);
        out.cursor = b.cursor;
        return out;
    }

    private static boolean cffHasData(StbttCffBuffer b) {
        return b != null && b.data != null && b.size > 0;
    }

    private static boolean cffCanRead(StbttCffBuffer b, int offset, int bytes) {
        return cffHasData(b) && offset >= 0 && bytes >= 0 && (long) offset + bytes <= b.size;
    }

    private static int cffGet8(StbttCffBuffer b) {
        if (!cffHasData(b) || b.cursor >= b.size) {
            return 0;
        }
        return b.data.get(b.start + b.cursor++) & 0xFF;
    }

    private static int cffPeek8(StbttCffBuffer b) {
        if (!cffHasData(b) || b.cursor >= b.size) {
            return 0;
        }
        return b.data.get(b.start + b.cursor) & 0xFF;
    }

    private static void cffSeek(StbttCffBuffer b, int offset) {
        if (b == null) {
            return;
        }
        if (offset < 0 || offset > b.size) {
            b.cursor = b.size;
        } else {
            b.cursor = offset;
        }
    }

    private static void cffSkip(StbttCffBuffer b, int bytes) {
        if (b != null) {
            long offset = (long) b.cursor + bytes;
            cffSeek(b, offset < Integer.MIN_VALUE || offset > Integer.MAX_VALUE ? b.size : (int) offset);
        }
    }

    private static int cffGet(StbttCffBuffer b, int n) {
        if (n < 0 || n > 4 || !cffCanRead(b, b == null ? 0 : b.cursor, n)) {
            if (b != null) {
                b.cursor = b.size;
            }
            return 0;
        }
        int v = 0;
        for (int i = 0; i < n; i++) {
            v = (v << 8) | cffGet8(b);
        }
        return v;
    }

    private static int cffGet16(StbttCffBuffer b) {
        return cffGet(b, 2);
    }

    private static int cffGet32(StbttCffBuffer b) {
        return cffGet(b, 4);
    }

    private static StbttCffBuffer cffRange(StbttCffBuffer b, int offset, int size) {
        if (!cffHasData(b) || offset < 0 || size < 0 || offset > b.size || size > b.size - offset) {
            return cffEmpty();
        }
        return new StbttCffBuffer(b.data, b.start + offset, size);
    }

    private static StbttCffBuffer cffGetIndex(StbttCffBuffer b) {
        if (b == null || !cffHasData(b) || b.cursor + 2 > b.size) {
            return cffEmpty();
        }
        int start = b == null ? 0 : b.cursor;
        int count = cffGet16(b);
        if (count > 0) {
            if (b.cursor >= b.size) {
                return cffEmpty();
            }
            int offsize = cffGet8(b);
            if (offsize < 1 || offsize > 4) {
                return cffEmpty();
            }
            long offsetArrayBytes = (long) offsize * ((long) count + 1L);
            if ((long) b.cursor + offsetArrayBytes > b.size) {
                return cffEmpty();
            }
            cffSkip(b, offsize * count);
            int lastOffset = cffGet(b, offsize);
            if (lastOffset < 1 || (long) b.cursor + (long) lastOffset - 1L > b.size) {
                return cffEmpty();
            }
            cffSkip(b, lastOffset - 1);
        }
        return cffRange(b, start, b == null ? 0 : b.cursor - start);
    }

    private static int cffInt(StbttCffBuffer b) {
        int b0 = cffGet8(b);
        if (b0 >= 32 && b0 <= 246) {
            return b0 - 139;
        }
        if (b0 >= 247 && b0 <= 250) {
            return (b0 - 247) * 256 + cffGet8(b) + 108;
        }
        if (b0 >= 251 && b0 <= 254) {
            return -(b0 - 251) * 256 - cffGet8(b) - 108;
        }
        if (b0 == 28) {
            return (short) cffGet16(b);
        }
        if (b0 == 29) {
            return cffGet32(b);
        }
        return 0;
    }

    private static void cffSkipOperand(StbttCffBuffer b) {
        int b0 = cffPeek8(b);
        if (b0 == 30) {
            cffSkip(b, 1);
            while (b != null && b.cursor < b.size) {
                int v = cffGet8(b);
                if ((v & 0x0F) == 0x0F || (v >>> 4) == 0x0F) {
                    break;
                }
            }
        } else {
            cffInt(b);
        }
    }

    private static StbttCffBuffer dictGet(StbttCffBuffer dict, int key) {
        StbttCffBuffer b = cffCopy(dict);
        cffSeek(b, 0);
        while (b.cursor < b.size) {
            int start = b.cursor;
            while (b.cursor < b.size && cffPeek8(b) >= 28) {
                cffSkipOperand(b);
            }
            int end = b.cursor;
            int op = cffGet8(b);
            if (op == 12) {
                op = cffGet8(b) | 0x100;
            }
            if (op == key) {
                return cffRange(b, start, end - start);
            }
        }
        return cffEmpty();
    }

    private static void dictGetInts(StbttCffBuffer dict, int key, int[] out) {
        StbttCffBuffer operands = dictGet(dict, key);
        for (int i = 0; out != null && i < out.length && operands.cursor < operands.size; i++) {
            out[i] = cffInt(operands);
        }
    }

    private static int dictGetInt(StbttCffBuffer dict, int key, int item, int defaultValue) {
        StbttCffBuffer operands = dictGet(dict, key);
        for (int i = 0; i <= item && operands.cursor < operands.size; i++) {
            int value = cffInt(operands);
            if (i == item) {
                return value;
            }
        }
        return defaultValue;
    }

    private static int cffIndexCount(StbttCffBuffer index) {
        StbttCffBuffer b = cffCopy(index);
        cffSeek(b, 0);
        return cffGet16(b);
    }

    private static StbttCffBuffer cffIndexGet(StbttCffBuffer index, int item) {
        StbttCffBuffer b = cffCopy(index);
        cffSeek(b, 0);
        if (!cffHasData(b) || b.size < 2) {
            return cffEmpty();
        }
        int count = cffGet16(b);
        if (item < 0 || item >= count) {
            return cffEmpty();
        }
        if (b.cursor >= b.size) {
            return cffEmpty();
        }
        int offsize = cffGet8(b);
        if (offsize < 1 || offsize > 4) {
            return cffEmpty();
        }
        long offsetArrayBytes = (long) offsize * ((long) count + 1L);
        if ((long) b.cursor + offsetArrayBytes > b.size) {
            return cffEmpty();
        }
        cffSkip(b, item * offsize);
        int start = cffGet(b, offsize);
        int end = cffGet(b, offsize);
        if (start < 1 || end < start) {
            return cffEmpty();
        }
        long dataStart = 3L + offsetArrayBytes;
        long itemStart = dataStart + (long) start - 1L;
        long itemLength = (long) end - start;
        if (itemStart > Integer.MAX_VALUE || itemLength > Integer.MAX_VALUE) {
            return cffEmpty();
        }
        return cffRange(b, (int) itemStart, (int) itemLength);
    }

    private static StbttCffBuffer getSubrs(StbttCffBuffer cff, StbttCffBuffer fontdict) {
        int privateSize = dictGetInt(fontdict, 18, 0, 0);
        int privateOffset = dictGetInt(fontdict, 18, 1, 0);
        if (privateSize == 0 || privateOffset == 0) {
            return cffEmpty();
        }
        StbttCffBuffer pdict = cffRange(cff, privateOffset, privateSize);
        int subrsOff = dictGetInt(pdict, 19, 0, 0);
        if (subrsOff == 0) {
            return cffEmpty();
        }
        StbttCffBuffer b = cffCopy(cff);
        long subrsOffset = (long) privateOffset + subrsOff;
        if (subrsOffset > Integer.MAX_VALUE || !cffCanRead(cff, (int) subrsOffset, 2)) {
            return cffEmpty();
        }
        cffSeek(b, (int) subrsOffset);
        return cffGetIndex(b);
    }

    private static int getSubrBias(StbttCffBuffer index) {
        int count = cffIndexCount(index);
        if (count >= 33900) {
            return 32768;
        }
        if (count >= 1240) {
            return 1131;
        }
        return 107;
    }

    private static StbttCffBuffer getSubr(StbttCffBuffer index, int n) {
        int biased = n + getSubrBias(index);
        int count = cffIndexCount(index);
        if (biased < 0 || biased >= count) {
            return cffEmpty();
        }
        return cffIndexGet(index, biased);
    }

    private static boolean initCffFont(StbttFontInfo info, ByteBuffer bytes, int cffOffset, int cffLength) {
        int safeLength = cffLength > 0 ? cffLength : bytes.limit() - cffOffset;
        info.cff = cffBuf(bytes, cffOffset, safeLength);
        info.charstrings = cffEmpty();
        info.gsubrs = cffEmpty();
        info.subrs = cffEmpty();
        info.fontdicts = cffEmpty();
        info.fdselect = cffEmpty();

        if (!cffCanRead(info.cff, 0, 4)) {
            return false;
        }
        StbttCffBuffer b = cffCopy(info.cff);
        cffSkip(b, 2);
        int headerSize = cffGet8(b);
        if (headerSize < 4 || headerSize > info.cff.size) {
            return false;
        }
        cffSeek(b, headerSize);
        cffGetIndex(b);
        StbttCffBuffer topDictIndex = cffGetIndex(b);
        StbttCffBuffer topDict = cffIndexGet(topDictIndex, 0);
        cffGetIndex(b);
        info.gsubrs = cffGetIndex(b);

        int charstrings = dictGetInt(topDict, 17, 0, 0);
        int cstype = dictGetInt(topDict, 0x100 | 6, 0, 2);
        int fdarrayoff = dictGetInt(topDict, 0x100 | 36, 0, 0);
        int fdselectoff = dictGetInt(topDict, 0x100 | 37, 0, 0);
        info.subrs = getSubrs(info.cff, topDict);

        if (cstype != 2 || charstrings == 0) {
            return false;
        }

        if (fdarrayoff != 0) {
            if (fdselectoff == 0) {
                return false;
            }
            if (!cffCanRead(info.cff, fdarrayoff, 2) || !cffCanRead(info.cff, fdselectoff, 1)) {
                return false;
            }
            StbttCffBuffer fd = cffCopy(info.cff);
            cffSeek(fd, fdarrayoff);
            info.fontdicts = cffGetIndex(fd);
            info.fdselect = cffRange(info.cff, fdselectoff, info.cff.size - fdselectoff);
        }

        StbttCffBuffer cs = cffCopy(info.cff);
        cffSeek(cs, charstrings);
        info.charstrings = cffGetIndex(cs);
        return cffIndexCount(info.charstrings) > 0;
    }

    private static boolean validTTFHeader(ByteBuffer bytes) {
        return bytes != null && validTTFHeader(bytes, 0);
    }

    private static boolean validTTFHeader(ByteBuffer bytes, int offset) {
        if (!canRead(bytes, offset, 4)) {
            return false;
        }

        return (bytes.get(offset) == 0 && bytes.get(offset + 1) == 1 && bytes.get(offset + 2) == 0 && bytes.get(offset + 3) == 0)
                || (bytes.get(offset) == '1' && bytes.get(offset + 1) == 0 && bytes.get(offset + 2) == 0 && bytes.get(offset + 3) == 0)
                || (bytes.get(offset) == 'O' && bytes.get(offset + 1) == 'T' && bytes.get(offset + 2) == 'T' && bytes.get(offset + 3) == 'O')
                || (bytes.get(offset) == 't' && bytes.get(offset + 1) == 'y' && bytes.get(offset + 2) == 'p' && bytes.get(offset + 3) == '1')
                || (bytes.get(offset) == 't' && bytes.get(offset + 1) == 'r' && bytes.get(offset + 2) == 'u' && bytes.get(offset + 3) == 'e');
    }

    private static boolean validTTFHeader(byte[] bytes) {
        return validTTFHeader(bytes, 0);
    }

    private static boolean validTTFHeader(byte[] bytes, int offset) {
        if (bytes == null || offset < 0 || (long) offset + 4L > bytes.length) {
            return false;
        }
        return validTTFHeader(ByteBuffer.wrap(bytes), offset);
    }

    /**
     * Initialize a font object from TrueType bytes.
     * Returns 1 on success, 0 on failure.
     */
    private static void resetFontinfo(StbttFontInfo info) {
        if (info == null) {
            return;
        }
        info.data = null;
        info.headOffset = 0;
        info.hheaOffset = 0;
        info.cmapOffset = 0;
        info.indexMapOffset = -1;
        info.indexMapOffsetFull = -1;
        info.hmtxOffset = 0;
        info.hmtxLength = 0;
        info.locaOffset = 0;
        info.locaLength = 0;
        info.glyfOffset = 0;
        info.glyfLength = 0;
        info.maxpOffset = 0;
        info.os2Offset = 0;
        info.kernOffset = 0;
        info.gposOffset = 0;
        info.cff = cffEmpty();
        info.charstrings = cffEmpty();
        info.gsubrs = cffEmpty();
        info.subrs = cffEmpty();
        info.fontdicts = cffEmpty();
        info.fdselect = cffEmpty();
        info.cffCharstringCount = 0;
        info.indexToLocFormat = 0;
        info.unitsPerEm = 0;
        info.numGlyphs = 0;
        info.numHMetrics = 0;
        info.ascent = 0;
        info.descent = 0;
        info.lineGap = 0;
        info.vAscent = 0;
        info.vDescent = 0;
        info.vLineGap = 0;
        info.fontstart = 0;
    }

    private static int failInitFont(StbttFontInfo info) {
        resetFontinfo(info);
        return 0;
    }

    public static int stbtt_InitFont(StbttFontInfo info, ByteBuffer data, int offset) {
        try {
            if (info == null || data == null) {
                return failInitFont(info);
            }
            resetFontinfo(info);

            ByteBuffer view = data.duplicate();
            int base = view.position();
            if (offset < 0 || base > view.limit()) {
                return failInitFont(info);
            }
            view.position(base);
            ByteBuffer bytes = view.slice();
            int start = offset;
            if (start < 0 || start > bytes.limit()) {
                return failInitFont(info);
            }
            if (!validTTFHeader(bytes, start)) {
                return failInitFont(info);
            }

            int head = findTable(bytes, tag("head"), start);
            int hhea = findTable(bytes, tag("hhea"), start);
            int cmap = findTable(bytes, tag("cmap"), start);
            int hmtx = findTable(bytes, tag("hmtx"), start);
            int hmtxLength = findTableLength(bytes, tag("hmtx"), start);
            int maxp = findTable(bytes, tag("maxp"), start);
            int loca = findTable(bytes, tag("loca"), start);
            int locaLength = findTableLength(bytes, tag("loca"), start);
            int glyf = findTable(bytes, tag("glyf"), start);
            int glyfLength = findTableLength(bytes, tag("glyf"), start);
            int cff = findTable(bytes, tag("CFF "), start);
            int cffLength = findTableLength(bytes, tag("CFF "), start);
            int os2 = findTable(bytes, tag("OS/2"), start);
            int kern = findTable(bytes, tag("kern"), start);
            int gpos = findTable(bytes, tag("GPOS"), start);
            int vhea = findTable(bytes, tag("vhea"), start);

            if (head == 0 || hhea == 0 || cmap == 0 || hmtx == 0) {
                return failInitFont(info);
            }
            boolean hasGlyf = glyf != 0;
            if (hasGlyf && loca == 0) {
                return failInitFont(info);
            }
            if (hasGlyf && (locaLength <= 0 || glyfLength <= 0)) {
                return failInitFont(info);
            }
            if (!canRead(bytes, head, 52) || !canRead(bytes, hhea, 36) || (maxp != 0 && !canRead(bytes, maxp, 6)) || hmtxLength < 4) {
                return failInitFont(info);
            }

            int vheaMetrics = checkedOffset(vhea, 4);
            if (vhea > 0 && canRead(bytes, vheaMetrics, 6)) {
                int vAscent = readShort(bytes, vheaMetrics);
                int vDescent = readShort(bytes, vheaMetrics + 2);
                int vLineGap = readShort(bytes, vheaMetrics + 4);
                info.vAscent = vAscent;
                info.vDescent = vDescent;
                info.vLineGap = vLineGap;
            } else {
                info.vAscent = 0;
                info.vDescent = 0;
                info.vLineGap = 0;
            }

            int unitsPerEm = readUShort(bytes, head + 18);
            int ascent = readShort(bytes, hhea + 4);
            int descent = readShort(bytes, hhea + 6);
            int lineGap = readShort(bytes, hhea + 8);
            int numHMetrics = readUShort(bytes, hhea + 34);
            int numGlyphs = maxp != 0 ? readUShort(bytes, maxp + 4) : 0xffff;
            int indexToLocFormat = readShort(bytes, head + 50);

            if (unitsPerEm <= 0 || numHMetrics <= 0 || (hasGlyf && (indexToLocFormat < 0 || indexToLocFormat > 1))) {
                return failInitFont(info);
            }
            if ((long) numHMetrics * 4L > hmtxLength) {
                return failInitFont(info);
            }

            if (!hasGlyf) {
                if (cff == 0 || !initCffFont(info, bytes, cff, cffLength)) {
                    return failInitFont(info);
                }
                info.cffCharstringCount = cffIndexCount(info.charstrings);
            }

            if (!selectCmapOffsets(bytes, cmap, info)) {
                return failInitFont(info);
            }

            info.data = bytes;
            info.headOffset = head;
            info.hheaOffset = hhea;
            info.cmapOffset = cmap;
            info.hmtxOffset = hmtx;
            info.hmtxLength = hmtxLength;
            info.locaOffset = loca;
            info.locaLength = locaLength;
            info.glyfOffset = glyf;
            info.glyfLength = glyfLength;
            info.maxpOffset = maxp;
            info.os2Offset = os2;
            info.kernOffset = kern;
            info.gposOffset = gpos;
            info.unitsPerEm = unitsPerEm;
            info.indexToLocFormat = indexToLocFormat;
            info.ascent = ascent;
            info.descent = descent;
            info.lineGap = lineGap;
            info.numHMetrics = numHMetrics;
            info.numGlyphs = numGlyphs;
            info.fontstart = start;
            return 1;
        } catch (RuntimeException e) {
            return failInitFont(info);
        }
    }

    public static int stbtt_InitFont(StbttFontInfo info, ByteBuffer data) {
        return stbtt_InitFont(info, data, 0);
    }

    /**
     * @deprecated Prefer {@link #stbtt_InitFont(StbttFontInfo, ByteBuffer, int)} for
     * a ByteBuffer-only API.
     */
    @Deprecated
    public static int stbtt_InitFont(StbttFontInfo info, byte[] data, int offset) {
        return stbtt_InitFont(info, data == null ? null : ByteBuffer.wrap(data), offset);
    }

    /**
     * @deprecated Prefer {@link #stbtt_InitFont(StbttFontInfo, ByteBuffer, int)} for
     * a ByteBuffer-only API.
     */
    @Deprecated
    public static int stbtt_InitFont(StbttFontInfo info, byte[] data, int offset, int ignored) {
        return stbtt_InitFont(info, data, offset);
    }

    /** Equivalent to stbtt_GetFontVMetrics */
    public static void stbtt_GetFontVMetrics(StbttFontInfo info, AtomicInteger ascent, AtomicInteger descent, AtomicInteger lineGap) {
        if (info == null || !info.isInitialized()) {
            if (ascent != null) ascent.set(0);
            if (descent != null) descent.set(0);
            if (lineGap != null) lineGap.set(0);
            return;
        }
        if (ascent != null) ascent.set(info.ascent);
        if (descent != null) descent.set(info.descent);
        if (lineGap != null) lineGap.set(info.lineGap);
    }

    /** Equivalent to stbtt_ScaleForPixelHeight */
    public static float stbtt_ScaleForPixelHeight(StbttFontInfo info, float pixels) {
        if (info == null || !info.isInitialized()) {
            return 0f;
        }
        int base = info.ascent - info.descent;
        if (base == 0) {
            return 0f;
        }
        return pixels / base;
    }

    /** Equivalent to stbtt_ScaleForMappingEmToPixels */
    public static float stbtt_ScaleForMappingEmToPixels(StbttFontInfo info, float pixelsPerEm) {
        if (info == null || !info.isInitialized() || info.unitsPerEm <= 0) {
            return 0f;
        }
        return pixelsPerEm / (float) info.unitsPerEm;
    }

    public static int stbtt_FindGlyphIndex(StbttFontInfo info, int codepoint) {
        if (info == null || !info.isInitialized()) {
            return 0;
        }

        int chosenOffset = codepoint > 0xFFFF && info.indexMapOffsetFull >= 0 ? info.indexMapOffsetFull : info.indexMapOffset;
        if (chosenOffset < 0) {
            return 0;
        }

        long subLong = (long) info.cmapOffset + chosenOffset;
        if (subLong > Integer.MAX_VALUE || !canRead(info.data, (int) subLong, 2)) {
            return 0;
        }
        int sub = (int) subLong;
        int format = readUShort(info.data, sub);

        if (format == 0) {
            return parseCmapFormat0(info, sub, codepoint);
        }
        if (format == 4) {
            return parseCmapFormat4(info, sub, codepoint);
        }
        if (format == 6) {
            return parseCmapFormat6(info, sub, codepoint);
        }
        if (format == 12 || format == 13) {
            return parseCmapFormat12(info, sub, codepoint, format == 12);
        }
        return 0;
    }

    private static int parseCmapFormat0(StbttFontInfo info, int sub, int cp) {
        if (!canRead(info.data, sub, 6)) {
            return 0;
        }
        int len = readUShort(info.data, sub + 2);
        if (cp < 0 || cp > 255 || len < 262 || !canRead(info.data, sub, 262)) {
            return 0;
        }
        return readByte(info.data, sub + 6 + cp);
    }

    private static int parseCmapFormat6(StbttFontInfo info, int sub, int cp) {
        if (!canRead(info.data, sub, 10)) {
            return 0;
        }
        int first = readUShort(info.data, sub + 6);
        int count = readUShort(info.data, sub + 8);
        long end = (long) first + count;
        long glyphOffset = (long) sub + 10L + (long) (cp - first) * 2L;
        if (cp < first || (long) cp >= end || glyphOffset > Integer.MAX_VALUE || !canRead(info.data, (int) glyphOffset, 2)) {
            return 0;
        }
        return readUShort(info.data, (int) glyphOffset);
    }

    private static int parseCmapFormat4(StbttFontInfo info, int sub, int cp) {
        if (cp < 0 || cp > 0xFFFF || !canRead(info.data, sub, 16)) {
            return 0;
        }
        int length = readUShort(info.data, sub + 2);
        int segCountX2 = readUShort(info.data, sub + 6);
        int segCount = segCountX2 / 2;
        if ((segCountX2 & 1) != 0 || segCount <= 0) {
            return 0;
        }

        long endOffsetLong = (long) sub + 14L;
        long startOffsetLong = endOffsetLong + (long) segCount * 2L + 2L;
        long deltaOffsetLong = startOffsetLong + (long) segCount * 2L;
        long rangeOffsetLong = deltaOffsetLong + (long) segCount * 2L;
        if (rangeOffsetLong > Integer.MAX_VALUE) {
            return 0;
        }
        int endOffset = (int) endOffsetLong;
        int startOffset = (int) startOffsetLong;
        int deltaOffset = (int) deltaOffsetLong;
        int rangeOffset = (int) rangeOffsetLong;
        long subEnd = (long) sub + length;
        if (length <= 0 || subEnd > info.data.limit()
                || !canRead(info.data, endOffset, segCount * 2)
                || !canRead(info.data, startOffset, segCount * 2)
                || !canRead(info.data, deltaOffset, segCount * 2)
                || !canRead(info.data, rangeOffset, segCount * 2)) {
            return 0;
        }

        for (int i = 0; i < segCount; i++) {
            int end = readUShort(info.data, endOffset + i * 2);
            if (cp > end) {
                continue;
            }
            int start = readUShort(info.data, startOffset + i * 2);
            if (cp < start) {
                return 0;
            }
            int delta = readShort(info.data, deltaOffset + i * 2);
            int range = readUShort(info.data, rangeOffset + i * 2);
            if (range == 0) {
                return (cp + delta) & 0xFFFF;
            }

            long glyphIndexOffsetLong = (long) rangeOffset + (long) i * 2L + range + (long) (cp - start) * 2L;
            if (glyphIndexOffsetLong < sub || glyphIndexOffsetLong > subEnd - 2L
                    || glyphIndexOffsetLong > Integer.MAX_VALUE
                    || !canRead(info.data, (int) glyphIndexOffsetLong, 2)) {
                return 0;
            }
            int glyph = readUShort(info.data, (int) glyphIndexOffsetLong);
            if (glyph == 0) {
                return 0;
            }
            return (glyph + delta) & 0xFFFF;
        }

        return 0;
    }

    private static int parseCmapFormat12(StbttFontInfo info, int sub, int cp, boolean continuous) {
        if (cp < 0 || !canRead(info.data, sub, 16)) {
            return 0;
        }
        long groupCountLong = readULong(info.data, sub + 12);
        if (groupCountLong > Integer.MAX_VALUE || groupCountLong * 12L > Integer.MAX_VALUE) {
            return 0;
        }
        int groupCount = (int) groupCountLong;
        long groupBaseLong = (long) sub + 16L;
        long groupBytes = groupCountLong * 12L;
        if (groupBaseLong > Integer.MAX_VALUE || groupBytes > Integer.MAX_VALUE
                || !canRead(info.data, (int) groupBaseLong, (int) groupBytes)) {
            return 0;
        }
        int groupBase = (int) groupBaseLong;
        int lo = 0;
        int hi = groupCount;

        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            int group = groupBase + mid * 12;
            long start = readULong(info.data, group);
            long end = readULong(info.data, group + 4);
            if ((long) cp < start) {
                hi = mid;
            } else if ((long) cp > end) {
                lo = mid + 1;
            } else {
                long startGlyph = readULong(info.data, group + 8);
                if (continuous) {
                    long glyph = startGlyph + (long) cp - start;
                    return glyph > Integer.MAX_VALUE ? 0 : (int) glyph;
                }
                return startGlyph > Integer.MAX_VALUE ? 0 : (int) startGlyph;
            }
        }
        return 0;
    }

    public static int stbtt_GetCodepointHMetrics(StbttFontInfo info, int codepoint, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        return stbtt_GetGlyphHMetrics(info, stbtt_FindGlyphIndex(info, codepoint), advanceWidth, leftSideBearing);
    }

    public static GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, float scaleX, float scaleY, int codepoint,
                                                AtomicInteger width, AtomicInteger height,
                                                AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, 0f, 0f, codepoint, width, height, xoff, yoff, null);
    }

    public static GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, float scaleX, float scaleY, int codepoint,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                IntFunction<ByteBuffer> allocator) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, 0f, 0f, codepoint, width, height, xoff, yoff, allocator);
    }

    public static GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                int shiftX, int shiftY, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, (float) shiftX, (float) shiftY, codepoint, width, height, xoff, yoff, null);
    }

    public static GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                float shiftX, float shiftY, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, null);
    }

    public static GlyphBitmap stbtt_GetCodepointBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                         int codepoint, AtomicInteger width, AtomicInteger height,
                                                         AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, null);
    }

    /**
     * Allocator-aware variant of {@link #stbtt_GetCodepointBitmapSubpixel} using the
     * provided output allocator.
     */
    public static GlyphBitmap stbtt_GetCodepointBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                         int codepoint, AtomicInteger width, AtomicInteger height,
                                                         AtomicInteger xoff, AtomicInteger yoff, IntFunction<ByteBuffer> allocator) {
        return renderGlyphBitmapForCodepoint(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, allocator);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, float scaleX, float scaleY, int glyph,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForGlyph(info, scaleX, scaleY, 0f, 0f, glyph, width, height, xoff, yoff, null);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, float scaleX, float scaleY, int glyph,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                            IntFunction<ByteBuffer> allocator) {
        return renderGlyphBitmapForGlyph(info, scaleX, scaleY, 0f, 0f, glyph, width, height, xoff, yoff, allocator);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                     int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return renderGlyphBitmapForGlyph(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff, null);
    }

    /**
     * Allocator-aware variant of {@link #stbtt_GetGlyphBitmapSubpixel} using the
     * provided output allocator.
     */
    public static GlyphBitmap stbtt_GetGlyphBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                     int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                     IntFunction<ByteBuffer> allocator) {
        return renderGlyphBitmapForGlyph(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff, allocator);
    }

    public static void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                float scaleX, float scaleY, int codepoint) {
        stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, 0f, 0f, codepoint);
    }

    public static void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                float scaleX, float scaleY, int codepoint, StbttRasterWorkspace workspace) {
        stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, 0f, 0f,
                codepoint, workspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeCodepointBitmap(StbttFontInfo, ByteBuffer, int, int, int, float, float, int)}.
     */
    @Deprecated
    public static void stbtt_MakeCodepointBitmap(StbttFontInfo info, byte[] output, int outWidth, int outHeight, int outStride,
                                                float scaleX, float scaleY, int codepoint) {
        stbtt_MakeCodepointBitmap(info, output == null ? null : ByteBuffer.wrap(output), outWidth, outHeight, outStride, scaleX, scaleY, codepoint);
    }

    public static void stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                        float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY,
                codepoint, null);
    }

    public static void stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                        float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                                        StbttRasterWorkspace workspace) {
        int stride = outStride <= 0 ? outWidth : outStride;
        int glyph = stbtt_FindGlyphIndex(info, codepoint);
        ByteBuffer target = writableSlice(output);
        if (target == null || outWidth <= 0 || outHeight <= 0 || glyph < 0) {
            return;
        }
        renderGlyphBitmapForGlyphToOutput(info, scaleX, scaleY, shiftX, shiftY, glyph, null, null, null, null, target,
                outWidth, outHeight, stride, workspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo, ByteBuffer, int, int, int, float, float, float, float, int)}.
     */
    @Deprecated
    public static void stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo info, byte[] output, int outWidth, int outHeight, int outStride,
                                                        float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        if (output == null) {
            return;
        }
        stbtt_MakeCodepointBitmapSubpixel(info, ByteBuffer.wrap(output), outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, codepoint);
    }

    public static void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                            float scaleX, float scaleY, int glyph) {
        stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, 0f, 0f, glyph);
    }

    public static void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                            float scaleX, float scaleY, int glyph, StbttRasterWorkspace workspace) {
        stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, 0f, 0f, glyph,
                workspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeGlyphBitmap(StbttFontInfo, ByteBuffer, int, int, int, float, float, int)}.
     */
    @Deprecated
    public static void stbtt_MakeGlyphBitmap(StbttFontInfo info, byte[] output, int outWidth, int outHeight, int outStride,
                                            float scaleX, float scaleY, int glyph) {
        stbtt_MakeGlyphBitmap(info, output == null ? null : ByteBuffer.wrap(output), outWidth, outHeight, outStride, scaleX, scaleY, glyph);
    }

    public static void stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY,
                glyph, null);
    }

    public static void stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY, int glyph,
                                                    StbttRasterWorkspace workspace) {
        int stride = outStride <= 0 ? outWidth : outStride;
        ByteBuffer target = writableSlice(output);
        if (target == null || outWidth <= 0 || outHeight <= 0 || glyph < 0) {
            return;
        }
        renderGlyphBitmapForGlyphToOutput(info, scaleX, scaleY, shiftX, shiftY, glyph, null, null, null, null, target,
                outWidth, outHeight, stride, workspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo, ByteBuffer, int, int, int, float, float, float, float, int)}.
     */
    @Deprecated
    public static void stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo info, byte[] output, int outWidth, int outHeight, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        if (output == null) {
            return;
        }
        stbtt_MakeGlyphBitmapSubpixel(info, ByteBuffer.wrap(output), outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, glyph);
    }

    public static int stbtt_MakeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                     float scaleX, float scaleY, float shiftX, float shiftY,
                                                     GlyphVertex[] vertices, int numVertices, int xoff, int yoff) {
        return stbtt_MakeGlyphBitmapWithShape(output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY,
                vertices, numVertices, xoff, yoff, null);
    }

    public static int stbtt_MakeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                     float scaleX, float scaleY, float shiftX, float shiftY,
                                                     GlyphVertex[] vertices, int numVertices, int xoff, int yoff,
                                                     StbttRasterWorkspace workspace) {
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            scaleY = scaleX;
        }
        int stride = outStride <= 0 ? outWidth : outStride;
        ByteBuffer target = writableSlice(output);
        if (target == null || outWidth <= 0 || outHeight <= 0 || stride < outWidth
                || scaleX == 0f || scaleY == 0f || !Float.isFinite(scaleX) || !Float.isFinite(scaleY)
                || !Float.isFinite(shiftX) || !Float.isFinite(shiftY)
                || vertices == null || numVertices <= 0 || numVertices > vertices.length) {
            return 0;
        }
        long required = (long) (outHeight - 1) * stride + outWidth;
        if (required < 0 || required > target.limit()) {
            return 0;
        }
        GlyphBitmap bitmap = rasterizeGlyphFromVerticesToOutput(vertices, numVertices, scaleX, scaleY, shiftX, shiftY, target,
                outWidth, outHeight, stride, 0.35f, xoff, yoff, workspace);
        return bitmap == EMPTY_BITMAP ? 0 : 1;
    }

    public static int stbtt_MakeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                                           float scaleX, float scaleY, float shiftX, float shiftY,
                                                           GlyphVertex[] vertices, int numVertices,
                                                           int boxX0, int boxY0, int boxX1, int boxY1) {
        return stbtt_MakeGlyphBitmapWithShapeAndBox(output, outStride, scaleX, scaleY, shiftX, shiftY,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, null);
    }

    public static int stbtt_MakeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                                           float scaleX, float scaleY, float shiftX, float shiftY,
                                                           GlyphVertex[] vertices, int numVertices,
                                                           int boxX0, int boxY0, int boxX1, int boxY1,
                                                           StbttRasterWorkspace workspace) {
        long wLong = (long) boxX1 - boxX0;
        long hLong = (long) boxY1 - boxY0;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE) {
            return 0;
        }
        return stbtt_MakeGlyphBitmapWithShape(output, (int) wLong, (int) hLong, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, boxX0, boxY0, workspace);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                             GlyphVertex[] vertices, int numVertices,
                                                             int boxX0, int boxY0, int boxX1, int boxY1) {
        return stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, 0, null);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                             GlyphVertex[] vertices, int numVertices,
                                                             int boxX0, int boxY0, int boxX1, int boxY1,
                                                             IntFunction<ByteBuffer> allocator) {
        return stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, 0, allocator);
    }

    public static GlyphBitmap stbtt_GetGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                             GlyphVertex[] vertices, int numVertices,
                                                             int boxX0, int boxY0, int boxX1, int boxY1,
                                                             int strideInBytes, IntFunction<ByteBuffer> allocator) {
        int size = stbtt_GetBitmapByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes);
        if (size <= 0) {
            return EMPTY_BITMAP;
        }
        int width = boxX1 - boxX0;
        int height = boxY1 - boxY0;
        int stride = strideInBytes <= 0 ? width : strideInBytes;
        ByteBuffer output = allocateBytes(size, allocator);
        if (output == null || output.capacity() < size) {
            return EMPTY_BITMAP;
        }
        int ok = stbtt_MakeGlyphBitmapWithShapeAndBox(output, stride, scaleX, scaleY, shiftX, shiftY,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1);
        return ok == 0 ? EMPTY_BITMAP : new GlyphBitmap(width, height, boxX0, boxY0, stride, output);
    }

    private static GlyphBitmap renderGlyphBitmapForCodepoint(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                      int codepoint, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff, IntFunction<ByteBuffer> allocator) {
        return renderGlyphBitmapForGlyph(info, scaleX, scaleY, shiftX, shiftY, stbtt_FindGlyphIndex(info, codepoint), width, height, xoff, yoff, allocator);
    }

    private static GlyphBitmap renderGlyphBitmapForGlyph(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                 int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff, IntFunction<ByteBuffer> allocator) {
        if (info == null || !info.isInitialized()) {
            return emptyBitmap(width, height, xoff, yoff);
        }
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            if (scaleX == 0f) {
                return emptyBitmap(width, height, xoff, yoff);
            }
            scaleY = scaleX;
        }
        if (glyph < 0 || scaleX == 0f || scaleY == 0f) {
            return emptyBitmap(width, height, xoff, yoff);
        }

        AtomicInteger ix0 = xoff != null ? xoff : new AtomicInteger();
        AtomicInteger iy0 = yoff != null ? yoff : new AtomicInteger();
        AtomicInteger ix1 = width != null ? width : new AtomicInteger();
        AtomicInteger iy1 = height != null ? height : new AtomicInteger();
        stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, ix0, iy0, ix1, iy1);
        int boxX0 = ix0.get();
        int boxY0 = iy0.get();
        int boxW = ix1.get() - boxX0;
        int boxH = iy1.get() - boxY0;
        if (width != null) {
            width.set(boxW);
        }
        if (height != null) {
            height.set(boxH);
        }
        if (xoff != null) {
            xoff.set(boxX0);
        }
        if (yoff != null) {
            yoff.set(boxY0);
        }
        if (boxW <= 0 || boxH <= 0) {
            return new GlyphBitmap(boxW, boxH, boxX0, boxY0, (ByteBuffer) null);
        }
        long bitmapSize = (long) boxW * boxH;
        if (bitmapSize > Integer.MAX_VALUE) {
            return EMPTY_BITMAP;
        }
        ByteBuffer output = allocateBytes((int) bitmapSize, allocator);
        if (output == null || output.capacity() < bitmapSize) {
            return EMPTY_BITMAP;
        }
        GlyphVertex[] vertices = stbtt_GetGlyphShape(info, glyph);
        if (vertices == null || vertices.length == 0) {
            return new GlyphBitmap(boxW, boxH, boxX0, boxY0, output);
        }
        int nVerts = vertices.length;
        rasterizeGlyphFromVerticesToOutput(vertices, nVerts, scaleX, scaleY, shiftX, shiftY, output, boxW, boxH, boxW,
                0.35f, boxX0, boxY0);
        return new GlyphBitmap(boxW, boxH, boxX0, boxY0, output);
    }

    private static GlyphBitmap renderGlyphBitmapForGlyphToOutput(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                         int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                         ByteBuffer output, int outWidth, int outHeight, int outStride) {
        return renderGlyphBitmapForGlyphToOutput(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff,
                output, outWidth, outHeight, outStride, null);
    }

    private static GlyphBitmap renderGlyphBitmapForGlyphToOutput(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                         int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                         ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                         StbttRasterWorkspace workspace) {
        if (info == null || !info.isInitialized()) {
            return emptyBitmap(width, height, xoff, yoff);
        }
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            if (scaleX == 0f) {
                return emptyBitmap(width, height, xoff, yoff);
            }
            scaleY = scaleX;
        }
        if (glyph < 0 || scaleX == 0f || scaleY == 0f || output == null || output.isReadOnly() || outWidth <= 0 || outHeight <= 0) {
            return emptyBitmap(width, height, xoff, yoff);
        }

        GlyphVertex[] vertices = stbtt_GetGlyphShape(info, glyph);
        if (vertices == null || vertices.length == 0) {
            return emptyBitmap(width, height, xoff, yoff);
        }
        int nVerts = vertices.length;

        AtomicInteger ix0 = xoff != null ? xoff : new AtomicInteger();
        AtomicInteger iy0 = yoff != null ? yoff : new AtomicInteger();
        stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, ix0, iy0, null, null);
        GlyphBitmap bmp = rasterizeGlyphFromVerticesToOutput(vertices, nVerts, scaleX, scaleY, shiftX, shiftY, output, outWidth, outHeight, outStride,
                0.35f, ix0.get(), iy0.get(), workspace);
        if (width != null) {
            width.set(outWidth);
        }
        if (height != null) {
            height.set(outHeight);
        }
        if (xoff != null) {
            xoff.set(ix0.get());
        }
        if (yoff != null) {
            yoff.set(iy0.get());
        }
        return bmp;
    }

    private static void sortScanIntersections(float[] scanX, int[] scanDir, int count) {
        for (int i = 1; i < count; i++) {
            float x = scanX[i];
            int dir = scanDir[i];
            int j = i - 1;
            while (j >= 0 && scanX[j] > x) {
                scanX[j + 1] = scanX[j];
                scanDir[j + 1] = scanDir[j];
                j--;
            }
            scanX[j + 1] = x;
            scanDir[j + 1] = dir;
        }
    }

    private static int curveStepCount(float x0, float y0, float x1, float y1, float flatnessInPixels) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        if (flatnessInPixels > 0f) {
            return Math.max(1, (int) Math.ceil(len / Math.max(0.01f, flatnessInPixels)));
        }
        return Math.max(8, (int) Math.ceil(len / 2.0f));
    }

    public static int stbtt_GetRasterWorkspaceEdgeCapacity(GlyphVertex[] vertices, int numVertices,
                                                           float scaleX, float scaleY, float flatnessInPixels) {
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            scaleY = scaleX;
        }
        if (vertices == null || numVertices <= 0 || numVertices > vertices.length
                || scaleX == 0f || scaleY == 0f || !Float.isFinite(scaleX) || !Float.isFinite(scaleY)
                || !Float.isFinite(flatnessInPixels)) {
            return 0;
        }

        long edgeCount = 0;
        long initialCapacity = Math.max(16L, (long) numVertices * 4L);
        boolean hasPen = false;
        float penX = 0f;
        float penY = 0f;
        for (int i = 0; i < numVertices; i++) {
            GlyphVertex v = vertices[i];
            if (v == null) {
                continue;
            }
            float sx = v.x * scaleX;
            float sy = -v.y * scaleY;
            if (v.type == GlyphVertex.STBTT_vmove) {
                penX = sx;
                penY = sy;
                hasPen = true;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vline) {
                edgeCount++;
                penX = sx;
                penY = sy;
            } else if (hasPen && (v.type == GlyphVertex.STBTT_vcurve || v.type == GlyphVertex.STBTT_vcubic)) {
                edgeCount += curveStepCount(penX, penY, sx, sy, flatnessInPixels);
                penX = sx;
                penY = sy;
            }
            if (edgeCount > Integer.MAX_VALUE || initialCapacity > Integer.MAX_VALUE) {
                return 0;
            }
        }
        long capacity = Math.max(initialCapacity, edgeCount);
        return capacity <= 0 || capacity > Integer.MAX_VALUE ? 0 : (int) capacity;
    }

    public static int stbtt_GetRasterWorkspaceScanCapacity(GlyphVertex[] vertices, int numVertices,
                                                           float scaleX, float scaleY, float flatnessInPixels) {
        int edgeCapacity = stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
        return edgeCapacity <= 0 ? 0 : Math.max(1, edgeCapacity);
    }

    public static int stbtt_GetRasterWorkspaceRowCoverageCapacity(int outWidth) {
        return outWidth <= 0 ? 0 : outWidth;
    }

    public static int stbtt_GetRasterWorkspaceCapacities(GlyphVertex[] vertices, int numVertices,
                                                         float scaleX, float scaleY, float flatnessInPixels, int outWidth,
                                                         AtomicInteger edgeCapacity, AtomicInteger scanCapacity, AtomicInteger rowCoverageCapacity) {
        int edge = stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
        int scan = edge <= 0 ? 0 : Math.max(1, edge);
        int row = stbtt_GetRasterWorkspaceRowCoverageCapacity(outWidth);
        if (edge <= 0 || scan <= 0 || row <= 0) {
            if (edgeCapacity != null) edgeCapacity.set(0);
            if (scanCapacity != null) scanCapacity.set(0);
            if (rowCoverageCapacity != null) rowCoverageCapacity.set(0);
            return 0;
        }
        if (edgeCapacity != null) edgeCapacity.set(edge);
        if (scanCapacity != null) scanCapacity.set(scan);
        if (rowCoverageCapacity != null) rowCoverageCapacity.set(row);
        return 1;
    }

    public static int stbtt_GetRasterWorkspaceCapacitiesForBox(GlyphVertex[] vertices, int numVertices,
                                                               float scaleX, float scaleY, float flatnessInPixels,
                                                               int boxX0, int boxX1,
                                                               AtomicInteger edgeCapacity, AtomicInteger scanCapacity,
                                                               AtomicInteger rowCoverageCapacity) {
        long width = (long) boxX1 - boxX0;
        if (width <= 0 || width > Integer.MAX_VALUE) {
            if (edgeCapacity != null) edgeCapacity.set(0);
            if (scanCapacity != null) scanCapacity.set(0);
            if (rowCoverageCapacity != null) rowCoverageCapacity.set(0);
            return 0;
        }
        return stbtt_GetRasterWorkspaceCapacities(vertices, numVertices, scaleX, scaleY, flatnessInPixels,
                (int) width, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public static int stbtt_RasterWorkspaceCapacitiesValid(GlyphVertex[] vertices, int numVertices,
                                                           float scaleX, float scaleY, float flatnessInPixels,
                                                           int outWidth) {
        return outWidth > 0
                && stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels) > 0 ? 1 : 0;
    }

    public static int stbtt_RasterWorkspaceCapacitiesValidForBox(GlyphVertex[] vertices, int numVertices,
                                                                 float scaleX, float scaleY, float flatnessInPixels,
                                                                 int boxX0, int boxX1) {
        long width = (long) boxX1 - boxX0;
        return width > 0 && width <= Integer.MAX_VALUE
                && stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels) > 0 ? 1 : 0;
    }

    public static int stbtt_RasterWorkspaceFits(StbttRasterWorkspace workspace, int edgeCapacity,
                                                int scanCapacity, int rowCoverageCapacity) {
        if (workspace == null || edgeCapacity <= 0 || scanCapacity <= 0 || rowCoverageCapacity <= 0) {
            return 0;
        }
        return workspace.edgeCapacity() >= edgeCapacity
                && workspace.scanCapacity() >= scanCapacity
                && workspace.rowCoverageCapacity() >= rowCoverageCapacity ? 1 : 0;
    }

    private static int rasterWorkspaceArraysFit(float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                int edgeCapacity, int scanCapacity, int rowCoverageCapacity) {
        return edgeX0 != null && edgeX0.length >= edgeCapacity
                && edgeY0 != null && edgeY0.length >= edgeCapacity
                && edgeX1 != null && edgeX1.length >= edgeCapacity
                && edgeY1 != null && edgeY1.length >= edgeCapacity
                && edgeDir != null && edgeDir.length >= edgeCapacity
                && scanX != null && scanX.length >= scanCapacity
                && scanDir != null && scanDir.length >= scanCapacity
                && rowCoverage != null && rowCoverage.length >= rowCoverageCapacity ? 1 : 0;
    }

    public static int stbtt_RasterWorkspaceFits(StbttRasterWorkspace workspace, GlyphVertex[] vertices, int numVertices,
                                                float scaleX, float scaleY, float flatnessInPixels, int outWidth) {
        int edgeCapacity = stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
        int scanCapacity = edgeCapacity <= 0 ? 0 : Math.max(1, edgeCapacity);
        int rowCoverageCapacity = stbtt_GetRasterWorkspaceRowCoverageCapacity(outWidth);
        return stbtt_RasterWorkspaceFits(workspace, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public static int stbtt_RasterWorkspaceFitsForBox(StbttRasterWorkspace workspace,
                                                      GlyphVertex[] vertices, int numVertices,
                                                      float scaleX, float scaleY, float flatnessInPixels,
                                                      int boxX0, int boxX1) {
        long width = (long) boxX1 - boxX0;
        if (width <= 0 || width > Integer.MAX_VALUE) {
            return 0;
        }
        int edgeCapacity = stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
        int scanCapacity = edgeCapacity <= 0 ? 0 : Math.max(1, edgeCapacity);
        int rowCoverageCapacity = (int) width;
        return stbtt_RasterWorkspaceFits(workspace, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public static int stbtt_InitRasterWorkspace(StbttRasterWorkspace workspace,
                                                float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1, int[] edgeDir,
                                                float[] scanX, int[] scanDir, float[] rowCoverage) {
        if (workspace == null) {
            return 0;
        }
        workspace.set(edgeX0, edgeY0, edgeX1, edgeY1, edgeDir, scanX, scanDir, rowCoverage);
        return 1;
    }

    public static int stbtt_InitRasterWorkspaceChecked(StbttRasterWorkspace workspace,
                                                       float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                       int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                       int edgeCapacity, int scanCapacity, int rowCoverageCapacity) {
        if (workspace == null) {
            return 0;
        }
        if (edgeCapacity <= 0 || scanCapacity <= 0 || rowCoverageCapacity <= 0
                || rasterWorkspaceArraysFit(edgeX0, edgeY0, edgeX1, edgeY1, edgeDir, scanX, scanDir, rowCoverage,
                edgeCapacity, scanCapacity, rowCoverageCapacity) == 0) {
            return 0;
        }
        return stbtt_InitRasterWorkspace(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir, scanX, scanDir, rowCoverage);
    }

    public static int stbtt_InitRasterWorkspaceCheckedForBox(StbttRasterWorkspace workspace,
                                                             float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                             int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                             GlyphVertex[] vertices, int numVertices,
                                                             float scaleX, float scaleY, float flatnessInPixels,
                                                             int boxX0, int boxX1) {
        long width = (long) boxX1 - boxX0;
        if (width <= 0 || width > Integer.MAX_VALUE) {
            return 0;
        }
        int edgeCapacity = stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
        int scanCapacity = edgeCapacity <= 0 ? 0 : Math.max(1, edgeCapacity);
        return stbtt_InitRasterWorkspaceChecked(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir,
                scanX, scanDir, rowCoverage, edgeCapacity, scanCapacity, (int) width);
    }

    public static void stbtt_ResetRasterWorkspace(StbttRasterWorkspace workspace) {
        if (workspace == null) {
            return;
        }
        workspace.reset();
    }

    private static GlyphBitmap rasterizeGlyphFromVerticesToOutput(GlyphVertex[] vertices, int nVerts, float scaleX, float scaleY, float shiftX, float shiftY,
                                                           ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                           float flatnessInPixels, int outputXOff, int outputYOff) {
        return rasterizeGlyphFromVerticesToOutput(vertices, nVerts, scaleX, scaleY, shiftX, shiftY, output, outWidth, outHeight,
                outStride, flatnessInPixels, outputXOff, outputYOff, null);
    }

    private static GlyphBitmap rasterizeGlyphFromVerticesToOutput(GlyphVertex[] vertices, int nVerts, float scaleX, float scaleY, float shiftX, float shiftY,
                                                           ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                           float flatnessInPixels, int outputXOff, int outputYOff,
                                                           StbttRasterWorkspace workspace) {
        if (vertices == null || nVerts <= 0 || scaleX == 0f || scaleY == 0f || output == null || output.isReadOnly()
                || outWidth <= 0 || outHeight <= 0) {
            return EMPTY_BITMAP;
        }

        int stride = Math.max(outStride, outWidth);
        long required = (long) (outHeight - 1) * stride + outWidth;
        if (stride <= 0 || required < 0 || required > output.limit()) {
            return EMPTY_BITMAP;
        }

        float scale = scaleX > scaleY ? scaleY : scaleX;
        if (scale == 0f) {
            return EMPTY_BITMAP;
        }
        RasterPointData pointData = flattenCurves(vertices, nVerts, flatnessInPixels / scale);
        if (pointData == null || pointData.contourCount == 0 || pointData.pointCount == 0) {
            return EMPTY_BITMAP;
        }

        int edgeCapacity = Math.max(1, pointData.pointCount + 1);
        boolean callerWorkspace = workspace != null;
        float[] edgeX0 = callerWorkspace ? workspace.edgeX0 : new float[edgeCapacity];
        float[] edgeY0 = callerWorkspace ? workspace.edgeY0 : new float[edgeCapacity];
        float[] edgeX1 = callerWorkspace ? workspace.edgeX1 : new float[edgeCapacity];
        float[] edgeY1 = callerWorkspace ? workspace.edgeY1 : new float[edgeCapacity];
        int[] edgeDir = callerWorkspace ? workspace.edgeDir : new int[edgeCapacity];
        if (edgeX0 == null || edgeY0 == null || edgeX1 == null || edgeY1 == null || edgeDir == null
                || edgeX0.length < edgeCapacity || edgeY0.length < edgeCapacity || edgeX1.length < edgeCapacity
                || edgeY1.length < edgeCapacity || edgeDir.length < edgeCapacity) {
            return EMPTY_BITMAP;
        }

        int edgeCount = 0;
        int pointBase = 0;
        for (int contour = 0; contour < pointData.contourCount; contour++) {
            int count = pointData.contourLengths[contour];
            int previous = count - 1;
            for (int k = 0; k < count; previous = k++) {
                int a = k;
                int b = previous;
                float py = pointData.y[pointBase + previous];
                float ky = pointData.y[pointBase + k];
                if (py == ky) {
                    continue;
                }
                int invert = 0;
                if (py > ky) {
                    invert = 1;
                    a = previous;
                    b = k;
                }
                edgeX0[edgeCount] = pointData.x[pointBase + a] * scaleX + shiftX;
                edgeY0[edgeCount] = -pointData.y[pointBase + a] * scaleY + shiftY;
                edgeX1[edgeCount] = pointData.x[pointBase + b] * scaleX + shiftX;
                edgeY1[edgeCount] = -pointData.y[pointBase + b] * scaleY + shiftY;
                edgeDir[edgeCount] = invert;
                edgeCount++;
            }
            pointBase += count;
        }

        if (edgeCount == 0) {
            clearBitmap(output, outWidth, outHeight, stride);
            return new GlyphBitmap(outWidth, outHeight, outputXOff, outputYOff, stride, output);
        }

        sortRasterEdges(edgeX0, edgeY0, edgeX1, edgeY1, edgeDir, edgeCount);

        float[] scanline = callerWorkspace ? workspace.scanX : new float[Math.max(1, outWidth)];
        float[] scanlineFill = callerWorkspace ? workspace.rowCoverage : new float[Math.max(1, outWidth + 1)];
        int[] activeNext = callerWorkspace ? workspace.scanDir : new int[Math.max(1, edgeCount)];
        float[] activeFx = new float[Math.max(1, edgeCount)];
        float[] activeFdx = new float[Math.max(1, edgeCount)];
        float[] activeFdy = new float[Math.max(1, edgeCount)];
        float[] activeSy = new float[Math.max(1, edgeCount)];
        float[] activeEy = new float[Math.max(1, edgeCount)];
        float[] activeDirection = new float[Math.max(1, edgeCount)];
        if (scanline == null || scanlineFill == null || activeNext == null
                || scanline.length < outWidth || scanlineFill.length < outWidth + 1 || activeNext.length < edgeCount) {
            return EMPTY_BITMAP;
        }

        int active = -1;
        int edge = 0;
        int y = outputYOff;
        for (int row = 0; row < outHeight; row++, y++) {
            float scanYTop = y;
            float scanYBottom = y + 1.0f;

            Arrays.fill(scanline, 0, outWidth, 0f);
            Arrays.fill(scanlineFill, 0, outWidth + 1, 0f);

            int prevActive = -1;
            int step = active;
            while (step >= 0) {
                int next = activeNext[step];
                if (activeEy[step] <= scanYTop) {
                    if (prevActive < 0) {
                        active = next;
                    } else {
                        activeNext[prevActive] = next;
                    }
                } else {
                    prevActive = step;
                }
                step = next;
            }

            while (edge < edgeCount && edgeY0[edge] <= scanYBottom) {
                if (edgeY0[edge] != edgeY1[edge]) {
                    int z = edge;
                    float dx = edgeX1[edge] - edgeX0[edge];
                    float dy = edgeY1[edge] - edgeY0[edge];
                    activeFdx[z] = dx / dy;
                    activeFdy[z] = activeFdx[z] != 0.0f ? 1.0f / activeFdx[z] : 0.0f;
                    activeFx[z] = edgeX0[edge] + activeFdx[z] * (scanYTop - edgeY0[edge]) - outputXOff;
                    activeSy[z] = edgeY0[edge];
                    activeEy[z] = edgeY1[edge];
                    activeDirection[z] = edgeDir[edge] != 0 ? 1.0f : -1.0f;
                    if (row == 0 && outputYOff != 0 && activeEy[z] < scanYTop) {
                        activeEy[z] = scanYTop;
                    }
                    activeNext[z] = active;
                    active = z;
                }
                edge++;
            }

            if (active >= 0) {
                fillActiveEdgesNew(scanline, scanlineFill, outWidth, active, activeNext,
                        activeFx, activeFdx, activeFdy, activeSy, activeEy, activeDirection, scanYTop);
            }

            float sum = 0f;
            int rowBase = (int) ((long) row * stride);
            for (int x = 0; x < outWidth; x++) {
                sum += scanlineFill[x];
                float k = scanline[x] + sum;
                k = Math.abs(k) * 255.0f + 0.5f;
                int alpha = (int) k;
                if (alpha > 255) {
                    alpha = 255;
                }
                output.put(rowBase + x, (byte) alpha);
            }

            for (int z = active; z >= 0; z = activeNext[z]) {
                activeFx[z] += activeFdx[z];
            }
        }

        return new GlyphBitmap(outWidth, outHeight, outputXOff, outputYOff, stride, output);
    }

    private static void clearBitmap(ByteBuffer output, int width, int height, int stride) {
        for (int y = 0; y < height; y++) {
            int rowBase = (int) ((long) y * stride);
            for (int x = 0; x < width; x++) {
                output.put(rowBase + x, (byte) 0);
            }
        }
    }

    private static final class RasterPointData {
        float[] x;
        float[] y;
        int[] contourLengths;
        int pointCount;
        int contourCount;
    }

    private static RasterPointData flattenCurves(GlyphVertex[] vertices, int numVerts, float objspaceFlatness) {
        int contourCount = 0;
        for (int i = 0; i < numVerts; i++) {
            if (vertices[i] != null && vertices[i].type == GlyphVertex.STBTT_vmove) {
                contourCount++;
            }
        }
        if (contourCount == 0) {
            return null;
        }

        RasterPointData data = new RasterPointData();
        data.x = new float[Math.max(8, numVerts * 2)];
        data.y = new float[Math.max(8, numVerts * 2)];
        data.contourLengths = new int[contourCount];
        data.contourCount = contourCount;

        float objspaceFlatnessSquared = objspaceFlatness * objspaceFlatness;
        float x = 0f;
        float y = 0f;
        int contour = -1;
        int start = 0;
        for (int i = 0; i < numVerts; i++) {
            GlyphVertex v = vertices[i];
            if (v == null) {
                continue;
            }
            switch (v.type) {
                case GlyphVertex.STBTT_vmove:
                    if (contour >= 0) {
                        data.contourLengths[contour] = data.pointCount - start;
                    }
                    contour++;
                    start = data.pointCount;
                    x = v.x;
                    y = v.y;
                    data = addRasterPoint(data, x, y);
                    break;
                case GlyphVertex.STBTT_vline:
                    x = v.x;
                    y = v.y;
                    data = addRasterPoint(data, x, y);
                    break;
                case GlyphVertex.STBTT_vcurve:
                    tesselateCurve(data, x, y, v.cx, v.cy, v.x, v.y, objspaceFlatnessSquared, 0);
                    x = v.x;
                    y = v.y;
                    break;
                case GlyphVertex.STBTT_vcubic:
                    tesselateCubic(data, x, y, v.cx, v.cy, v.cx1, v.cy1, v.x, v.y, objspaceFlatnessSquared, 0);
                    x = v.x;
                    y = v.y;
                    break;
                default:
                    break;
            }
        }
        if (contour >= 0) {
            data.contourLengths[contour] = data.pointCount - start;
        }
        return data;
    }

    private static RasterPointData addRasterPoint(RasterPointData data, float x, float y) {
        if (data.pointCount == data.x.length) {
            int newCapacity = data.x.length << 1;
            data.x = Arrays.copyOf(data.x, newCapacity);
            data.y = Arrays.copyOf(data.y, newCapacity);
        }
        data.x[data.pointCount] = x;
        data.y[data.pointCount] = y;
        data.pointCount++;
        return data;
    }

    private static void tesselateCurve(RasterPointData points, float x0, float y0, float x1, float y1, float x2, float y2,
                                       float objspaceFlatnessSquared, int n) {
        float mx = (x0 + 2f * x1 + x2) / 4f;
        float my = (y0 + 2f * y1 + y2) / 4f;
        float dx = (x0 + x2) / 2f - mx;
        float dy = (y0 + y2) / 2f - my;
        if (n > 16) {
            return;
        }
        if (dx * dx + dy * dy > objspaceFlatnessSquared) {
            tesselateCurve(points, x0, y0, (x0 + x1) / 2.0f, (y0 + y1) / 2.0f, mx, my, objspaceFlatnessSquared, n + 1);
            tesselateCurve(points, mx, my, (x1 + x2) / 2.0f, (y1 + y2) / 2.0f, x2, y2, objspaceFlatnessSquared, n + 1);
        } else {
            addRasterPoint(points, x2, y2);
        }
    }

    private static void tesselateCubic(RasterPointData points, float x0, float y0, float x1, float y1, float x2, float y2,
                                       float x3, float y3, float objspaceFlatnessSquared, int n) {
        float dx0 = x1 - x0;
        float dy0 = y1 - y0;
        float dx1 = x2 - x1;
        float dy1 = y2 - y1;
        float dx2 = x3 - x2;
        float dy2 = y3 - y2;
        float dx = x3 - x0;
        float dy = y3 - y0;
        float longlen = (float) (Math.sqrt(dx0 * dx0 + dy0 * dy0)
                + Math.sqrt(dx1 * dx1 + dy1 * dy1)
                + Math.sqrt(dx2 * dx2 + dy2 * dy2));
        float shortlen = (float) Math.sqrt(dx * dx + dy * dy);
        float flatnessSquared = longlen * longlen - shortlen * shortlen;

        if (n > 16) {
            return;
        }

        if (flatnessSquared > objspaceFlatnessSquared) {
            float x01 = (x0 + x1) / 2f;
            float y01 = (y0 + y1) / 2f;
            float x12 = (x1 + x2) / 2f;
            float y12 = (y1 + y2) / 2f;
            float x23 = (x2 + x3) / 2f;
            float y23 = (y2 + y3) / 2f;
            float xa = (x01 + x12) / 2f;
            float ya = (y01 + y12) / 2f;
            float xb = (x12 + x23) / 2f;
            float yb = (y12 + y23) / 2f;
            float mx = (xa + xb) / 2f;
            float my = (ya + yb) / 2f;
            tesselateCubic(points, x0, y0, x01, y01, xa, ya, mx, my, objspaceFlatnessSquared, n + 1);
            tesselateCubic(points, mx, my, xb, yb, x23, y23, x3, y3, objspaceFlatnessSquared, n + 1);
        } else {
            addRasterPoint(points, x3, y3);
        }
    }

    private static void sortRasterEdges(float[] x0, float[] y0, float[] x1, float[] y1, int[] invert, int count) {
        for (int i = 1; i < count; i++) {
            float tx0 = x0[i];
            float ty0 = y0[i];
            float tx1 = x1[i];
            float ty1 = y1[i];
            int ti = invert[i];
            int j = i - 1;
            while (j >= 0 && y0[j] > ty0) {
                x0[j + 1] = x0[j];
                y0[j + 1] = y0[j];
                x1[j + 1] = x1[j];
                y1[j + 1] = y1[j];
                invert[j + 1] = invert[j];
                j--;
            }
            x0[j + 1] = tx0;
            y0[j + 1] = ty0;
            x1[j + 1] = tx1;
            y1[j + 1] = ty1;
            invert[j + 1] = ti;
        }
    }

    private static float sizedTrapezoidArea(float height, float topWidth, float bottomWidth) {
        return (topWidth + bottomWidth) / 2.0f * height;
    }

    private static float positionTrapezoidArea(float height, float tx0, float tx1, float bx0, float bx1) {
        return sizedTrapezoidArea(height, tx1 - tx0, bx1 - bx0);
    }

    private static float sizedTriangleArea(float height, float width) {
        return height * width / 2.0f;
    }

    private static void handleClippedEdge(float[] scanline, int x, float sy, float ey, float direction,
                                          float x0, float y0, float x1, float y1) {
        if (y0 == y1 || x < 0 || x >= scanline.length) {
            return;
        }
        if (y0 > ey || y1 < sy) {
            return;
        }
        if (y0 < sy) {
            x0 += (x1 - x0) * (sy - y0) / (y1 - y0);
            y0 = sy;
        }
        if (y1 > ey) {
            x1 += (x1 - x0) * (ey - y1) / (y1 - y0);
            y1 = ey;
        }

        if (x0 <= x && x1 <= x) {
            scanline[x] += direction * (y1 - y0);
        } else if (x0 >= x + 1f && x1 >= x + 1f) {
            return;
        } else {
            scanline[x] += direction * (y1 - y0) * (1f - ((x0 - x) + (x1 - x)) / 2f);
        }
    }

    private static void fillActiveEdgesNew(float[] scanline, float[] scanlineFill, int len, int active,
                                           int[] activeNext, float[] activeFx, float[] activeFdx, float[] activeFdy,
                                           float[] activeSy, float[] activeEy, float[] activeDirection, float yTop) {
        float yBottom = yTop + 1f;

        for (int e = active; e >= 0; e = activeNext[e]) {
            if (activeFdx[e] == 0f) {
                float x0 = activeFx[e];
                if (x0 < len) {
                    if (x0 >= 0f) {
                        handleClippedEdge(scanline, (int) x0, activeSy[e], activeEy[e], activeDirection[e], x0, yTop, x0, yBottom);
                        handleClippedEdge(scanlineFill, (int) x0 + 1, activeSy[e], activeEy[e], activeDirection[e], x0, yTop, x0, yBottom);
                    } else {
                        handleClippedEdge(scanlineFill, 0, activeSy[e], activeEy[e], activeDirection[e], x0, yTop, x0, yBottom);
                    }
                }
            } else {
                float x0 = activeFx[e];
                float dx = activeFdx[e];
                float xb = x0 + dx;
                float dy = activeFdy[e];
                float xTop;
                float xBottom;
                float sy0;
                float sy1;

                if (activeSy[e] > yTop) {
                    xTop = x0 + dx * (activeSy[e] - yTop);
                    sy0 = activeSy[e];
                } else {
                    xTop = x0;
                    sy0 = yTop;
                }
                if (activeEy[e] < yBottom) {
                    xBottom = x0 + dx * (activeEy[e] - yTop);
                    sy1 = activeEy[e];
                } else {
                    xBottom = xb;
                    sy1 = yBottom;
                }

                if (xTop >= 0f && xBottom >= 0f && xTop < len && xBottom < len) {
                    if ((int) xTop == (int) xBottom) {
                        int x = (int) xTop;
                        float height = (sy1 - sy0) * activeDirection[e];
                        scanline[x] += positionTrapezoidArea(height, xTop, x + 1.0f, xBottom, x + 1.0f);
                        scanlineFill[x + 1] += height;
                    } else {
                        if (xTop > xBottom) {
                            float t;
                            sy0 = yBottom - (sy0 - yTop);
                            sy1 = yBottom - (sy1 - yTop);
                            t = sy0;
                            sy0 = sy1;
                            sy1 = t;
                            t = xBottom;
                            xBottom = xTop;
                            xTop = t;
                            dx = -dx;
                            dy = -dy;
                            t = x0;
                            x0 = xb;
                        }

                        int x1 = (int) xTop;
                        int x2 = (int) xBottom;
                        float yCrossing = yTop + dy * (x1 + 1 - x0);
                        float yFinal = yTop + dy * (x2 - x0);
                        if (yCrossing > yBottom) {
                            yCrossing = yBottom;
                        }

                        float sign = activeDirection[e];
                        float area = sign * (yCrossing - sy0);
                        scanline[x1] += sizedTriangleArea(area, x1 + 1 - xTop);

                        if (yFinal > yBottom) {
                            yFinal = yBottom;
                            dy = (yFinal - yCrossing) / (x2 - (x1 + 1));
                        }

                        float step = sign * dy;
                        for (int x = x1 + 1; x < x2; x++) {
                            scanline[x] += area + step / 2f;
                            area += step;
                        }

                        scanline[x2] += area + sign * positionTrapezoidArea(sy1 - yFinal, x2, x2 + 1.0f, xBottom, x2 + 1.0f);
                        scanlineFill[x2 + 1] += sign * (sy1 - sy0);
                    }
                } else {
                    for (int x = 0; x < len; x++) {
                        float y0 = yTop;
                        float xx1 = x;
                        float xx2 = x + 1f;
                        float x3 = xb;
                        float y3 = yBottom;
                        float y1 = (x - x0) / dx + yTop;
                        float y2 = (x + 1f - x0) / dx + yTop;

                        if (x0 < xx1 && x3 > xx2) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx1, y1);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx1, y1, xx2, y2);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx2, y2, x3, y3);
                        } else if (x3 < xx1 && x0 > xx2) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx2, y2);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx2, y2, xx1, y1);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx1, y1, x3, y3);
                        } else if (x0 < xx1 && x3 > xx1) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx1, y1);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx1, y1, x3, y3);
                        } else if (x3 < xx1 && x0 > xx1) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx1, y1);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx1, y1, x3, y3);
                        } else if (x0 < xx2 && x3 > xx2) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx2, y2);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx2, y2, x3, y3);
                        } else if (x3 < xx2 && x0 > xx2) {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, xx2, y2);
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], xx2, y2, x3, y3);
                        } else {
                            handleClippedEdge(scanline, x, activeSy[e], activeEy[e], activeDirection[e], x0, y0, x3, y3);
                        }
                    }
                }
            }
        }
    }

    public static ByteBuffer stbtt_GetFontNameStringBuffer(StbttFontInfo info, AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        if (info == null || !info.isInitialized()) {
            if (length != null) {
                length.set(0);
            }
            return null;
        }

        int nameOffset = findTable(info.data, tag("name"), info.fontstart);
        if (nameOffset <= 0 || !canRead(info.data, nameOffset, 6)) {
            if (length != null) {
                length.set(0);
            }
            return null;
        }

        int count = readUShort(info.data, nameOffset + 2);
        int stringOffset = checkedOffset(nameOffset, readUShort(info.data, nameOffset + 4));
        int recordsOffset = checkedOffset(nameOffset, 6);
        long recordsBytes = (long) count * 12L;
        if (stringOffset < nameOffset || recordsBytes > Integer.MAX_VALUE || !canRead(info.data, recordsOffset, (int) recordsBytes)) {
            if (length != null) {
                length.set(0);
            }
            return null;
        }

        for (int i = 0; i < count; i++) {
            int rec = checkedOffset(recordsOffset, 12L * i);
            if (!canRead(info.data, rec, 12)) {
                break;
            }

            int pid = readUShort(info.data, rec);
            int eid = readUShort(info.data, rec + 2);
            int lid = readUShort(info.data, rec + 4);
            int nid = readUShort(info.data, rec + 6);
            int len = readUShort(info.data, rec + 8);
            int off = readUShort(info.data, rec + 10);
            if (pid != platformID || eid != encodingID || lid != languageID || nid != nameID) {
                continue;
            }

            int payload = checkedOffset(stringOffset, off);
            if (payload < stringOffset || !canRead(info.data, payload, len)) {
                continue;
            }

            if (length != null) {
                length.set(len);
            }
            ByteBuffer out = info.data.duplicate();
            out.position(payload);
            out.limit(checkedOffset(payload, len));
            return out.slice();
        }

        if (length != null) {
            length.set(0);
        }
        return null;
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetFontNameStringBuffer(StbttFontInfo, AtomicInteger, int, int, int, int)}
     * for raw STB-like pointer/length semantics without decoding or copying.
     */
    @Deprecated
    public static String stbtt_GetFontNameString(StbttFontInfo info, AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        ByteBuffer bytes = stbtt_GetFontNameStringBuffer(info, length, platformID, encodingID, languageID, nameID);
        if (bytes == null) {
            return "";
        }

        int byteLen = bytes.remaining();
        boolean utf16Name = isUnicodeNameEncoding(platformID, encodingID);
        int utf16Length = utf16Name ? (byteLen & ~1) : byteLen;
        String out;
        if (utf16Name) {
            if (utf16Length <= 0) {
                out = "";
            } else {
                ByteBuffer utf16 = bytes.duplicate();
                utf16.limit(utf16Length);
                out = StandardCharsets.UTF_16BE.decode(utf16).toString();
            }
        } else {
            if (byteLen <= 0) {
                out = "";
            } else {
                out = StandardCharsets.ISO_8859_1.decode(bytes.duplicate()).toString();
            }
        }
        return out;
    }

    public static int stbtt_IsGlyphEmpty(StbttFontInfo info, int glyphIndex) {
        if (info == null || !info.isInitialized()) {
            return 1;
        }

        if (cffHasData(info.cff)) {
            if (glyphIndex < 0 || glyphIndex >= info.cffCharstringCount) {
                return 1;
            }
            return getGlyphInfoT2(info, glyphIndex, null, null, null, null) == 0 ? 1 : 0;
        }

        if (glyphIndex < 0 || glyphIndex >= info.numGlyphs) {
            return 1;
        }

        if (info.locaOffset < 0 || info.glyfOffset < 0) {
            return 1;
        }

        int start = getGlyphOffset(info, glyphIndex);
        int end = getGlyphOffset(info, glyphIndex + 1);
        if (start < 0 || end <= start) {
            return 1;
        }

        int base = glyphAbsoluteOffset(info, start);
        if (!canReadGlyph(info, start, 10)) {
            return 1;
        }

        int numContours = readShort(info.data, base);
        return numContours == 0 ? 1 : 0;
    }

    public static int stbtt_GetCodepointBitmapBox(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return stbtt_GetCodepointBitmapBoxSubpixel(info, scaleX, scaleY, 0f, 0f, codepoint, x0, y0, x1, y1);
    }

    private static boolean stbtt_GetGlyphBox(StbttFontInfo info, int glyphIndex, int[] out) {
        if (info == null || out == null || out.length < 4) {
            return false;
        }

        if (cffHasData(info.cff)) {
            return getGlyphInfoT2(info, glyphIndex, out) != 0;
        }

        if (info.locaOffset < 0 || info.glyfOffset < 0) {
            return false;
        }
        if (glyphIndex < 0 || glyphIndex >= info.numGlyphs) {
            return false;
        }

        int start = getGlyphOffset(info, glyphIndex);
        int end = getGlyphOffset(info, glyphIndex + 1);
        if (start < 0 || end < start || start == end) {
            return false;
        }

        int base = glyphAbsoluteOffset(info, start);
        if (!canReadGlyph(info, start, 10)) {
            return false;
        }

        int xMin = readShort(info.data, base + 2);
        int yMin = readShort(info.data, base + 4);
        int xMax = readShort(info.data, base + 6);
        int yMax = readShort(info.data, base + 8);

        out[0] = xMin;
        out[1] = yMin;
        out[2] = xMax;
        out[3] = yMax;
        return true;
    }

    private static boolean stbtt_GetGlyphBoxRaw(StbttFontInfo info, int glyphIndex, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (info == null || !info.isInitialized() || glyphIndex < 0 || glyphIndex >= info.numGlyphs) {
            return false;
        }

        if (cffHasData(info.cff)) {
            if (glyphIndex >= info.cffCharstringCount) {
                return false;
            }
            getGlyphInfoT2(info, glyphIndex, x0, y0, x1, y1);
            return true;
        }

        if (info.locaOffset < 0 || info.glyfOffset < 0) {
            return false;
        }

        int start = getGlyphOffset(info, glyphIndex);
        int end = getGlyphOffset(info, glyphIndex + 1);
        if (start < 0 || end < start || start == end) {
            return false;
        }

        int base = glyphAbsoluteOffset(info, start);
        if (!canReadGlyph(info, start, 10)) {
            return false;
        }

        if (x0 != null) x0.set(readShort(info.data, base + 2));
        if (y0 != null) y0.set(readShort(info.data, base + 4));
        if (x1 != null) x1.set(readShort(info.data, base + 6));
        if (y1 != null) y1.set(readShort(info.data, base + 8));
        return true;
    }

    private static int getGlyphOffset(StbttFontInfo info, int glyphIndex) {
        if (info == null || glyphIndex < 0 || (long) glyphIndex >= (long) info.numGlyphs + 1L) {
            return -1;
        }

        if (info.indexToLocFormat == 0) {
            long posLong = (long) info.locaOffset + (long) glyphIndex * 2L;
            long locaEnd = (long) info.locaOffset + info.locaLength;
            if (info.locaLength <= 0 || posLong < info.locaOffset || posLong > locaEnd - 2L
                    || posLong > Integer.MAX_VALUE || !canRead(info.data, (int) posLong, 2)) {
                return -1;
            }
            return readUShort(info.data, (int) posLong) * 2;
        }

        long posLong = (long) info.locaOffset + (long) glyphIndex * 4L;
        long locaEnd = (long) info.locaOffset + info.locaLength;
        if (info.locaLength <= 0 || posLong < info.locaOffset || posLong > locaEnd - 4L
                || posLong > Integer.MAX_VALUE || !canRead(info.data, (int) posLong, 4)) {
            return -1;
        }
        long offset = readULong(info.data, (int) posLong);
        return offset > Integer.MAX_VALUE ? -1 : (int) offset;
    }

    private static boolean canReadGlyph(StbttFontInfo info, int glyfRelativeOffset, int bytes) {
        if (info == null || glyfRelativeOffset < 0 || bytes < 0 || info.glyfOffset <= 0 || info.glyfLength <= 0) {
            return false;
        }
        if ((long) glyfRelativeOffset + bytes > info.glyfLength) {
            return false;
        }
        long absolute = (long) info.glyfOffset + glyfRelativeOffset;
        return absolute <= Integer.MAX_VALUE && canRead(info.data, (int) absolute, bytes);
    }

    private static int glyphAbsoluteOffset(StbttFontInfo info, int glyfRelativeOffset) {
        if (info == null || glyfRelativeOffset < 0) {
            return -1;
        }
        long absolute = (long) info.glyfOffset + glyfRelativeOffset;
        return absolute < 0 || absolute > Integer.MAX_VALUE ? -1 : (int) absolute;
    }

    public static int stbtt_GetGlyphBitmapBox(StbttFontInfo info, int glyphIndex, float scaleX, float scaleY,
                                              AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return stbtt_GetGlyphBitmapBoxSubpixel(info, glyphIndex, scaleX, scaleY, 0f, 0f, x0, y0, x1, y1);
    }

    public static void stbtt_FreeBitmap(ByteBuffer pixels, Object userdata) {
        // Java memory is GC-managed; no explicit native free required.
    }

    public static int stbtt_GetFontOffsetForIndex(ByteBuffer buffer, int index) {
        if (buffer == null || index < 0) {
            return -1;
        }
        ByteBuffer view = buffer.duplicate();
        int base = view.position();
        if (!canRead(view, base, 12)) {
            return -1;
        }

        if (view.get(base) == 't' && view.get(base + 1) == 't' && view.get(base + 2) == 'c' && view.get(base + 3) == 'f') {
            long version = readULong(view, base + 4);
            if (version != 0x00010000L && version != 0x00020000L) {
                return -1;
            }
            int numFonts = stbtt_GetNumberOfFonts(view);
            if (index >= numFonts) {
                return -1;
            }
            int pos = checkedOffset(base, 12L + 4L * index);
            if (!canRead(view, pos, 4)) {
                return -1;
            }
            long off = readULong(view, pos);
            int absolute = checkedOffset(base, off);
            if (off > Integer.MAX_VALUE || off >= (long) (view.limit() - base) || !canRead(view, absolute, 4) || !validTTFHeader(view, absolute)) {
                return -1;
            }
            return (int) off;
        }

        return index == 0 && validTTFHeader(view, base) ? 0 : -1;
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetFontOffsetForIndex(ByteBuffer, int)} for a ByteBuffer-only API.
     */
    @Deprecated
    public static int stbtt_GetFontOffsetForIndex(byte[] buffer, int index) {
        return buffer == null ? -1 : stbtt_GetFontOffsetForIndex(ByteBuffer.wrap(buffer), index);
    }

    public static int stbtt_GetNumberOfFonts(ByteBuffer buffer) {
        if (buffer == null) {
            return 0;
        }
        ByteBuffer view = buffer.duplicate();
        int base = view.position();
        if (!canRead(view, base, 12)) {
            return 0;
        }

        if (view.get(base) == 't' && view.get(base + 1) == 't' && view.get(base + 2) == 'c' && view.get(base + 3) == 'f') {
            long version = readULong(view, base + 4);
            if (version != 0x00010000L && version != 0x00020000L) {
                return 0;
            }
            long value = readULong(view, base + 8);
            if (value > Integer.MAX_VALUE) {
                return 0;
            }
            int count = (int) value;
            int offsets = checkedOffset(base, 12);
            long offsetsBytes = (long) count * 4L;
            return offsetsBytes <= Integer.MAX_VALUE && canRead(view, offsets, (int) offsetsBytes) ? count : 0;
        }

        return validTTFHeader(view, base) ? 1 : 0;
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetNumberOfFonts(ByteBuffer)} for a ByteBuffer-only API.
     */
    @Deprecated
    public static int stbtt_GetNumberOfFonts(byte[] buffer) {
        return buffer == null ? -1 : stbtt_GetNumberOfFonts(ByteBuffer.wrap(buffer));
    }

    public static int stbtt_GetFontVMetricsOS2(StbttFontInfo info, AtomicInteger ascender, AtomicInteger descender, AtomicInteger lineGap) {
        if (info == null || !info.isInitialized() || info.os2Offset <= 0) {
            return 0;
        }

        int base = info.os2Offset;
        if (!canRead(info.data, base, 74)) {
            return 0;
        }

        if (ascender != null) {
            ascender.set(readShort(info.data, base + 68));
        }
        if (descender != null) {
            descender.set(readShort(info.data, base + 70));
        }
        if (lineGap != null) {
            lineGap.set(readShort(info.data, base + 72));
        }
        return 1;
    }

    public static void stbtt_GetFontBoundingBox(StbttFontInfo info, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (info == null || !info.isInitialized() || info.headOffset <= 0) {
            if (x0 != null) {
                x0.set(0);
            }
            if (y0 != null) {
                y0.set(0);
            }
            if (x1 != null) {
                x1.set(0);
            }
            if (y1 != null) {
                y1.set(0);
            }
            return;
        }

        int base = info.headOffset;
        if (!canRead(info.data, base, 44)) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return;
        }

        if (x0 != null) x0.set(readShort(info.data, base + 36));
        if (y0 != null) y0.set(readShort(info.data, base + 38));
        if (x1 != null) x1.set(readShort(info.data, base + 40));
        if (y1 != null) y1.set(readShort(info.data, base + 42));
    }

    public static int stbtt_GetCodepointKernAdvance(StbttFontInfo info, int codepoint1, int codepoint2) {
        if (info == null || !info.isInitialized() || (info.kernOffset <= 0 && info.gposOffset <= 0)) {
            return 0;
        }
        int g1 = stbtt_FindGlyphIndex(info, codepoint1);
        int g2 = stbtt_FindGlyphIndex(info, codepoint2);
        return stbtt_GetGlyphKernAdvance(info, g1, g2);
    }

    public static int stbtt_GetGlyphKernAdvance(StbttFontInfo info, int glyph1, int glyph2) {
        if (info == null || !info.isInitialized() || glyph1 < 0 || glyph2 < 0) {
            return 0;
        }
        if (info.gposOffset > 0) {
            return getGlyphGPOSInfoAdvance(info, glyph1, glyph2);
        }
        if (info.kernOffset <= 0) {
            return 0;
        }
        return getGlyphKernInfoAdvance(info, glyph1, glyph2);
    }

    private static int getGlyphKernInfoAdvance(StbttFontInfo info, int glyph1, int glyph2) {
        ByteBuffer data = info.data;
        int kern = info.kernOffset;
        if (!canRead(data, kern, 18)) {
            return 0;
        }
        if (readUShort(data, kern + 2) < 1) {
            return 0;
        }
        if (readUShort(data, kern + 8) != 1) {
            return 0;
        }
        int nPairs = readUShort(data, kern + 10);
        int pairBase = kern + 18;
        long needle = ((((long) glyph1) & 0xFFFFL) << 16) | (((long) glyph2) & 0xFFFFL);
        int l = 0;
        int r = nPairs - 1;
        while (l <= r) {
            int m = (l + r) >>> 1;
            int rec = checkedOffset(pairBase, 6L * m);
            if (!canRead(data, rec, 6)) {
                return 0;
            }
            long straw = readULong(data, rec);
            if (needle < straw) {
                r = m - 1;
            } else if (needle > straw) {
                l = m + 1;
            } else {
                return readShort(data, rec + 4);
            }
        }
        return 0;
    }

    private static boolean canRead(ByteBuffer data, int offset, int bytes) {
        return data != null && offset >= 0 && bytes >= 0 && (long) offset + bytes <= data.limit();
    }

    private static int checkedOffset(int base, long offset) {
        if (base < 0) {
            return -1;
        }
        long value = (long) base + offset;
        return value < 0 || value > Integer.MAX_VALUE ? -1 : (int) value;
    }

    private static boolean validGlyphCoord(float value) {
        return Float.isFinite(value) && value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE;
    }

    private static int getCoverageIndex(ByteBuffer data, int coverageOffset, int glyph) {
        if (!canRead(data, coverageOffset, 4)) {
            return -1;
        }
        int coverageFormat = readUShort(data, coverageOffset);
        if (coverageFormat == 1) {
            int glyphCount = readUShort(data, coverageOffset + 2);
            int glyphArray = checkedOffset(coverageOffset, 4);
            int l = 0;
            int r = glyphCount - 1;
            while (l <= r) {
                int m = (l + r) >>> 1;
                int off = checkedOffset(glyphArray, 2L * m);
                if (!canRead(data, off, 2)) {
                    return -1;
                }
                int seen = readUShort(data, off);
                if (glyph < seen) {
                    r = m - 1;
                } else if (glyph > seen) {
                    l = m + 1;
                } else {
                    return m;
                }
            }
            return -1;
        }
        if (coverageFormat == 2) {
            int rangeCount = readUShort(data, coverageOffset + 2);
            int rangeArray = checkedOffset(coverageOffset, 4);
            int l = 0;
            int r = rangeCount - 1;
            while (l <= r) {
                int m = (l + r) >>> 1;
                int rec = checkedOffset(rangeArray, 6L * m);
                if (!canRead(data, rec, 6)) {
                    return -1;
                }
                int start = readUShort(data, rec);
                int end = readUShort(data, rec + 2);
                if (glyph < start) {
                    r = m - 1;
                } else if (glyph > end) {
                    l = m + 1;
                } else {
                    return readUShort(data, rec + 4) + glyph - start;
                }
            }
        }
        return -1;
    }

    private static int getGlyphClass(ByteBuffer data, int classDefOffset, int glyph) {
        if (!canRead(data, classDefOffset, 4)) {
            return -1;
        }
        int classDefFormat = readUShort(data, classDefOffset);
        if (classDefFormat == 1) {
            if (!canRead(data, classDefOffset, 6)) {
                return -1;
            }
            int startGlyph = readUShort(data, classDefOffset + 2);
            int glyphCount = readUShort(data, classDefOffset + 4);
            if (glyph >= startGlyph && glyph < startGlyph + glyphCount) {
                int off = checkedOffset(classDefOffset, 6L + 2L * (glyph - startGlyph));
                return canRead(data, off, 2) ? readUShort(data, off) : -1;
            }
            return 0;
        }
        if (classDefFormat == 2) {
            int rangeCount = readUShort(data, classDefOffset + 2);
            int rangeRecords = checkedOffset(classDefOffset, 4);
            int l = 0;
            int r = rangeCount - 1;
            while (l <= r) {
                int m = (l + r) >>> 1;
                int rec = checkedOffset(rangeRecords, 6L * m);
                if (!canRead(data, rec, 6)) {
                    return -1;
                }
                int start = readUShort(data, rec);
                int end = readUShort(data, rec + 2);
                if (glyph < start) {
                    r = m - 1;
                } else if (glyph > end) {
                    l = m + 1;
                } else {
                    return readUShort(data, rec + 4);
                }
            }
            return 0;
        }
        return -1;
    }

    private static int getGlyphGPOSInfoAdvance(StbttFontInfo info, int glyph1, int glyph2) {
        ByteBuffer data = info.data;
        int gpos = info.gposOffset;
        if (!canRead(data, gpos, 10)) {
            return 0;
        }
        if (readUShort(data, gpos) != 1 || readUShort(data, gpos + 2) != 0) {
            return 0;
        }
        int lookupListOffset = readUShort(data, gpos + 8);
        int lookupList = checkedOffset(gpos, lookupListOffset);
        if (!canRead(data, lookupList, 2)) {
            return 0;
        }
        int lookupCount = readUShort(data, lookupList);
        for (int i = 0; i < lookupCount; i++) {
            int lookupOffsetPos = checkedOffset(lookupList, 2L + 2L * i);
            if (!canRead(data, lookupOffsetPos, 2)) {
                return 0;
            }
            int lookupTable = checkedOffset(lookupList, readUShort(data, lookupOffsetPos));
            if (!canRead(data, lookupTable, 6)) {
                continue;
            }
            int lookupType = readUShort(data, lookupTable);
            if (lookupType != 2) {
                continue;
            }
            int subTableCount = readUShort(data, lookupTable + 4);
            int subTableOffsets = checkedOffset(lookupTable, 6);
            for (int sti = 0; sti < subTableCount; sti++) {
                int subOffsetPos = checkedOffset(subTableOffsets, 2L * sti);
                if (!canRead(data, subOffsetPos, 2)) {
                    return 0;
                }
                int table = checkedOffset(lookupTable, readUShort(data, subOffsetPos));
                if (!canRead(data, table, 10)) {
                    continue;
                }
                int posFormat = readUShort(data, table);
                int coverageIndex = getCoverageIndex(data, checkedOffset(table, readUShort(data, table + 2)), glyph1);
                if (coverageIndex < 0) {
                    continue;
                }

                if (posFormat == 1) {
                    int valueFormat1 = readUShort(data, table + 4);
                    int valueFormat2 = readUShort(data, table + 6);
                    if (valueFormat1 != 4 || valueFormat2 != 0 || !canRead(data, table, 10)) {
                        return 0;
                    }
                    int pairSetCount = readUShort(data, table + 8);
                    if (coverageIndex >= pairSetCount) {
                        return 0;
                    }
                    int pairPosOffsetPos = checkedOffset(table, 10L + 2L * coverageIndex);
                    if (!canRead(data, pairPosOffsetPos, 2)) {
                        return 0;
                    }
                    int pairValueTable = checkedOffset(table, readUShort(data, pairPosOffsetPos));
                    if (!canRead(data, pairValueTable, 2)) {
                        return 0;
                    }
                    int pairValueCount = readUShort(data, pairValueTable);
                    int pairValueArray = checkedOffset(pairValueTable, 2);
                    int l = 0;
                    int r = pairValueCount - 1;
                    while (l <= r) {
                        int m = (l + r) >>> 1;
                        int pairValue = checkedOffset(pairValueArray, 4L * m);
                        if (!canRead(data, pairValue, 4)) {
                            return 0;
                        }
                        int secondGlyph = readUShort(data, pairValue);
                        if (glyph2 < secondGlyph) {
                            r = m - 1;
                        } else if (glyph2 > secondGlyph) {
                            l = m + 1;
                        } else {
                            return readShort(data, pairValue + 2);
                        }
                    }
                } else if (posFormat == 2) {
                    int valueFormat1 = readUShort(data, table + 4);
                    int valueFormat2 = readUShort(data, table + 6);
                    if (valueFormat1 != 4 || valueFormat2 != 0 || !canRead(data, table, 16)) {
                        return 0;
                    }
                    int classDef1 = checkedOffset(table, readUShort(data, table + 8));
                    int classDef2 = checkedOffset(table, readUShort(data, table + 10));
                    int class1 = getGlyphClass(data, classDef1, glyph1);
                    int class2 = getGlyphClass(data, classDef2, glyph2);
                    int class1Count = readUShort(data, table + 12);
                    int class2Count = readUShort(data, table + 14);
                    if (class1 < 0 || class1 >= class1Count || class2 < 0 || class2 >= class2Count) {
                        return 0;
                    }
                    int rec = checkedOffset(table, 16L + 2L * ((long) class1 * class2Count + class2));
                    return canRead(data, rec, 2) ? readShort(data, rec) : 0;
                } else {
                    return 0;
                }
            }
        }
        return 0;
    }

    public static int stbtt_GetCodepointBox(StbttFontInfo info, int codepoint, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return stbtt_GetGlyphBox(info, stbtt_FindGlyphIndex(info, codepoint), x0, y0, x1, y1);
    }

    public static int stbtt_GetGlyphHMetrics(StbttFontInfo info, int glyphIndex, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        if (info == null || !info.isInitialized()) {
            if (advanceWidth != null) {
                advanceWidth.set(0);
            }
            if (leftSideBearing != null) {
                leftSideBearing.set(0);
            }
            return 0;
        }

        if (glyphIndex < 0 || glyphIndex >= info.numGlyphs) {
            if (advanceWidth != null) {
                advanceWidth.set(0);
            }
            if (leftSideBearing != null) {
                leftSideBearing.set(0);
            }
            return 0;
        }

        int aw;
        int lsb;
        if (glyphIndex < info.numHMetrics) {
            int g = checkedOffset(info.hmtxOffset, 4L * glyphIndex);
            if (!canRead(info.data, g, 4)) {
                if (advanceWidth != null) advanceWidth.set(0);
                if (leftSideBearing != null) leftSideBearing.set(0);
                return 0;
            }
            aw = readUShort(info.data, g);
            lsb = readShort(info.data, g + 2);
        } else {
            int last = Math.max(0, info.numHMetrics - 1);
            int awOff = checkedOffset(info.hmtxOffset, 4L * last);
            if (!canRead(info.data, awOff, 2)) {
                if (advanceWidth != null) advanceWidth.set(0);
                if (leftSideBearing != null) leftSideBearing.set(0);
                return 0;
            }
            aw = readUShort(info.data, awOff);
            int lsbOff = checkedOffset(info.hmtxOffset, 4L * info.numHMetrics + 2L * (glyphIndex - info.numHMetrics));
            long hmtxEnd = (long) info.hmtxOffset + info.hmtxLength;
            if (info.hmtxLength <= 0 || lsbOff < info.hmtxOffset || (long) lsbOff > hmtxEnd - 2L || !canRead(info.data, lsbOff, 2)) {
                lsb = 0;
            } else {
                lsb = readShort(info.data, lsbOff);
            }
        }

        if (advanceWidth != null) {
            advanceWidth.set(aw);
        }
        if (leftSideBearing != null) {
            leftSideBearing.set(lsb);
        }
        return aw;
    }

    public static int stbtt_GetCodepointBitmapBoxSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                        int codepoint, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        int glyphIndex = stbtt_FindGlyphIndex(info, codepoint);
        return stbtt_GetGlyphBitmapBoxSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY, x0, y0, x1, y1);
    }

    public static int stbtt_GetGlyphBox(StbttFontInfo info, int glyphIndex, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (stbtt_GetGlyphBoxRaw(info, glyphIndex, x0, y0, x1, y1)) {
            return 1;
        }

        if (x0 != null) {
            x0.set(0);
        }
        if (y0 != null) {
            y0.set(0);
        }
        if (x1 != null) {
            x1.set(0);
        }
        if (y1 != null) {
            y1.set(0);
        }
        return 0;
    }

    public static int stbtt_GetGlyphBitmapBoxSubpixel(StbttFontInfo info, int glyphIndex, float scaleX, float scaleY,
                                                   float shiftX, float shiftY, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            if (scaleX == 0f) {
                if (x0 != null) x0.set(0);
                if (y0 != null) y0.set(0);
                if (x1 != null) x1.set(0);
                if (y1 != null) y1.set(0);
                return 0;
            }
            scaleY = scaleX;
        }

        if (info == null || glyphIndex < 0 || glyphIndex >= info.numGlyphs) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return 0;
        }

        if (cffHasData(info.cff)) {
            if (glyphIndex >= info.cffCharstringCount) {
                if (x0 != null) x0.set(0);
                if (y0 != null) y0.set(0);
                if (x1 != null) x1.set(0);
                if (y1 != null) y1.set(0);
                return 0;
            }
            CsCtx ctx = new CsCtx(true, null);
            boolean ok = runCharstring(info, glyphIndex, ctx);
            int minX = ok ? ctx.minX : 0;
            int minY = ok ? ctx.minY : 0;
            int maxX = ok ? ctx.maxX : 0;
            int maxY = ok ? ctx.maxY : 0;
            if (x0 != null) x0.set((int) Math.floor(minX * scaleX + shiftX));
            if (y0 != null) y0.set((int) Math.floor(-maxY * scaleY + shiftY));
            if (x1 != null) x1.set((int) Math.ceil(maxX * scaleX + shiftX));
            if (y1 != null) y1.set((int) Math.ceil(-minY * scaleY + shiftY));
            return 1;
        }

        if (info.locaOffset < 0 || info.glyfOffset < 0) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return 0;
        }

        int start = getGlyphOffset(info, glyphIndex);
        int end = getGlyphOffset(info, glyphIndex + 1);
        if (start < 0 || end < start || start == end) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return 0;
        }

        int base = glyphAbsoluteOffset(info, start);
        if (!canReadGlyph(info, start, 10)) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return 0;
        }

        int xMin = readShort(info.data, base + 2);
        int yMin = readShort(info.data, base + 4);
        int xMax = readShort(info.data, base + 6);
        int yMax = readShort(info.data, base + 8);

        if (x0 != null) x0.set((int) Math.floor(xMin * scaleX + shiftX));
        if (y0 != null) y0.set((int) Math.floor(-yMax * scaleY + shiftY));
        if (x1 != null) x1.set((int) Math.ceil(xMax * scaleX + shiftX));
        if (y1 != null) y1.set((int) Math.ceil(-yMin * scaleY + shiftY));
        return 1;
    }

    private static int stbtt_GetGlyphBoxByteSizeNoRefs(StbttFontInfo info, int glyphIndex,
                                                       float scaleX, float scaleY, float shiftX, float shiftY,
                                                       int padding, int strideInBytes) {
        if (scaleX == 0f) {
            scaleX = scaleY;
        }
        if (scaleY == 0f) {
            if (scaleX == 0f) {
                return 0;
            }
            scaleY = scaleX;
        }
        if (info == null || !info.isInitialized() || glyphIndex < 0 || glyphIndex >= info.numGlyphs
                || !Float.isFinite(scaleX) || !Float.isFinite(scaleY) || !Float.isFinite(shiftX)
                || !Float.isFinite(shiftY) || padding < 0) {
            return 0;
        }

        int boxX0;
        int boxY0;
        int boxX1;
        int boxY1;
        if (cffHasData(info.cff)) {
            if (glyphIndex >= info.cffCharstringCount) {
                return 0;
            }
            CsCtx ctx = new CsCtx(true, null);
            if (!runCharstring(info, glyphIndex, ctx)) {
                return 0;
            }
            boxX0 = (int) Math.floor(ctx.minX * scaleX + shiftX);
            boxY0 = (int) Math.floor(-ctx.maxY * scaleY + shiftY);
            boxX1 = (int) Math.ceil(ctx.maxX * scaleX + shiftX);
            boxY1 = (int) Math.ceil(-ctx.minY * scaleY + shiftY);
        } else {
            if (info.locaOffset < 0 || info.glyfOffset < 0) {
                return 0;
            }
            int start = getGlyphOffset(info, glyphIndex);
            int end = getGlyphOffset(info, glyphIndex + 1);
            if (start < 0 || end < start || start == end) {
                return 0;
            }
            int base = glyphAbsoluteOffset(info, start);
            if (!canReadGlyph(info, start, 10)) {
                return 0;
            }
            int xMin = readShort(info.data, base + 2);
            int yMin = readShort(info.data, base + 4);
            int xMax = readShort(info.data, base + 6);
            int yMax = readShort(info.data, base + 8);
            boxX0 = (int) Math.floor(xMin * scaleX + shiftX);
            boxY0 = (int) Math.floor(-yMax * scaleY + shiftY);
            boxX1 = (int) Math.ceil(xMax * scaleX + shiftX);
            boxY1 = (int) Math.ceil(-yMin * scaleY + shiftY);
        }

        if (boxX0 == boxX1 || boxY0 == boxY1) {
            return 0;
        }
        long x0Long = (long) boxX0 - padding;
        long y0Long = (long) boxY0 - padding;
        long x1Long = (long) boxX1 + padding;
        long y1Long = (long) boxY1 + padding;
        long wLong = x1Long - x0Long;
        long hLong = y1Long - y0Long;
        long strideLong = strideInBytes <= 0 ? wLong : strideInBytes;
        long size = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || x0Long < Integer.MIN_VALUE || x0Long > Integer.MAX_VALUE
                || y0Long < Integer.MIN_VALUE || y0Long > Integer.MAX_VALUE
                || x1Long < Integer.MIN_VALUE || x1Long > Integer.MAX_VALUE
                || y1Long < Integer.MIN_VALUE || y1Long > Integer.MAX_VALUE
                || strideLong < wLong || strideLong > Integer.MAX_VALUE || size < 0 || size > Integer.MAX_VALUE) {
            return 0;
        }
        return (int) size;
    }

    public static void stbtt_InitFontVerticalOrigin(StbttFontInfo info) {
        // Vertical metrics are parsed during init when present; this mirrors the
        // public C helper by ensuring the cached fields are populated if possible.
        if (info == null || !info.isInitialized()) {
            return;
        }
        if (info.vLineGap == 0 && info.vAscent == 0 && info.vDescent == 0) {
            int vhea = findTable(info.data, tag("vhea"), info.fontstart);
            int vheaMetrics = checkedOffset(vhea, 4);
            if (vhea > 0 && canRead(info.data, vheaMetrics, 6)) {
                info.vAscent = readShort(info.data, vheaMetrics);
                info.vDescent = readShort(info.data, vheaMetrics + 2);
                info.vLineGap = readShort(info.data, vheaMetrics + 4);
            }
        }
    }


    public static void stbtt_GetScaledFontVMetrics(ByteBuffer fontdata, int index, float size, AtomicReference<Float> ascent, AtomicReference<Float> descent, AtomicReference<Float> lineGap) {
        StbttFontInfo info = new StbttFontInfo();
        if (fontdata == null || stbtt_InitFont(info, fontdata, stbtt_GetFontOffsetForIndex(fontdata, index)) == 0) {
            if (ascent != null) {
                ascent.set(0f);
            }
            if (descent != null) {
                descent.set(0f);
            }
            if (lineGap != null) {
                lineGap.set(0f);
            }
            return;
        }
        float scale = size > 0f ? stbtt_ScaleForPixelHeight(info, size) : stbtt_ScaleForMappingEmToPixels(info, -size);
        if (ascent != null) {
            ascent.set(info.ascent * scale);
        }
        if (descent != null) {
            descent.set(info.descent * scale);
        }
        if (lineGap != null) {
            lineGap.set(info.lineGap * scale);
        }
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetScaledFontVMetrics(ByteBuffer, int, float, AtomicReference<Float>, AtomicReference<Float>, AtomicReference<Float>)} for a ByteBuffer-only API.
     */
    @Deprecated
    public static void stbtt_GetScaledFontVMetrics(byte[] fontdata, int index, float size, AtomicReference<Float> ascent, AtomicReference<Float> descent, AtomicReference<Float> lineGap) {
        stbtt_GetScaledFontVMetrics(fontdata == null ? null : ByteBuffer.wrap(fontdata), index, size, ascent, descent, lineGap);
    }

    public static int stbtt_GetCodepointShape(StbttFontInfo info, int codepoint, GlyphVertex[] output) {
        return stbtt_GetGlyphShape(info, stbtt_FindGlyphIndex(info, codepoint), output);
    }

    public static int stbtt_GetCodepointShapeCount(StbttFontInfo info, int codepoint) {
        return stbtt_GetGlyphShapeCount(info, stbtt_FindGlyphIndex(info, codepoint));
    }

    public static GlyphVertex[] stbtt_GetCodepointShape(StbttFontInfo info, int codepoint) {
        return stbtt_GetGlyphShape(info, stbtt_FindGlyphIndex(info, codepoint));
    }

    public static int stbtt_GetGlyphShape(StbttFontInfo info, int glyphIndex, GlyphVertex[] output) {
        if (info == null || !info.isInitialized() || glyphIndex < 0) {
            return 0;
        }
        return parseGlyphShape(info, glyphIndex, output);
    }

    public static int stbtt_GetGlyphShapeCount(StbttFontInfo info, int glyphIndex) {
        return stbtt_GetGlyphShape(info, glyphIndex, (GlyphVertex[]) null);
    }

    public static GlyphVertex[] stbtt_GetGlyphShape(StbttFontInfo info, int glyphIndex) {
        int count = stbtt_GetGlyphShape(info, glyphIndex, (GlyphVertex[]) null);
        if (count <= 0) {
            return null;
        }
        GlyphVertex[] vertices = new GlyphVertex[count];
        int written = stbtt_GetGlyphShape(info, glyphIndex, vertices);
        if (written != count) {
            return null;
        }
        return vertices;
    }

    public static void stbtt_FreeShape(StbttFontInfo info, GlyphVertex[] vertices) {
        // Java-managed vertex arrays are GC-managed; no explicit free required.
    }

    public static int stbtt_ResetShape(GlyphVertex[] vertices, int numVertices) {
        if (vertices == null || numVertices < 0) {
            return 0;
        }
        int count = Math.min(numVertices, vertices.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetVertex(vertices[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetVertex(GlyphVertex vertex) {
        if (vertex == null) {
            return 0;
        }
        vertex.type = 0;
        vertex.x = 0;
        vertex.y = 0;
        vertex.cx = 0;
        vertex.cy = 0;
        vertex.cx1 = 0;
        vertex.cy1 = 0;
        return 1;
    }

    public static int stbtt_ResetAlignedQuad(StbttAlignedQuad quad) {
        if (quad == null) {
            return 0;
        }
        quad.x0 = 0f;
        quad.y0 = 0f;
        quad.s0 = 0f;
        quad.t0 = 0f;
        quad.x1 = 0f;
        quad.y1 = 0f;
        quad.s1 = 0f;
        quad.t1 = 0f;
        return 1;
    }

    public static int stbtt_ResetAtomicInteger(AtomicInteger ref) {
        if (ref == null) {
            return 0;
        }
        ref.set(0);
        return 1;
    }

    public static int stbtt_ResetAtomicFloatReference(AtomicReference<Float> ref) {
        if (ref == null) {
            return 0;
        }
        ref.set(0f);
        return 1;
    }

    public static int stbtt_ResetAtomicIntegers(AtomicInteger[] refs, int numRefs) {
        if (refs == null || numRefs < 0) {
            return 0;
        }
        int count = Math.min(numRefs, refs.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetAtomicInteger(refs[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetAtomicFloatReferences(AtomicReference<Float>[] refs, int numRefs) {
        if (refs == null || numRefs < 0) {
            return 0;
        }
        int count = Math.min(numRefs, refs.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetAtomicFloatReference(refs[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ClearPixels(ByteBuffer pixels, int width, int height, int strideInBytes) {
        ByteBuffer target = writableSlice(pixels);
        if (target == null || width < 0 || height < 0) {
            return 0;
        }
        if (width == 0 || height == 0) {
            return 1;
        }
        int stride = strideInBytes <= 0 ? width : strideInBytes;
        long required = (long) (height - 1) * stride + width;
        if (stride < width || required < 0 || required > target.limit()) {
            return 0;
        }
        for (int y = 0; y < height; y++) {
            int row = (int) ((long) y * stride);
            for (int x = 0; x < width; x++) {
                target.put(row + x, (byte) 0);
            }
        }
        return 1;
    }

    public static int stbtt_PixelsFit(ByteBuffer pixels, int width, int height, int strideInBytes) {
        if (pixels == null || width < 0 || height < 0) {
            return 0;
        }
        if (width == 0 || height == 0) {
            return 1;
        }
        int stride = strideInBytes <= 0 ? width : strideInBytes;
        long required = (long) (height - 1) * stride + width;
        return stride >= width && required >= 0 && required <= pixels.remaining() ? 1 : 0;
    }

    public static int stbtt_PixelsRectFit(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                                          int x, int y, int width, int height) {
        if (pixels == null || bufferWidth < 0 || bufferHeight < 0 || width < 0 || height < 0 || x < 0 || y < 0) {
            return 0;
        }
        if (width == 0 || height == 0) {
            return 1;
        }
        int stride = strideInBytes <= 0 ? bufferWidth : strideInBytes;
        long xEnd = (long) x + width;
        long yEnd = (long) y + height;
        long required = (long) (bufferHeight - 1) * stride + bufferWidth;
        return stride >= bufferWidth && xEnd <= bufferWidth && yEnd <= bufferHeight
                && required >= 0 && required <= pixels.remaining() ? 1 : 0;
    }

    public static int stbtt_ClearPixelsRect(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                                            int x, int y, int width, int height) {
        ByteBuffer target = writableSlice(pixels);
        if (target == null || bufferWidth < 0 || bufferHeight < 0 || width < 0 || height < 0 || x < 0 || y < 0) {
            return 0;
        }
        if (width == 0 || height == 0) {
            return 1;
        }
        int stride = strideInBytes <= 0 ? bufferWidth : strideInBytes;
        long xEnd = (long) x + width;
        long yEnd = (long) y + height;
        long required = (long) (bufferHeight - 1) * stride + bufferWidth;
        if (stride < bufferWidth || xEnd > bufferWidth || yEnd > bufferHeight || required < 0 || required > target.limit()) {
            return 0;
        }
        for (int rowIndex = y; rowIndex < yEnd; rowIndex++) {
            int row = (int) ((long) rowIndex * stride + x);
            for (int col = 0; col < width; col++) {
                target.put(row + col, (byte) 0);
            }
        }
        return 1;
    }

    public static int stbtt_ClearBitmap(GlyphBitmap bitmap) {
        if (bitmap == null) {
            return 0;
        }
        return stbtt_ClearPixels(bitmap.data, bitmap.width, bitmap.height, bitmap.stride);
    }

    public static int stbtt_BitmapFits(GlyphBitmap bitmap) {
        if (bitmap == null) {
            return 0;
        }
        return stbtt_PixelsFit(bitmap.data, bitmap.width, bitmap.height, bitmap.stride);
    }

    public static int stbtt_BitmapRectFits(GlyphBitmap bitmap, int x, int y, int width, int height) {
        if (bitmap == null) {
            return 0;
        }
        return stbtt_PixelsRectFit(bitmap.data, bitmap.width, bitmap.height, bitmap.stride, x, y, width, height);
    }

    public static int stbtt_ClearBitmapRect(GlyphBitmap bitmap, int x, int y, int width, int height) {
        if (bitmap == null) {
            return 0;
        }
        return stbtt_ClearPixelsRect(bitmap.data, bitmap.width, bitmap.height, bitmap.stride, x, y, width, height);
    }

    private static int parseGlyphShape(StbttFontInfo info, int glyphIndex, GlyphVertex[] out) {
        return parseGlyphShape(info, glyphIndex, out, 0);
    }

    private static int parseGlyphShape(StbttFontInfo info, int glyphIndex, GlyphVertex[] out, int depth) {
        if (depth > 32) {
            return 0;
        }
        if (cffHasData(info.cff)) {
            return parseGlyphShapeT2(info, glyphIndex, out);
        }
        ByteBuffer data = info.data;
        if (data == null) {
            return 0;
        }

        int glyphOffset = getGlyphOffset(info, glyphIndex);
        int nextOffset = getGlyphOffset(info, glyphIndex + 1);
        if (glyphOffset < 0 || nextOffset < glyphOffset || nextOffset > info.glyfLength || !canReadGlyph(info, glyphOffset, 2)) {
            return 0;
        }
        int glyfBase = glyphAbsoluteOffset(info, glyphOffset);
        int glyphEnd = glyphAbsoluteOffset(info, nextOffset);
        if (glyfBase < 0 || glyphEnd < glyfBase) {
            return 0;
        }

        int numContours = readShort(data, glyfBase);
        if (numContours == 0) {
            return 0;
        }
        if (numContours < 0) {
            // Composite glyph: parse components and normalize recursively.
            return parseCompositeGlyphShape(info, glyphIndex, out, depth + 1);
        }
        if (numContours > MAX_GLYPH_VERTICES) {
            return 0;
        }

        int pointsBase = glyfBase + 10;
        if (pointsBase > glyphEnd || (long) pointsBase + numContours * 2L > glyphEnd) {
            return 0;
        }

        int[] endPts = new int[numContours];
        int endPtsBytes = pointsBase;
        int maxPoint = 0;
        for (int i = 0; i < numContours; i++) {
            int v = readUShort(data, endPtsBytes + i * 2);
            endPts[i] = v;
            if (v > maxPoint) {
                maxPoint = v;
            }
        }

        int instrLenOffset = endPtsBytes + numContours * 2;
        if (instrLenOffset > glyphEnd - 2) {
            return 0;
        }
        int instructionLen = readUShort(data, instrLenOffset);
        int cursor = instrLenOffset + 2 + instructionLen;

        int numPoints = maxPoint + 1;
        if (numPoints <= 0 || numPoints > MAX_GLYPH_VERTICES
                || cursor < instrLenOffset || cursor > glyphEnd || (long) cursor + numPoints > glyphEnd) {
            return 0;
        }

        int[] flags = new int[numPoints];
        int p = 0;
        while (p < numPoints && cursor < glyphEnd) {
            int flag = readByte(data, cursor++);
            flags[p++] = flag;
            if ((flag & 0x08) != 0) {
                if (cursor >= glyphEnd) {
                    break;
                }
                int repeat = readByte(data, cursor++);
                for (int r = 0; r < repeat && p < numPoints; r++) {
                    flags[p++] = flag;
                }
            }
        }
        if (p != numPoints) {
            return 0;
        }

        int[] x = new int[numPoints];
        int[] y = new int[numPoints];
        int current = 0;
        int parsedX = 0;
        for (int i = 0; i < numPoints; i++) {
            int f = flags[i];
            if ((f & 0x02) != 0) {
                if (cursor >= glyphEnd) {
                    return 0;
                }
                int dx = readByte(data, cursor++);
                current += (f & 0x10) != 0 ? dx : -dx;
            } else if ((f & 0x10) == 0) {
                if (cursor > glyphEnd - 2) {
                    return 0;
                }
                current += readShort(data, cursor);
                cursor += 2;
            }
            x[i] = current;
            parsedX++;
        }
        if (parsedX != numPoints) {
            return 0;
        }

        current = 0;
        int parsedY = 0;
        for (int i = 0; i < numPoints; i++) {
            int f = flags[i];
            if ((f & 0x04) != 0) {
                if (cursor >= glyphEnd) {
                    return 0;
                }
                int dy = readByte(data, cursor++);
                current += (f & 0x20) != 0 ? dy : -dy;
            } else if ((f & 0x20) == 0) {
                if (cursor > glyphEnd - 2) {
                    return 0;
                }
                current += readShort(data, cursor);
                cursor += 2;
            }
            y[i] = current;
            parsedY++;
        }
        if (parsedY != numPoints) {
            return 0;
        }

        boolean[] on = new boolean[numPoints];
        for (int i = 0; i < numPoints; i++) {
            on[i] = (flags[i] & 0x01) != 0;
        }

        int initialVertexCapacity = (int) Math.min((long) MAX_GLYPH_VERTICES, Math.max(8L, (long) numPoints + numContours));
        VertexBuilder outList = out == null ? VertexBuilder.countOnly() : new VertexBuilder(initialVertexCapacity);
        int start = 0;
        for (int c = 0; c < numContours; c++) {
            int endPoint = endPts[c];
            if (endPoint < start || endPoint >= numPoints) {
                return 0;
            }
            if (!appendContourVertices(start, endPoint, x, y, on, outList)) {
                return 0;
            }
            start = endPoint + 1;
        }

        int n = outList.size();
        if (out != null) {
            if (out.length < n) {
                return n;
            }
            for (int i = 0; i < n; i++) {
                GlyphVertex dst = out[i];
                if (dst == null) {
                    dst = new GlyphVertex();
                    out[i] = dst;
                }
                GlyphVertex src = outList.get(i);
                dst.type = src.type;
                dst.x = src.x;
                dst.y = src.y;
                dst.cx = src.cx;
                dst.cy = src.cy;
                dst.cx1 = src.cx1;
                dst.cy1 = src.cy1;
            }
            for (int i = n; i < out.length; i++) {
                out[i] = null;
            }
        }
        return n;
    }

    private static final class VertexBuilder {
        private GlyphVertex[] vertices;
        private int size;
        private final boolean countOnly;
        private int lastX;
        private int lastY;

        VertexBuilder(int capacity) {
            countOnly = false;
            vertices = new GlyphVertex[Math.max(1, capacity)];
        }

        static VertexBuilder countOnly() {
            return new VertexBuilder();
        }

        private VertexBuilder() {
            countOnly = true;
        }

        int size() {
            return size;
        }

        GlyphVertex get(int index) {
            return vertices[index];
        }

        int lastX() {
            return lastX;
        }

        int lastY() {
            return lastY;
        }

        boolean add(byte type, int x, int y, int cx, int cy, int cx1, int cy1) {
            lastX = x;
            lastY = y;
            if (countOnly) {
                if (size >= MAX_GLYPH_VERTICES) {
                    return false;
                }
                size++;
                return true;
            }
            if (size == vertices.length) {
                if (vertices.length >= MAX_GLYPH_VERTICES) {
                    return false;
                }
                int newCapacity = (int) Math.min((long) MAX_GLYPH_VERTICES, (long) vertices.length << 1);
                vertices = Arrays.copyOf(vertices, newCapacity);
            }
            GlyphVertex v = vertices[size];
            if (v == null) {
                v = new GlyphVertex();
                vertices[size] = v;
            }
            v.type = type;
            v.x = x;
            v.y = y;
            v.cx = cx;
            v.cy = cy;
            v.cx1 = cx1;
            v.cy1 = cy1;
            size++;
            return true;
        }
    }

    private static boolean appendContourVertices(int start, int end, int[] x, int[] y, boolean[] on, VertexBuilder out) {
        if (start > end) {
            return false;
        }
        int i = start;
        int sx;
        int sy;
        int scx = 0;
        int scy = 0;
        int cx = 0;
        int cy = 0;
        boolean startOff = !on[i];
        boolean wasOff = false;

        if (startOff) {
            scx = x[i];
            scy = y[i];
            int next = i + 1;
            if (next > end) {
                next = start;
            }
            if (!on[next]) {
                sx = (x[i] + x[next]) >> 1;
                sy = (y[i] + y[next]) >> 1;
            } else {
                sx = x[next];
                sy = y[next];
                i++;
            }
        } else {
            sx = x[i];
            sy = y[i];
        }

        if (!out.add(GlyphVertex.STBTT_vmove, sx, sy, 0, 0, 0, 0)) {
            return false;
        }

        for (i = i + 1; i <= end; i++) {
            if (!on[i]) {
                if (wasOff) {
                    if (!out.add(GlyphVertex.STBTT_vcurve, (cx + x[i]) >> 1, (cy + y[i]) >> 1, cx, cy, 0, 0)) {
                        return false;
                    }
                }
                cx = x[i];
                cy = y[i];
                wasOff = true;
            } else {
                if (wasOff) {
                    if (!out.add(GlyphVertex.STBTT_vcurve, x[i], y[i], cx, cy, 0, 0)) {
                        return false;
                    }
                } else if (!out.add(GlyphVertex.STBTT_vline, x[i], y[i], 0, 0, 0, 0)) {
                    return false;
                }
                wasOff = false;
            }
        }

        if (startOff) {
            if (wasOff) {
                if (!out.add(GlyphVertex.STBTT_vcurve, (cx + scx) >> 1, (cy + scy) >> 1, cx, cy, 0, 0)) {
                    return false;
                }
            }
            return out.add(GlyphVertex.STBTT_vcurve, sx, sy, scx, scy, 0, 0);
        }
        if (wasOff) {
            return out.add(GlyphVertex.STBTT_vcurve, sx, sy, cx, cy, 0, 0);
        }
        return out.add(GlyphVertex.STBTT_vline, sx, sy, 0, 0, 0, 0);
    }

    private static int parseCompositeGlyphShape(StbttFontInfo info, int glyphIndex, GlyphVertex[] out, int depth) {
        ByteBuffer data = info == null ? null : info.data;
        if (data == null || info == null) {
            return 0;
        }

        int glyphOffset = getGlyphOffset(info, glyphIndex);
        int nextOffset = getGlyphOffset(info, glyphIndex + 1);
        if (glyphOffset < 0 || nextOffset < glyphOffset || nextOffset > info.glyfLength || !canReadGlyph(info, glyphOffset, 10)) {
            return 0;
        }

        int glyfBase = glyphAbsoluteOffset(info, glyphOffset);
        int glyphEnd = glyphAbsoluteOffset(info, nextOffset);
        if (glyfBase < 0 || glyphEnd < glyfBase) {
            return 0;
        }

        GlyphVertex[] parts = out == null ? null : new GlyphVertex[16];
        int partsCount = 0;

        int p = glyfBase + 10; // skip header
        boolean more = true;
        int safety = 0;
        while (more) {
            if (p > glyphEnd - 4) {
                return 0;
            }
            if (safety++ > 128) {
                return 0;
            }

            int flags = readUShort(data, p);
            int compIndex = readUShort(data, p + 2);
            p += 4;
            if (compIndex < 0 || compIndex >= info.numGlyphs) {
                return 0;
            }

            float mtx0 = 1.0f;
            float mtx1 = 0.0f;
            float mtx2 = 0.0f;
            float mtx3 = 1.0f;
            float mtx4 = 0.0f;
            float mtx5 = 0.0f;
            boolean argsAreXY = (flags & 0x0002) != 0;

            if (argsAreXY) {
                if ((flags & 0x0001) != 0) {
                    if (p > glyphEnd - 4) {
                        return 0;
                    }
                    mtx4 = readShort(data, p);
                    mtx5 = readShort(data, p + 2);
                    p += 4;
                } else {
                    if (p > glyphEnd - 2) {
                        return 0;
                    }
                    mtx4 = readSignedByte(data, p);
                    mtx5 = readSignedByte(data, p + 1);
                    p += 2;
                }
            } else {
                return 0;
            }

            if ((flags & 0x0008) != 0) {
                if (p > glyphEnd - 2) {
                    return 0;
                }
                mtx0 = readShort(data, p) / 16384f;
                mtx3 = mtx0;
                mtx1 = 0f;
                mtx2 = 0f;
                p += 2;
            } else if ((flags & 0x0040) != 0) {
                if (p > glyphEnd - 4) {
                    return 0;
                }
                mtx0 = readShort(data, p) / 16384f;
                mtx3 = readShort(data, p + 2) / 16384f;
                mtx1 = 0f;
                mtx2 = 0f;
                p += 4;
            } else if ((flags & 0x0080) != 0) {
                if (p > glyphEnd - 8) {
                    return 0;
                }
                mtx0 = readShort(data, p) / 16384f;
                mtx1 = readShort(data, p + 2) / 16384f;
                mtx2 = readShort(data, p + 4) / 16384f;
                mtx3 = readShort(data, p + 6) / 16384f;
                p += 8;
            } else {
                mtx0 = 1f;
                mtx1 = 0f;
                mtx2 = 0f;
                mtx3 = 1f;
            }

            float sx = (float) Math.sqrt(mtx0 * mtx0 + mtx1 * mtx1);
            float sy = (float) Math.sqrt(mtx2 * mtx2 + mtx3 * mtx3);

            int compCount;
            GlyphVertex[] compVerts = null;
            if (out == null) {
                compCount = parseGlyphShape(info, compIndex, null, depth);
            } else {
                int compCap = 32;
                compVerts = new GlyphVertex[compCap];
                while (true) {
                    compCount = parseGlyphShape(info, compIndex, compVerts, depth);
                    if (compCount <= compVerts.length) {
                        break;
                    }
                    long nextCap = Math.max((long) compCap * 2L, compCount);
                    if (nextCap > MAX_GLYPH_VERTICES) {
                        return 0;
                    }
                    compCap = (int) nextCap;
                    compVerts = new GlyphVertex[compCap];
                }
            }

            if (compCount > 0) {
                long neededLong = (long) partsCount + compCount;
                if (neededLong > MAX_GLYPH_VERTICES) {
                    return 0;
                }
                if (out == null) {
                    partsCount = (int) neededLong;
                } else {
                    int needed = (int) neededLong;
                    if (parts.length < needed) {
                        int newLength = (int) Math.min((long) MAX_GLYPH_VERTICES, Math.max((long) parts.length * 2L, neededLong));
                        parts = Arrays.copyOf(parts, newLength);
                    }
                    for (int i = 0; i < compCount; i++) {
                        GlyphVertex src = compVerts[i];
                        if (src == null) {
                            return 0;
                        }

                        int x = src.x;
                        int y = src.y;
                        int cx = src.cx;
                        int cy = src.cy;
                        int cx1 = src.cx1;
                        int cy1 = src.cy1;

                        float transformedX = sx * (mtx0 * x + mtx2 * y + mtx4);
                        float transformedY = sy * (mtx1 * x + mtx3 * y + mtx5);
                        float transformedCx = sx * (mtx0 * cx + mtx2 * cy + mtx4);
                        float transformedCy = sy * (mtx1 * cx + mtx3 * cy + mtx5);
                        if (!validGlyphCoord(transformedX) || !validGlyphCoord(transformedY)
                                || !validGlyphCoord(transformedCx) || !validGlyphCoord(transformedCy)) {
                            return 0;
                        }
                        int outX = (int) transformedX;
                        int outY = (int) transformedY;
                        int outCx = (int) transformedCx;
                        int outCy = (int) transformedCy;
                        int outCx1 = cx1;
                        int outCy1 = cy1;

                        int dstIndex = partsCount + i;
                        GlyphVertex dst = parts[dstIndex];
                        if (dst == null) {
                            dst = new GlyphVertex();
                            parts[dstIndex] = dst;
                        }
                        dst.type = src.type;
                        dst.x = outX;
                        dst.y = outY;
                        dst.cx = outCx;
                        dst.cy = outCy;
                        dst.cx1 = outCx1;
                        dst.cy1 = outCy1;
                    }
                    partsCount += compCount;
                }
            }

            if ((flags & 0x20) == 0) {
                more = false;
            }
        }

        int n = partsCount;
        if (out != null) {
            if (out.length < n) {
                return n;
            }
            for (int i = 0; i < n; i++) {
                GlyphVertex d = out[i];
                if (d == null) {
                    d = new GlyphVertex();
                    out[i] = d;
                }
                GlyphVertex s = parts[i];
                if (s == null) {
                    return 0;
                }
                d.type = s.type;
                d.x = s.x;
                d.y = s.y;
                d.cx = s.cx;
                d.cy = s.cy;
                d.cx1 = s.cx1;
                d.cy1 = s.cy1;
            }
            for (int i = n; i < out.length; i++) {
                out[i] = null;
            }
        }

        return n;
    }

    private static final class CsCtx {
        final boolean bounds;
        final GlyphVertex[] vertices;
        boolean started;
        float firstX;
        float firstY;
        float x;
        float y;
        int minX;
        int maxX;
        int minY;
        int maxY;
        int numVertices;
        boolean overflow;

        CsCtx(boolean bounds, GlyphVertex[] vertices) {
            this.bounds = bounds;
            this.vertices = vertices;
        }
    }

    private static void trackVertex(CsCtx c, int x, int y) {
        if (x > c.maxX || !c.started) c.maxX = x;
        if (y > c.maxY || !c.started) c.maxY = y;
        if (x < c.minX || !c.started) c.minX = x;
        if (y < c.minY || !c.started) c.minY = y;
        c.started = true;
    }

    private static void csctxV(CsCtx c, byte type, int x, int y, int cx, int cy, int cx1, int cy1) {
        if (c.overflow || c.numVertices >= MAX_GLYPH_VERTICES) {
            c.overflow = true;
            return;
        }
        if (c.bounds) {
            trackVertex(c, x, y);
            if (type == GlyphVertex.STBTT_vcubic) {
                trackVertex(c, cx, cy);
                trackVertex(c, cx1, cy1);
            }
        } else if (c.vertices == null) {
            // Count-only pass: mirror stb_truetype's first Type2 pass without
            // paying the bounding-box work used by glyph-info queries.
        } else if (c.vertices != null && c.numVertices < c.vertices.length) {
            GlyphVertex v = c.vertices[c.numVertices];
            if (v == null) {
                v = new GlyphVertex();
                c.vertices[c.numVertices] = v;
            }
            v.type = type;
            v.x = x;
            v.y = y;
            v.cx = cx;
            v.cy = cy;
            v.cx1 = cx1;
            v.cy1 = cy1;
        } else {
            c.overflow = true;
            return;
        }
        c.numVertices++;
    }

    private static void csctxCloseShape(CsCtx c) {
        if (c.firstX != c.x || c.firstY != c.y) {
            csctxV(c, GlyphVertex.STBTT_vline, (int) c.firstX, (int) c.firstY, 0, 0, 0, 0);
        }
    }

    private static void csctxRMoveTo(CsCtx c, float dx, float dy) {
        csctxCloseShape(c);
        c.firstX = c.x = c.x + dx;
        c.firstY = c.y = c.y + dy;
        csctxV(c, GlyphVertex.STBTT_vmove, (int) c.x, (int) c.y, 0, 0, 0, 0);
    }

    private static void csctxRLineTo(CsCtx c, float dx, float dy) {
        c.x += dx;
        c.y += dy;
        csctxV(c, GlyphVertex.STBTT_vline, (int) c.x, (int) c.y, 0, 0, 0, 0);
    }

    private static void csctxRCCurveTo(CsCtx c, float dx1, float dy1, float dx2, float dy2, float dx3, float dy3) {
        float cx1 = c.x + dx1;
        float cy1 = c.y + dy1;
        float cx2 = cx1 + dx2;
        float cy2 = cy1 + dy2;
        c.x = cx2 + dx3;
        c.y = cy2 + dy3;
        csctxV(c, GlyphVertex.STBTT_vcubic, (int) c.x, (int) c.y, (int) cx1, (int) cy1, (int) cx2, (int) cy2);
    }

    private static StbttCffBuffer cidGetGlyphSubrs(StbttFontInfo info, int glyphIndex) {
        StbttCffBuffer fdselect = cffCopy(info.fdselect);
        int fdselector = -1;
        int fmt = cffGet8(fdselect);
        if (fmt == 0) {
            if (!cffCanRead(fdselect, 1 + glyphIndex, 1)) {
                return cffEmpty();
            }
            cffSeek(fdselect, 1 + glyphIndex);
            fdselector = cffGet8(fdselect);
        } else if (fmt == 3) {
            if (!cffCanRead(fdselect, fdselect.cursor, 4)) {
                return cffEmpty();
            }
            int nranges = cffGet16(fdselect);
            int start = cffGet16(fdselect);
            for (int i = 0; i < nranges; i++) {
                if (!cffCanRead(fdselect, fdselect.cursor, 3)) {
                    return cffEmpty();
                }
                int v = cffGet8(fdselect);
                int end = cffGet16(fdselect);
                if (end < start) {
                    return cffEmpty();
                }
                if (glyphIndex >= start && glyphIndex < end) {
                    fdselector = v;
                    break;
                }
                start = end;
            }
        }
        if (fdselector < 0) {
            return cffEmpty();
        }
        if (fdselector >= cffIndexCount(info.fontdicts)) {
            return cffEmpty();
        }
        return getSubrs(info.cff, cffIndexGet(info.fontdicts, fdselector));
    }

    private static boolean runCharstring(StbttFontInfo info, int glyphIndex, CsCtx c) {
        boolean inHeader = true;
        boolean hasSubrs = false;
        int maskbits = 0;
        int subrStackHeight = 0;
        int sp = 0;
        float[] s = new float[48];
        StbttCffBuffer[] subrStack = new StbttCffBuffer[10];
        StbttCffBuffer subrs = info.subrs;
        StbttCffBuffer b = cffIndexGet(info.charstrings, glyphIndex);
        if (!cffHasData(b)) {
            return false;
        }

        while (b.cursor < b.size) {
            int i = 0;
            boolean clearStack = true;
            int b0 = cffGet8(b);
            switch (b0) {
                case 0x13:
                case 0x14:
                    if (inHeader) {
                        maskbits += sp / 2;
                    }
                    inHeader = false;
                    cffSkip(b, (maskbits + 7) / 8);
                    break;
                case 0x01:
                case 0x03:
                case 0x12:
                case 0x17:
                    maskbits += sp / 2;
                    break;
                case 0x15:
                    inHeader = false;
                    if (sp < 2) return false;
                    csctxRMoveTo(c, s[sp - 2], s[sp - 1]);
                    break;
                case 0x04:
                    inHeader = false;
                    if (sp < 1) return false;
                    csctxRMoveTo(c, 0, s[sp - 1]);
                    break;
                case 0x16:
                    inHeader = false;
                    if (sp < 1) return false;
                    csctxRMoveTo(c, s[sp - 1], 0);
                    break;
                case 0x05:
                    if (sp < 2) return false;
                    for (; i + 1 < sp; i += 2) {
                        csctxRLineTo(c, s[i], s[i + 1]);
                    }
                    break;
                case 0x07:
                    if (sp < 1) return false;
                    while (true) {
                        if (i >= sp) break;
                        csctxRLineTo(c, 0, s[i++]);
                        if (i >= sp) break;
                        csctxRLineTo(c, s[i++], 0);
                    }
                    break;
                case 0x06:
                    if (sp < 1) return false;
                    while (true) {
                        if (i >= sp) break;
                        csctxRLineTo(c, s[i++], 0);
                        if (i >= sp) break;
                        csctxRLineTo(c, 0, s[i++]);
                    }
                    break;
                case 0x1F:
                    if (sp < 4) return false;
                    while (true) {
                        if (i + 3 >= sp) break;
                        csctxRCCurveTo(c, s[i], 0, s[i + 1], s[i + 2], (sp - i == 5) ? s[i + 4] : 0.0f, s[i + 3]);
                        i += 4;
                        if (i + 3 >= sp) break;
                        csctxRCCurveTo(c, 0, s[i], s[i + 1], s[i + 2], s[i + 3], (sp - i == 5) ? s[i + 4] : 0.0f);
                        i += 4;
                    }
                    break;
                case 0x1E:
                    if (sp < 4) return false;
                    while (true) {
                        if (i + 3 >= sp) break;
                        csctxRCCurveTo(c, 0, s[i], s[i + 1], s[i + 2], s[i + 3], (sp - i == 5) ? s[i + 4] : 0.0f);
                        i += 4;
                        if (i + 3 >= sp) break;
                        csctxRCCurveTo(c, s[i], 0, s[i + 1], s[i + 2], (sp - i == 5) ? s[i + 4] : 0.0f, s[i + 3]);
                        i += 4;
                    }
                    break;
                case 0x08:
                    if (sp < 6) return false;
                    for (; i + 5 < sp; i += 6) {
                        csctxRCCurveTo(c, s[i], s[i + 1], s[i + 2], s[i + 3], s[i + 4], s[i + 5]);
                    }
                    break;
                case 0x18:
                    if (sp < 8) return false;
                    for (; i + 5 < sp - 2; i += 6) {
                        csctxRCCurveTo(c, s[i], s[i + 1], s[i + 2], s[i + 3], s[i + 4], s[i + 5]);
                    }
                    if (i + 1 >= sp) return false;
                    csctxRLineTo(c, s[i], s[i + 1]);
                    break;
                case 0x19:
                    if (sp < 8) return false;
                    for (; i + 1 < sp - 6; i += 2) {
                        csctxRLineTo(c, s[i], s[i + 1]);
                    }
                    if (i + 5 >= sp) return false;
                    csctxRCCurveTo(c, s[i], s[i + 1], s[i + 2], s[i + 3], s[i + 4], s[i + 5]);
                    break;
                case 0x1A:
                case 0x1B: {
                    if (sp < 4) return false;
                    float f = 0.0f;
                    if ((sp & 1) != 0) {
                        f = s[i++];
                    }
                    for (; i + 3 < sp; i += 4) {
                        if (b0 == 0x1B) {
                            csctxRCCurveTo(c, s[i], f, s[i + 1], s[i + 2], s[i + 3], 0.0f);
                        } else {
                            csctxRCCurveTo(c, f, s[i], s[i + 1], s[i + 2], 0.0f, s[i + 3]);
                        }
                        f = 0.0f;
                    }
                    break;
                }
                case 0x0A:
                    if (!hasSubrs) {
                        if (cffHasData(info.fdselect)) {
                            subrs = cidGetGlyphSubrs(info, glyphIndex);
                        }
                        hasSubrs = true;
                    }
                case 0x1D:
                    if (sp < 1) return false;
                    int subrIndex = (int) s[--sp];
                    if (subrStackHeight >= subrStack.length) return false;
                    subrStack[subrStackHeight++] = b;
                    b = getSubr(b0 == 0x0A ? subrs : info.gsubrs, subrIndex);
                    if (!cffHasData(b)) return false;
                    cffSeek(b, 0);
                    clearStack = false;
                    break;
                case 0x0B:
                    if (subrStackHeight <= 0) return false;
                    b = subrStack[--subrStackHeight];
                    clearStack = false;
                    break;
                case 0x0E:
                    csctxCloseShape(c);
                    return !c.overflow;
                case 0x0C: {
                    int b1 = cffGet8(b);
                    float dx1;
                    float dx2;
                    float dx3;
                    float dx4;
                    float dx5;
                    float dx6;
                    float dy1;
                    float dy2;
                    float dy3;
                    float dy4;
                    float dy5;
                    float dy6;
                    switch (b1) {
                        case 0x22:
                            if (sp < 7) return false;
                            dx1 = s[0];
                            dx2 = s[1];
                            dy2 = s[2];
                            dx3 = s[3];
                            dx4 = s[4];
                            dx5 = s[5];
                            dx6 = s[6];
                            csctxRCCurveTo(c, dx1, 0, dx2, dy2, dx3, 0);
                            csctxRCCurveTo(c, dx4, 0, dx5, -dy2, dx6, 0);
                            break;
                        case 0x23:
                            if (sp < 13) return false;
                            dx1 = s[0];
                            dy1 = s[1];
                            dx2 = s[2];
                            dy2 = s[3];
                            dx3 = s[4];
                            dy3 = s[5];
                            dx4 = s[6];
                            dy4 = s[7];
                            dx5 = s[8];
                            dy5 = s[9];
                            dx6 = s[10];
                            dy6 = s[11];
                            csctxRCCurveTo(c, dx1, dy1, dx2, dy2, dx3, dy3);
                            csctxRCCurveTo(c, dx4, dy4, dx5, dy5, dx6, dy6);
                            break;
                        case 0x24:
                            if (sp < 9) return false;
                            dx1 = s[0];
                            dy1 = s[1];
                            dx2 = s[2];
                            dy2 = s[3];
                            dx3 = s[4];
                            dx4 = s[5];
                            dx5 = s[6];
                            dy5 = s[7];
                            dx6 = s[8];
                            csctxRCCurveTo(c, dx1, dy1, dx2, dy2, dx3, 0);
                            csctxRCCurveTo(c, dx4, 0, dx5, dy5, dx6, -(dy1 + dy2 + dy5));
                            break;
                        case 0x25:
                            if (sp < 11) return false;
                            dx1 = s[0];
                            dy1 = s[1];
                            dx2 = s[2];
                            dy2 = s[3];
                            dx3 = s[4];
                            dy3 = s[5];
                            dx4 = s[6];
                            dy4 = s[7];
                            dx5 = s[8];
                            dy5 = s[9];
                            dx6 = dy6 = s[10];
                            float dx = dx1 + dx2 + dx3 + dx4 + dx5;
                            float dy = dy1 + dy2 + dy3 + dy4 + dy5;
                            if (Math.abs(dx) > Math.abs(dy)) {
                                dy6 = -dy;
                            } else {
                                dx6 = -dx;
                            }
                            csctxRCCurveTo(c, dx1, dy1, dx2, dy2, dx3, dy3);
                            csctxRCCurveTo(c, dx4, dy4, dx5, dy5, dx6, dy6);
                            break;
                        default:
                            return false;
                    }
                    break;
                }
                default:
                    if (b0 != 255 && b0 != 28 && b0 < 32) {
                        return false;
                    }
                    float f;
                    if (b0 == 255) {
                        f = (float) cffGet32(b) / 65536.0f;
                    } else {
                        cffSkip(b, -1);
                        f = (float) cffInt(b);
                    }
                    if (sp >= s.length) return false;
                    s[sp++] = f;
                    clearStack = false;
                    break;
            }
            if (c.overflow) {
                return false;
            }
            if (clearStack) {
                sp = 0;
            }
        }
        return false;
    }

    private static int parseGlyphShapeT2(StbttFontInfo info, int glyphIndex, GlyphVertex[] out) {
        if (info == null || !info.isInitialized() || glyphIndex < 0 || glyphIndex >= info.cffCharstringCount) {
            return 0;
        }
        CsCtx countCtx = new CsCtx(false, null);
        if (!runCharstring(info, glyphIndex, countCtx)) {
            return 0;
        }
        if (countCtx.numVertices > MAX_GLYPH_VERTICES) {
            return 0;
        }
        if (out == null || out.length < countCtx.numVertices) {
            return countCtx.numVertices;
        }
        CsCtx outputCtx = new CsCtx(false, out);
        if (!runCharstring(info, glyphIndex, outputCtx)) {
            return 0;
        }
        for (int i = outputCtx.numVertices; i < out.length; i++) {
            out[i] = null;
        }
        return outputCtx.numVertices;
    }

    private static int getGlyphInfoT2(StbttFontInfo info, int glyphIndex, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (info == null || !info.isInitialized() || glyphIndex < 0 || glyphIndex >= info.cffCharstringCount) {
            if (x0 != null) x0.set(0);
            if (y0 != null) y0.set(0);
            if (x1 != null) x1.set(0);
            if (y1 != null) y1.set(0);
            return 0;
        }
        CsCtx ctx = new CsCtx(true, null);
        boolean ok = runCharstring(info, glyphIndex, ctx);
        if (x0 != null) x0.set(ok ? ctx.minX : 0);
        if (y0 != null) y0.set(ok ? ctx.minY : 0);
        if (x1 != null) x1.set(ok ? ctx.maxX : 0);
        if (y1 != null) y1.set(ok ? ctx.maxY : 0);
        return ok ? ctx.numVertices : 0;
    }

    private static int getGlyphInfoT2(StbttFontInfo info, int glyphIndex, int[] out) {
        if (out == null || out.length < 4 || info == null || !info.isInitialized() || glyphIndex < 0 || glyphIndex >= info.cffCharstringCount) {
            if (out != null && out.length >= 4) {
                out[0] = 0;
                out[1] = 0;
                out[2] = 0;
                out[3] = 0;
            }
            return 0;
        }
        CsCtx ctx = new CsCtx(true, null);
        boolean ok = runCharstring(info, glyphIndex, ctx);
        out[0] = ok ? ctx.minX : 0;
        out[1] = ok ? ctx.minY : 0;
        out[2] = ok ? ctx.maxX : 0;
        out[3] = ok ? ctx.maxY : 0;
        return ok ? ctx.numVertices : 0;
    }

    public static int stbtt_GetKerningTableLength(StbttFontInfo info) {
        if (info == null || !info.isInitialized() || !canRead(info.data, info.kernOffset, 18)) {
            return 0;
        }
        if (readUShort(info.data, info.kernOffset + 2) < 1) {
            return 0;
        }
        if (readUShort(info.data, info.kernOffset + 8) != 1) {
            return 0;
        }
        int nPairs = readUShort(info.data, info.kernOffset + 10);
        int pairBase = checkedOffset(info.kernOffset, 18);
        return canRead(info.data, pairBase, (int) Math.min(Integer.MAX_VALUE, (long) nPairs * 6L)) ? nPairs : 0;
    }

    public static int stbtt_GetKerningTable(StbttFontInfo info, StbttKerningEntry[] table, int tableLength) {
        if (info == null || !info.isInitialized() || tableLength <= 0 || table == null || !canRead(info.data, info.kernOffset, 18)) {
            return 0;
        }
        if (readUShort(info.data, info.kernOffset + 2) < 1) {
            return 0;
        }
        if (readUShort(info.data, info.kernOffset + 8) != 1) {
            return 0;
        }
        int length = Math.min(tableLength, readUShort(info.data, info.kernOffset + 10));
        int pairBase = checkedOffset(info.kernOffset, 18);
        for (int i = 0; i < length; i++) {
            int rec = checkedOffset(pairBase, 6L * i);
            if (!canRead(info.data, rec, 6)) {
                return i;
            }
            StbttKerningEntry entry = table[i];
            if (entry == null) {
                entry = new StbttKerningEntry();
                table[i] = entry;
            }
            entry.glyph1 = readUShort(info.data, rec);
            entry.glyph2 = readUShort(info.data, rec + 2);
            entry.advance = readShort(info.data, rec + 4);
        }
        return length;
    }

    public static int stbtt_GetGlyphSDFSize(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width == null && height == null && xoff == null && yoff == null) {
            if (!Float.isFinite(pixelDistScale)) {
                return 0;
            }
            return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scale, scale, 0f, 0f, padding, 0);
        }
        if (width != null && height != null && xoff != null && yoff != null) {
            return stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                    width, height, xoff, yoff, xoff, yoff, width, height);
        }
        return stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_GetGlyphSDFSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue,
                                                      float pixelDistScale, int strideInBytes,
                                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width == null && height == null && xoff == null && yoff == null) {
            if (!Float.isFinite(pixelDistScale)) {
                return 0;
            }
            return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scale, scale, 0f, 0f, padding, strideInBytes);
        }
        if (width != null && height != null && xoff != null && yoff != null) {
            return stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale, strideInBytes,
                    width, height, xoff, yoff, xoff, yoff, width, height);
        }
        return stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale, strideInBytes,
                width, height, xoff, yoff, new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_GetGlyphSDFSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue,
                                                      float pixelDistScale, int strideInBytes,
                                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        AtomicInteger localWidth = width != null ? width : new AtomicInteger();
        AtomicInteger localHeight = height != null ? height : new AtomicInteger();
        AtomicInteger localXoff = xoff != null ? xoff : new AtomicInteger();
        AtomicInteger localYoff = yoff != null ? yoff : new AtomicInteger();
        int tightSize = stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                localWidth, localHeight, localXoff, localYoff, tempX0, tempY0, tempX1, tempY1);
        if (tightSize <= 0) {
            return 0;
        }
        int w = localWidth.get();
        int h = localHeight.get();
        int stride = strideInBytes <= 0 ? w : strideInBytes;
        long size = h <= 0 ? 0 : (long) (h - 1) * stride + w;
        if (stride < w || size < 0 || size > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        if (width != null) width.set(localWidth.get());
        if (height != null) height.set(localHeight.get());
        if (xoff != null) xoff.set(localXoff.get());
        if (yoff != null) yoff.set(localYoff.get());
        return (int) size;
    }

    public static int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                       float shiftX, float shiftY,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width == null && height == null && xoff == null && yoff == null) {
            return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scaleX, scaleY, shiftX, shiftY, 0, 0);
        }
        if (width != null && height != null && xoff != null && yoff != null) {
            return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, 0,
                    width, height, xoff, yoff, xoff, yoff, width, height);
        }
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                       float shiftX, float shiftY, int strideInBytes,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width == null && height == null && xoff == null && yoff == null) {
            return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scaleX, scaleY, shiftX, shiftY, 0, strideInBytes);
        }
        if (width != null && height != null && xoff != null && yoff != null) {
            return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                    width, height, xoff, yoff, xoff, yoff, width, height);
        }
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                       float shiftX, float shiftY,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, 0,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                       float shiftX, float shiftY, int strideInBytes,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        if (info == null || !info.isInitialized() || glyph < 0 || scaleX == 0f || scaleY == 0f
                || !Float.isFinite(scaleX) || !Float.isFinite(scaleY)
                || tempX0 == null || tempY0 == null || tempX1 == null || tempY1 == null) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, tempX0, tempY0, tempX1, tempY1);
        long wLong = (long) tempX1.get() - tempX0.get();
        long hLong = (long) tempY1.get() - tempY0.get();
        long strideLong = strideInBytes <= 0 ? wLong : strideInBytes;
        long size = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || strideLong < wLong || strideLong > Integer.MAX_VALUE || size < 0 || size > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        if (width != null) width.set((int) wLong);
        if (height != null) height.set((int) hLong);
        if (xoff != null) xoff.set(tempX0.get());
        if (yoff != null) yoff.set(tempY0.get());
        return (int) size;
    }

    public static int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                           float shiftX, float shiftY) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, 0);
    }

    public static int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                           float shiftX, float shiftY, int strideInBytes) {
        return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scaleX, scaleY, shiftX, shiftY, 0, strideInBytes);
    }

    public static int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                           float shiftX, float shiftY,
                                                           AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, 0,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                           float shiftX, float shiftY, int strideInBytes,
                                                           AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                null, null, null, null, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f, width, height, xoff, yoff);
    }

    public static int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f, strideInBytes,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f);
    }

    public static int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f, strideInBytes);
    }

    public static int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, 0f, 0f, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                          float shiftX, float shiftY,
                                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                          float shiftX, float shiftY, int strideInBytes,
                                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                strideInBytes, width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                          float shiftX, float shiftY,
                                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                          float shiftX, float shiftY, int strideInBytes,
                                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                               float shiftX, float shiftY) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY);
    }

    public static int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                               float shiftX, float shiftY, int strideInBytes) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                strideInBytes);
    }

    public static int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                               float shiftX, float shiftY,
                                                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                               float shiftX, float shiftY, int strideInBytes,
                                                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphBitmapByteSizeSubpixel(info, stbtt_FindGlyphIndex(info, codepoint), scaleX, scaleY, shiftX, shiftY,
                strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f, width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY, int strideInBytes,
                                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f, strideInBytes,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY, int strideInBytes,
                                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY) {
        return stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f);
    }

    public static int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                       int strideInBytes) {
        return stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f, strideInBytes);
    }

    public static int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                       int strideInBytes,
                                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, 0f, 0f, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphSDFSize(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                           AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        if (info == null || !info.isInitialized() || glyph < 0 || scale == 0f || !Float.isFinite(scale)
                || padding < 0 || !Float.isFinite(pixelDistScale)
                || tempX0 == null || tempY0 == null || tempX1 == null || tempY1 == null) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scale, scale, 0f, 0f, tempX0, tempY0, tempX1, tempY1);
        if (tempX0.get() == tempX1.get() || tempY0.get() == tempY1.get()) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        long x0Long = (long) tempX0.get() - padding;
        long y0Long = (long) tempY0.get() - padding;
        long x1Long = (long) tempX1.get() + padding;
        long y1Long = (long) tempY1.get() + padding;
        long wLong = x1Long - x0Long;
        long hLong = y1Long - y0Long;
        long size = wLong * hLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || x0Long < Integer.MIN_VALUE || x0Long > Integer.MAX_VALUE
                || y0Long < Integer.MIN_VALUE || y0Long > Integer.MAX_VALUE
                || x1Long < Integer.MIN_VALUE || x1Long > Integer.MAX_VALUE
                || y1Long < Integer.MIN_VALUE || y1Long > Integer.MAX_VALUE
                || size < 0 || size > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        if (width != null) width.set((int) wLong);
        if (height != null) height.set((int) hLong);
        if (xoff != null) xoff.set((int) x0Long);
        if (yoff != null) yoff.set((int) y0Long);
        return (int) size;
    }

    public static int stbtt_GetCodepointSDFSize(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                float pixelDistScale, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphSDFSize(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointSDFSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                         float pixelDistScale, int strideInBytes,
                                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphSDFSizeWithStride(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue,
                pixelDistScale, strideInBytes, width, height, xoff, yoff);
    }

    public static int stbtt_GetCodepointSDFSize(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                float pixelDistScale, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFSize(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointSDFSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                         float pixelDistScale, int strideInBytes,
                                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFSizeWithStride(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue,
                pixelDistScale, strideInBytes, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    private static void clearSDFRefs(AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (width != null) width.set(0);
        if (height != null) height.set(0);
        if (xoff != null) xoff.set(0);
        if (yoff != null) yoff.set(0);
    }

    public static int stbtt_GetGlyphSDFPrecomputeSize(StbttFontInfo info, int glyph) {
        return stbtt_GetGlyphShapeCount(info, glyph);
    }

    public static int stbtt_GetCodepointSDFPrecomputeSize(StbttFontInfo info, int codepoint) {
        return stbtt_GetGlyphSDFPrecomputeSize(info, stbtt_FindGlyphIndex(info, codepoint));
    }

    public static int stbtt_GetBitmapByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1) {
        return stbtt_GetBitmapByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, 0);
    }

    public static int stbtt_GetBitmapByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1,
                                                               int strideInBytes) {
        return stbtt_GetBitmapSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes,
                null, null, null, null);
    }

    public static int stbtt_GetBitmapSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1,
                                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetBitmapSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, 0,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetBitmapSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1,
                                                           int strideInBytes,
                                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        long wLong = (long) boxX1 - boxX0;
        long hLong = (long) boxY1 - boxY0;
        long strideLong = strideInBytes <= 0 ? wLong : strideInBytes;
        long size = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || strideLong < wLong || strideLong > Integer.MAX_VALUE || size < 0 || size > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        if (width != null) width.set((int) wLong);
        if (height != null) height.set((int) hLong);
        if (xoff != null) xoff.set(boxX0);
        if (yoff != null) yoff.set(boxY0);
        return (int) size;
    }

    public static int stbtt_GetGlyphSDFByteSize(StbttFontInfo info, float scale, int glyph, int padding,
                                                int onedgeValue, float pixelDistScale) {
        return stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale, 0);
    }

    public static int stbtt_GetGlyphSDFByteSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding,
                                                          int onedgeValue, float pixelDistScale, int strideInBytes) {
        if (!Float.isFinite(pixelDistScale)) {
            return 0;
        }
        return stbtt_GetGlyphBoxByteSizeNoRefs(info, glyph, scale, scale, 0f, 0f, padding, strideInBytes);
    }

    public static int stbtt_GetGlyphSDFByteSize(StbttFontInfo info, float scale, int glyph, int padding,
                                                int onedgeValue, float pixelDistScale,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale, 0,
                tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetGlyphSDFByteSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding,
                                                          int onedgeValue, float pixelDistScale, int strideInBytes,
                                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale, strideInBytes,
                null, null, null, null, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointSDFByteSize(StbttFontInfo info, float scale, int codepoint, int padding,
                                                    int onedgeValue, float pixelDistScale) {
        return stbtt_GetGlyphSDFByteSize(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue,
                pixelDistScale);
    }

    public static int stbtt_GetCodepointSDFByteSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding,
                                                              int onedgeValue, float pixelDistScale, int strideInBytes) {
        return stbtt_GetGlyphSDFByteSizeWithStride(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding,
                onedgeValue, pixelDistScale, strideInBytes);
    }

    public static int stbtt_GetCodepointSDFByteSize(StbttFontInfo info, float scale, int codepoint, int padding,
                                                    int onedgeValue, float pixelDistScale,
                                                    AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFByteSize(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue,
                pixelDistScale, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_GetCodepointSDFByteSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding,
                                                              int onedgeValue, float pixelDistScale, int strideInBytes,
                                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return stbtt_GetGlyphSDFByteSizeWithStride(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding,
                onedgeValue, pixelDistScale, strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public static int stbtt_PrecomputeGlyphSDFEdges(GlyphVertex[] vertices, int numVertices, float scale, float[] sdfPrecompute) {
        if (vertices == null || numVertices <= 0 || numVertices > vertices.length
                || scale == 0f || !Float.isFinite(scale) || sdfPrecompute == null || sdfPrecompute.length < numVertices) {
            return 0;
        }
        precomputeSDFEdges(vertices, numVertices, scale, -scale, sdfPrecompute);
        return 1;
    }

    public static int stbtt_GetSDFByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding) {
        return stbtt_GetSDFByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, 0);
    }

    public static int stbtt_GetSDFByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                                            int strideInBytes) {
        return stbtt_GetSDFSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, strideInBytes,
                null, null, null, null);
    }

    public static int stbtt_GetSDFSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetSDFSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, 0,
                width, height, xoff, yoff);
    }

    public static int stbtt_GetSDFSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                                        int strideInBytes,
                                                        AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        if (padding < 0 || boxX0 == boxX1 || boxY0 == boxY1) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        long x0Long = (long) boxX0 - padding;
        long y0Long = (long) boxY0 - padding;
        long x1Long = (long) boxX1 + padding;
        long y1Long = (long) boxY1 + padding;
        long wLong = x1Long - x0Long;
        long hLong = y1Long - y0Long;
        long strideLong = strideInBytes <= 0 ? wLong : strideInBytes;
        long size = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || x0Long < Integer.MIN_VALUE || x0Long > Integer.MAX_VALUE
                || y0Long < Integer.MIN_VALUE || y0Long > Integer.MAX_VALUE
                || x1Long < Integer.MIN_VALUE || x1Long > Integer.MAX_VALUE
                || y1Long < Integer.MIN_VALUE || y1Long > Integer.MAX_VALUE
                || strideLong < wLong || strideLong > Integer.MAX_VALUE || size < 0 || size > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return 0;
        }
        if (width != null) width.set((int) wLong);
        if (height != null) height.set((int) hLong);
        if (xoff != null) xoff.set((int) x0Long);
        if (yoff != null) yoff.set((int) y0Long);
        return (int) size;
    }

    public static int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                         float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                         AtomicInteger xoff, AtomicInteger yoff) {
        int nVerts = stbtt_GetGlyphShapeCount(info, glyph);
        if (nVerts <= 0) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        return stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, new GlyphVertex[nVerts], new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(),
                new float[3], new float[nVerts]);
    }

    public static int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                         float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                         AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                         float[] sdfRoots) {
        return stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, null);
    }

    public static int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                         float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                         AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                         float[] sdfRoots, float[] sdfPrecompute) {
        if (info == null || !info.isInitialized() || output == null || outW <= 0 || outH <= 0
                || scale == 0f || !Float.isFinite(scale) || padding < 0 || !Float.isFinite(pixelDistScale)
                || vertices == null || tempX0 == null || tempY0 == null || tempX1 == null || tempY1 == null
                || sdfRoots == null || sdfRoots.length < 3) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }

        stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scale, scale, 0f, 0f, tempX0, tempY0, tempX1, tempY1);
        if (tempX0.get() == tempX1.get() || tempY0.get() == tempY1.get()) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        return makeGlyphSDFWithBox(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                                  float[] sdfRoots) {
        return stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, null);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  int boxX0, int boxY0, int boxX1, int boxY1,
                                                  float[] sdfRoots) {
        return stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, null, false);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                                  float[] sdfRoots, float[] sdfPrecompute) {
        return stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute, false);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  int boxX0, int boxY0, int boxX1, int boxY1,
                                                  float[] sdfRoots, float[] sdfPrecompute) {
        return stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute, false);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  int boxX0, int boxY0, int boxX1, int boxY1,
                                                  float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        if (output == null || outW <= 0 || outH <= 0 || scale == 0f || !Float.isFinite(scale)
                || padding < 0 || !Float.isFinite(pixelDistScale) || vertices == null || numVertices <= 0
                || numVertices > vertices.length || sdfRoots == null || sdfRoots.length < 3) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        if (boxX0 == boxX1 || boxY0 == boxY1) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        return makeSDFWithShapeAndBox(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute,
                sdfPrecomputeReady);
    }

    public static int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                                  float scale, int padding, int onedgeValue, float pixelDistScale,
                                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                                  AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                                  float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        if (output == null || outW <= 0 || outH <= 0 || scale == 0f || !Float.isFinite(scale)
                || padding < 0 || !Float.isFinite(pixelDistScale) || vertices == null || numVertices <= 0
                || numVertices > vertices.length || boxX0 == null || boxY0 == null || boxX1 == null || boxY1 == null
                || sdfRoots == null || sdfRoots.length < 3) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        if (boxX0.get() == boxX1.get() || boxY0.get() == boxY1.get()) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        return makeSDFWithShapeAndBox(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0.get(), boxY0.get(), boxX1.get(), boxY1.get(), sdfRoots, sdfPrecompute,
                sdfPrecomputeReady);
    }

    private static int makeGlyphSDFWithBox(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                           AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                           float[] sdfRoots, float[] sdfPrecompute) {
        int nVerts = stbtt_GetGlyphShape(info, glyph, vertices);
        if (nVerts <= 0 || nVerts > vertices.length) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }
        return makeSDFWithShapeAndBox(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, nVerts, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute, false);
    }

    private static int makeSDFWithShapeAndBox(ByteBuffer output, int outW, int outH, int outStride,
                                              float scale, int padding, int onedgeValue, float pixelDistScale,
                                              AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int nVerts,
                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                              float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        return makeSDFWithShapeAndBox(output, outW, outH, outStride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, nVerts, tempX0.get(), tempY0.get(), tempX1.get(), tempY1.get(),
                sdfRoots, sdfPrecompute, sdfPrecomputeReady);
    }

    private static int makeSDFWithShapeAndBox(ByteBuffer output, int outW, int outH, int outStride,
                                              float scale, int padding, int onedgeValue, float pixelDistScale,
                                              AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int nVerts,
                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                              float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        long x0Long = (long) boxX0 - padding;
        long y0Long = (long) boxY0 - padding;
        long x1Long = (long) boxX1 + padding;
        long y1Long = (long) boxY1 + padding;
        long wLong = x1Long - x0Long;
        long hLong = y1Long - y0Long;
        long strideLong = outStride <= 0 ? outW : outStride;
        long required = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > outW || hLong > outH || strideLong < outW
                || x0Long < Integer.MIN_VALUE || x0Long > Integer.MAX_VALUE
                || y0Long < Integer.MIN_VALUE || y0Long > Integer.MAX_VALUE
                || x1Long < Integer.MIN_VALUE || x1Long > Integer.MAX_VALUE
                || y1Long < Integer.MIN_VALUE || y1Long > Integer.MAX_VALUE
                || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || strideLong > Integer.MAX_VALUE || required < 0 || required > Integer.MAX_VALUE) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }

        ByteBuffer target = writableSlice(output);
        if (target.limit() < required) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }

        if ((sdfPrecomputeReady && sdfPrecompute == null) || (sdfPrecompute != null && sdfPrecompute.length < nVerts)) {
            clearSDFRefs(null, null, xoff, yoff);
            return 0;
        }

        int x0 = (int) x0Long;
        int y0 = (int) y0Long;
        int x1 = (int) x1Long;
        int y1 = (int) y1Long;
        int stride = (int) strideLong;
        float scaleX = scale;
        float scaleY = -scale;
        if (!sdfPrecomputeReady) {
            precomputeSDFEdges(vertices, nVerts, scaleX, scaleY, sdfPrecompute);
        }
        int row = 0;
        for (int y = y0; y < y1; y++, row++) {
            int rowBase = row * stride;
            int col = 0;
            for (int x = x0; x < x1; x++, col++) {
                float sx = x + 0.5f;
                float sy = y + 0.5f;
                float glyphX = sx / scaleX;
                float glyphY = sy / scaleY;
                float dist = sdfMinDistanceToShape(vertices, nVerts, sx, sy, scaleX, scaleY, sdfRoots, sdfPrecompute);
                int winding = computeCrossingsX(glyphX, glyphY, vertices, nVerts);
                int value = (int) (onedgeValue + (winding != 0 ? dist : -dist) * pixelDistScale);
                target.put(rowBase + col, (byte) Math.max(0, Math.min(255, value)));
            }
        }

        if (xoff != null) xoff.set(x0);
        if (yoff != null) yoff.set(y0);
        return 1;
    }

    public static int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                             float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                             AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, stbtt_FindGlyphIndex(info, codepoint),
                padding, onedgeValue, pixelDistScale, xoff, yoff);
    }

    public static int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                             float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                             AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                             float[] sdfRoots) {
        return stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, null);
    }

    public static int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                             float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                             AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                             float[] sdfRoots, float[] sdfPrecompute) {
        return stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, stbtt_FindGlyphIndex(info, codepoint),
                padding, onedgeValue, pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots,
                sdfPrecompute);
    }

    public static ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                              GlyphVertex[] vertices, int numVertices,
                                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, 0, width, height, xoff, yoff, null);
    }

    public static ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                              GlyphVertex[] vertices, int numVertices,
                                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                              IntFunction<ByteBuffer> allocator) {
        return stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, 0, width, height, xoff, yoff, allocator);
    }

    public static ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                              GlyphVertex[] vertices, int numVertices,
                                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                                              int strideInBytes,
                                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                              IntFunction<ByteBuffer> allocator) {
        return stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, strideInBytes, width, height, xoff, yoff, allocator,
                null, null, false);
    }

    public static ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                              GlyphVertex[] vertices, int numVertices,
                                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                                              int strideInBytes,
                                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                              IntFunction<ByteBuffer> allocator,
                                                              float[] sdfRoots, float[] sdfPrecompute,
                                                              boolean sdfPrecomputeReady) {
        if (vertices == null || numVertices <= 0 || numVertices > vertices.length) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        if (scale == 0f || !Float.isFinite(scale) || padding < 0 || !Float.isFinite(pixelDistScale)) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        if (sdfRoots != null && sdfRoots.length < 3) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        if ((sdfPrecomputeReady && sdfPrecompute == null) || (sdfPrecompute != null && sdfPrecompute.length < numVertices)) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        long x0Long = (long) boxX0 - padding;
        long y0Long = (long) boxY0 - padding;
        long x1Long = (long) boxX1 + padding;
        long y1Long = (long) boxY1 + padding;
        long wLong = x1Long - x0Long;
        long hLong = y1Long - y0Long;
        long strideLong = strideInBytes <= 0 ? wLong : strideInBytes;
        long sizeLong = hLong <= 0 ? 0 : (hLong - 1L) * strideLong + wLong;
        if (wLong <= 0 || hLong <= 0 || wLong > Integer.MAX_VALUE || hLong > Integer.MAX_VALUE
                || x0Long < Integer.MIN_VALUE || x0Long > Integer.MAX_VALUE
                || y0Long < Integer.MIN_VALUE || y0Long > Integer.MAX_VALUE
                || x1Long < Integer.MIN_VALUE || x1Long > Integer.MAX_VALUE
                || y1Long < Integer.MIN_VALUE || y1Long > Integer.MAX_VALUE
                || strideLong < wLong || strideLong > Integer.MAX_VALUE || sizeLong < 0 || sizeLong > Integer.MAX_VALUE) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int size = (int) sizeLong;
        int w = (int) wLong;
        int h = (int) hLong;
        int stride = (int) strideLong;
        int x0 = (int) x0Long;
        int y0 = (int) y0Long;
        if (width != null) width.set(w);
        if (height != null) height.set(h);
        if (xoff != null) xoff.set(x0);
        if (yoff != null) yoff.set(y0);
        ByteBuffer output = allocateBytes(size, allocator);
        if (output == null || output.capacity() < size) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int ok = stbtt_MakeGlyphSDFWithShape(output, w, h, stride, scale, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1,
                sdfRoots == null ? new float[3] : sdfRoots,
                sdfPrecompute == null ? new float[numVertices] : sdfPrecompute,
                sdfPrecomputeReady);
        if (ok == 0) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        return output;
    }

    public static int stbtt_GetGlyphSDF(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        ByteBuffer sdf = stbtt_GetGlyphSDF(info, scale, glyph, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff, null);
        return sdf == null ? 0 : sdf.limit();
    }

    public static ByteBuffer stbtt_GetGlyphSDF(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                             AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff, IntFunction<ByteBuffer> allocator) {
        AtomicInteger ix0 = new AtomicInteger();
        AtomicInteger iy0 = new AtomicInteger();
        AtomicInteger ix1 = new AtomicInteger();
        AtomicInteger iy1 = new AtomicInteger();
        int size = stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, ix0, iy0, ix1, iy1);
        if (size <= 0) {
            return null;
        }
        int w = width != null ? width.get() : (int) ((long) ix1.get() - ix0.get() + 2L * padding);
        int h = height != null ? height.get() : (int) ((long) iy1.get() - iy0.get() + 2L * padding);
        ByteBuffer out = allocateBytes(size, allocator);
        if (out == null || out.capacity() < size) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int nVerts = stbtt_GetGlyphShapeCount(info, glyph);
        if (nVerts <= 0) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        GlyphVertex[] vertices = new GlyphVertex[nVerts];
        int ok = makeGlyphSDFWithBox(info, out, w, h, w, scale, glyph, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, ix0, iy0, ix1, iy1, new float[3], new float[nVerts]);
        if (ok == 0) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        return out;
    }

    public static ByteBuffer stbtt_GetGlyphSDF(StbttFontInfo info, float scale, int glyph, int padding,
                                             int onedgeValue, float pixelDistScale,
                                             AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                             IntFunction<ByteBuffer> allocator,
                                             GlyphVertex[] vertices,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                             float[] sdfRoots, float[] sdfPrecompute) {
        if (vertices == null || tempX0 == null || tempY0 == null || tempX1 == null || tempY1 == null
                || sdfRoots == null || sdfRoots.length < 3 || sdfPrecompute == null) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int size = stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
        if (size <= 0) {
            return null;
        }
        int nVerts = stbtt_GetGlyphShapeCount(info, glyph);
        if (nVerts <= 0 || nVerts > vertices.length || sdfPrecompute.length < nVerts) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int w = width != null ? width.get() : (int) ((long) tempX1.get() - tempX0.get() + 2L * padding);
        int h = height != null ? height.get() : (int) ((long) tempY1.get() - tempY0.get() + 2L * padding);
        ByteBuffer out = allocateBytes(size, allocator);
        if (out == null || out.capacity() < size) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        int ok = makeGlyphSDFWithBox(info, out, w, h, w, scale, glyph, padding, onedgeValue, pixelDistScale,
                xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
        if (ok == 0) {
            clearSDFRefs(width, height, xoff, yoff);
            return null;
        }
        return out;
    }

    public static int stbtt_GetCodepointSDF(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphSDF(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
    }

    public static ByteBuffer stbtt_GetCodepointSDF(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff, IntFunction<ByteBuffer> allocator) {
        return stbtt_GetGlyphSDF(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue, pixelDistScale, width, height, xoff, yoff, allocator);
    }

    public static ByteBuffer stbtt_GetCodepointSDF(StbttFontInfo info, float scale, int codepoint, int padding,
                                                int onedgeValue, float pixelDistScale,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                IntFunction<ByteBuffer> allocator,
                                                GlyphVertex[] vertices,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                                float[] sdfRoots, float[] sdfPrecompute) {
        return stbtt_GetGlyphSDF(info, scale, stbtt_FindGlyphIndex(info, codepoint), padding, onedgeValue,
                pixelDistScale, width, height, xoff, yoff, allocator, vertices, tempX0, tempY0, tempX1, tempY1,
                sdfRoots, sdfPrecompute);
    }

    /**
     * @deprecated Prefer {@link #stbtt_FreeSDF(ByteBuffer, Object)}.
     */
    @Deprecated
    public static void stbtt_FreeSDF(byte[] bitmap, Object userData) {
        // Java-managed arrays; no explicit free required for Java heap objects.
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindMatchingFont(ByteBuffer, ByteBuffer, int, int)}
     * to pass UTF-8 bytes directly without constructing a Java String.
     */
    @Deprecated
    public static int stbtt_FindMatchingFont(ByteBuffer fontdata, String name, int flags) {
        if (fontdata == null || fontdata.remaining() <= 0 || name == null) {
            return -1;
        }
        Utf8Name target = Utf8Name.of(name);
        return findMatchingFont(fontdata, target, flags);
    }

    public static int stbtt_FindMatchingFont(ByteBuffer fontdata, ByteBuffer nameUtf8, int nameLen, int flags) {
        if (fontdata == null || fontdata.remaining() <= 0 || nameUtf8 == null || nameLen < 0) {
            return -1;
        }
        Utf8Name target = Utf8Name.of(nameUtf8, nameLen);
        return findMatchingFont(fontdata, target, flags);
    }

    private static int findMatchingFont(ByteBuffer fontdata, Utf8Name target, int flags) {
        if (target == null) {
            return -1;
        }

        for (int i = 0;; i++) {
            int off = stbtt_GetFontOffsetForIndex(fontdata, i);
            if (off < 0) {
                return -1;
            }
            StbttFontInfo info = new StbttFontInfo();
            if (stbtt_InitFont(info, fontdata, off) == 0) {
                continue;
            }
            if (matchesFontByName(info, target, flags)) {
                return off;
            }
        }
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindMatchingFont(ByteBuffer, ByteBuffer, int, int)}
     * or {@link #stbtt_FindMatchingFont(ByteBuffer, String, int)}.
     */
    @Deprecated
    public static int stbtt_FindMatchingFont(byte[] fontdata, String name, int flags) {
        if (fontdata == null || fontdata.length == 0 || name == null) {
            return -1;
        }
        return stbtt_FindMatchingFont(ByteBuffer.wrap(fontdata), name, flags);
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindMatchingFont(ByteBuffer, ByteBuffer, int, int)}.
     */
    @Deprecated
    public static int stbtt_FindMatchingFont(byte[] fontdata, byte[] nameUtf8, int nameLen, int flags) {
        if (fontdata == null || nameUtf8 == null) {
            return -1;
        }
        return stbtt_FindMatchingFont(ByteBuffer.wrap(fontdata), ByteBuffer.wrap(nameUtf8), nameLen, flags);
    }

    private static final class Utf8Name {
        final String value;
        final ByteBuffer bytes;
        final int byteOffset;
        final int byteLength;

        private Utf8Name(String value, int byteLength) {
            this.value = value;
            this.bytes = null;
            this.byteOffset = 0;
            this.byteLength = byteLength;
        }

        private Utf8Name(ByteBuffer bytes, int byteOffset, int byteLength) {
            this.value = null;
            this.bytes = bytes;
            this.byteOffset = byteOffset;
            this.byteLength = byteLength;
        }

        static Utf8Name of(String value) {
            int byteLength = utf8ByteLength(value, 0);
            return byteLength < 0 ? null : new Utf8Name(value, byteLength);
        }

        static Utf8Name of(ByteBuffer bytes, int byteLength) {
            if (bytes == null || byteLength < 0) {
                return null;
            }
            int offset = bytes.position();
            long end = (long) offset + byteLength;
            if (end > bytes.limit() || end > Integer.MAX_VALUE) {
                return null;
            }
            return new Utf8Name(bytes.slice(), 0, byteLength);
        }

        int comparePrefix(ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
            if (value != null) {
                return compareUtf8ToUtf16Prefix(value, 0, byteLength, utf16Data, utf16Offset, utf16LenBytes);
            }
            return compareUtf8ToUTF16Prefix(bytes, byteOffset, byteLength, utf16Data, utf16Offset, utf16LenBytes);
        }

        boolean compareExact(int utf8Offset, ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
            if (utf8Offset < 0 || utf8Offset > byteLength) {
                return false;
            }
            if (value != null) {
                return compareUtf8ToUtf16Exact(value, utf8Offset, byteLength - utf8Offset, utf16Data, utf16Offset, utf16LenBytes);
            }
            return compareUtf8ToUTF16Prefix(bytes, byteOffset + utf8Offset, byteLength - utf8Offset,
                    utf16Data, utf16Offset, utf16LenBytes) == byteLength - utf8Offset;
        }

        boolean hasAsciiSpaceAt(int utf8Offset) {
            if (utf8Offset < 0 || utf8Offset >= byteLength) {
                return false;
            }
            if (value != null) {
                int charOffset = utf8ByteOffsetToCharIndex(value, utf8Offset);
                return charOffset >= 0 && charOffset < value.length() && value.charAt(charOffset) == ' ';
            }
            return (bytes.get(byteOffset + utf8Offset) & 0xFF) == ' ';
        }
    }

    private static boolean matchesFontByName(StbttFontInfo info, Utf8Name name, int flags) {
        if (name == null || info == null || !info.isInitialized()) {
            return false;
        }
        if (flags != 0) {
            if (info.headOffset <= 0 || !canRead(info.data, info.headOffset, 46)) {
                return false;
            }
            int macStyle = readUShort(info.data, info.headOffset + 44);
            int fontStyle = macStyle & STBTT_MACSTYLE_MASK;
            int requestedStyle = flags & STBTT_MACSTYLE_MASK;
            if (fontStyle != requestedStyle) {
                return false;
            }
        }

        if (flags == 0) {
            if (matchesFontNamePair(info, name, 16, 17)) {
                return true;
            }
            if (matchesFontNamePair(info, name, 1, 2)) {
                return true;
            }
            return matchesFontName(info, name, 3);
        }

        return matchesFontName(info, name, 16) || matchesFontName(info, name, 1) || matchesFontName(info, name, 3);
    }

    private static boolean matchesFontName(StbttFontInfo info, Utf8Name target, int nameId) {
        if (target == null || info == null || !info.isInitialized()) {
            return false;
        }

        int nameOffset = findTable(info.data, tag("name"), info.fontstart);
        if (nameOffset <= 0 || !canRead(info.data, nameOffset, 6)) {
            return false;
        }

        int targetLen = target.byteLength;
        if (targetLen < 0) {
            return false;
        }

        int count = readUShort(info.data, nameOffset + 2);
        int stringOffset = checkedOffset(nameOffset, readUShort(info.data, nameOffset + 4));
        int recordsOffset = checkedOffset(nameOffset, 6);
        long recordsBytes = (long) count * 12L;
        if (stringOffset < nameOffset || recordsBytes > Integer.MAX_VALUE || !canRead(info.data, recordsOffset, (int) recordsBytes)) {
            return false;
        }

        for (int i = 0; i < count; i++) {
            int rec = checkedOffset(recordsOffset, 12L * i);
            if (!canRead(info.data, rec, 12)) {
                break;
            }

            int nid = readUShort(info.data, rec + 6);
            if (nid != nameId) {
                continue;
            }
            int pid = readUShort(info.data, rec);
            int eid = readUShort(info.data, rec + 2);
            if (!isUnicodeNameEncoding(pid, eid)) {
                continue;
            }

            int len = readUShort(info.data, rec + 8);
            int off = readUShort(info.data, rec + 10);
            int payload = checkedOffset(stringOffset, off);
            int utf16Len = (pid == 3 && (eid == 1 || eid == 10)) ? (len & ~1) : len;
            if (payload < stringOffset || !canRead(info.data, payload, utf16Len)) {
                continue;
            }
            if (target.comparePrefix(info.data, payload, utf16Len) == targetLen) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesFontNamePair(StbttFontInfo info, Utf8Name target, int familyNameId, int subfamilyNameId) {
        if (target == null || info == null || !info.isInitialized()) {
            return false;
        }
        int nameOffset = findTable(info.data, tag("name"), info.fontstart);
        if (nameOffset <= 0 || !canRead(info.data, nameOffset, 6)) {
            return false;
        }
        int targetLen = target.byteLength;
        if (targetLen < 0) {
            return false;
        }

        int count = readUShort(info.data, nameOffset + 2);
        int stringOffset = checkedOffset(nameOffset, readUShort(info.data, nameOffset + 4));
        int recordsOffset = checkedOffset(nameOffset, 6);
        long recordsBytes = (long) count * 12L;
        int recordsEnd = recordsBytes > Integer.MAX_VALUE ? -1 : checkedOffset(recordsOffset, recordsBytes);
        if (stringOffset < nameOffset || recordsEnd < recordsOffset || recordsBytes > Integer.MAX_VALUE
                || !canRead(info.data, recordsOffset, (int) recordsBytes)) {
            return false;
        }

        for (int i = 0; i < count; i++) {
            int rec = checkedOffset(recordsOffset, 12L * i);
            if (!canRead(info.data, rec, 12) || checkedOffset(rec, 12) > recordsEnd) {
                break;
            }
            int nid = readUShort(info.data, rec + 6);
            if (nid != familyNameId) {
                continue;
            }

            int pid = readUShort(info.data, rec);
            int eid = readUShort(info.data, rec + 2);
            int lid = readUShort(info.data, rec + 4);
            if (!isUnicodeNameEncoding(pid, eid)) {
                continue;
            }

            int famLen = readUShort(info.data, rec + 8);
            int famOff = readUShort(info.data, rec + 10);
            int famPayload = checkedOffset(stringOffset, famOff);
            int famUtf16Len = (pid == 3 && (eid == 1 || eid == 10)) ? (famLen & ~1) : famLen;
            if (famPayload < stringOffset || !canRead(info.data, famPayload, famUtf16Len)) {
                continue;
            }

            int matched = target.comparePrefix(info.data, famPayload, famUtf16Len);
            if (matched < 0) {
                continue;
            }

            int nextRec = checkedOffset(rec, 12);
            if (checkedOffset(nextRec, 12) <= recordsEnd && canRead(info.data, nextRec, 12) && subfamilyNameId >= 0) {
                int nextNid = readUShort(info.data, nextRec + 6);
                int nextPid = readUShort(info.data, nextRec);
                int nextEid = readUShort(info.data, nextRec + 2);
                int nextLid = readUShort(info.data, nextRec + 4);

                if (nextNid == subfamilyNameId && nextPid == pid && nextEid == eid && nextLid == lid) {
                    int subLen = readUShort(info.data, nextRec + 8);
                    int subOff = readUShort(info.data, nextRec + 10);
                    int subPayload = checkedOffset(stringOffset, subOff);
                    int subUtf16Len = (nextPid == 3 && (nextEid == 1 || nextEid == 10)) ? (subLen & ~1) : subLen;
                    if (subPayload < stringOffset || !canRead(info.data, subPayload, subUtf16Len)) {
                        continue;
                    }

                    if (subUtf16Len == 0 && matched == targetLen) {
                        return true;
                    }
                    if (subUtf16Len > 0 && matched < targetLen) {
                        if (!target.hasAsciiSpaceAt(matched)) {
                            continue;
                        }
                        if (target.compareExact(matched + 1, info.data, subPayload, subUtf16Len)) {
                            return true;
                        }
                    }
                    continue;
                }
            }

            if (matched == targetLen) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUnicodeNameEncoding(int platformID, int encodingID) {
        return platformID == 0 || (platformID == 3 && (encodingID == 1 || encodingID == 10));
    }

    private static int utf8ByteLength(int codePoint) {
        if (codePoint < 0) {
            return -1;
        }
        if (codePoint <= 0x7F) {
            return 1;
        }
        if (codePoint <= 0x7FF) {
            return 2;
        }
        if (codePoint <= 0xFFFF) {
            return 3;
        }
        if (codePoint <= 0x10FFFF) {
            return 4;
        }
        return -1;
    }

    private static int utf8ByteLength(String utf8, int charOffset) {
        if (utf8 == null || charOffset < 0 || charOffset > utf8.length()) {
            return -1;
        }
        long length = 0;
        for (int i = charOffset; i < utf8.length();) {
            int cp = Character.codePointAt(utf8, i);
            int cpLen = utf8ByteLength(cp);
            if (cpLen < 0) {
                return -1;
            }
            length += cpLen;
            if (length > Integer.MAX_VALUE) {
                return -1;
            }
            i += Character.charCount(cp);
        }
        return (int) length;
    }

    private static int utf8ByteOffsetToCharIndex(String utf8, int utf8ByteOffset) {
        if (utf8 == null || utf8ByteOffset < 0) {
            return -1;
        }
        if (utf8ByteOffset == 0) {
            return 0;
        }
        int bytePos = 0;
        int charIndex = 0;
        while (charIndex < utf8.length()) {
            int cp = Character.codePointAt(utf8, charIndex);
            int cpLen = utf8ByteLength(cp);
            if (cpLen < 0) {
                return -1;
            }
            int nextBytePos = bytePos + cpLen;
            if (nextBytePos == utf8ByteOffset) {
                return charIndex + Character.charCount(cp);
            }
            if (nextBytePos > utf8ByteOffset) {
                return -1;
            }
            bytePos = nextBytePos;
            charIndex += Character.charCount(cp);
        }
        return bytePos == utf8ByteOffset ? utf8.length() : -1;
    }

    private static int compareUtf8ToUtf16Prefix(String utf8, int utf8Offset, int utf8Len, ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
        if (utf8 == null || utf16Data == null || utf8Len < 0 || utf8Offset < 0 || utf16LenBytes < 0) {
            return -1;
        }
        int totalUtf8Len = utf8ByteLength(utf8, 0);
        long utf8EndLong = (long) utf8Offset + utf8Len;
        if (totalUtf8Len < 0 || utf8EndLong > totalUtf8Len || utf8EndLong > Integer.MAX_VALUE) {
            return -1;
        }
        if (utf16Offset < 0 || (utf16LenBytes & 1) != 0) {
            return -1;
        }
        long utf16LimitLong = (long) utf16Offset + utf16LenBytes;
        if (utf16LimitLong > utf16Data.limit() || utf16LimitLong > Integer.MAX_VALUE) {
            return -1;
        }
        int utf16Limit = (int) utf16LimitLong;
        int utf8CharOffset = utf8ByteOffsetToCharIndex(utf8, utf8Offset);
        if (utf8CharOffset < 0) {
            return -1;
        }

        int matched = 0;
        for (int pos = utf16Offset; pos < utf16Limit; ) {
            if (pos + 1 >= utf16Limit) {
                return -1;
            }
            int word = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
            pos += 2;
            int codePoint;
            if (word >= 0xD800 && word < 0xDC00) {
                if (pos + 1 >= utf16Limit) {
                    return -1;
                }
                int word2 = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
                if (word2 < 0xDC00 || word2 >= 0xE000) {
                    return -1;
                }
                codePoint = ((word - 0xD800) << 10) + (word2 - 0xDC00) + 0x10000;
                pos += 2;
            } else if (word >= 0xDC00 && word < 0xE000) {
                return -1;
            } else {
                codePoint = word;
            }

            if (utf8CharOffset >= utf8.length()) {
                return -1;
            }
            int utf8CodePoint = Character.codePointAt(utf8, utf8CharOffset);
            int utf8CodePointLen = utf8ByteLength(utf8CodePoint);
            if (utf8CodePointLen < 0 || matched + utf8CodePointLen > utf8Len || utf8CodePoint != codePoint) {
                return -1;
            }
            matched += utf8CodePointLen;
            utf8CharOffset += Character.charCount(utf8CodePoint);
        }
        return matched;
    }

    private static boolean compareUtf8ToUtf16Exact(String utf8, int utf8Offset, int utf8Len, ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
        if (utf8 == null || utf16Data == null || utf8Len < 0 || utf8Offset < 0 || utf16LenBytes < 0) {
            return false;
        }
        int totalUtf8Len = utf8ByteLength(utf8, 0);
        long utf8EndLong = (long) utf8Offset + utf8Len;
        if (totalUtf8Len < 0 || utf8EndLong > totalUtf8Len || utf8EndLong > Integer.MAX_VALUE) {
            return false;
        }
        return compareUtf8ToUtf16Prefix(utf8, utf8Offset, utf8Len, utf16Data, utf16Offset, utf16LenBytes) == utf8Len;
    }

    private static int decodeUtf8CodePoint(byte[] utf8, int utf8Offset, int utf8Limit) {
        int b0 = utf8[utf8Offset] & 0xFF;
        if (b0 < 0x80) {
            return (b0 << 8) | 1;
        }
        if ((b0 & 0xE0) == 0xC0) {
            if (utf8Offset + 1 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8[utf8Offset + 1] & 0xFF;
            if ((b1 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x1F) << 6) | (b1 & 0x3F);
            if (cp < 0x80) {
                return -1;
            }
            return (cp << 8) | 2;
        }
        if ((b0 & 0xF0) == 0xE0) {
            if (utf8Offset + 2 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8[utf8Offset + 1] & 0xFF;
            int b2 = utf8[utf8Offset + 2] & 0xFF;
            if ((b1 & 0xC0) != 0x80 || (b2 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x0F) << 12) | ((b1 & 0x3F) << 6) | (b2 & 0x3F);
            if (cp < 0x800 || (cp >= 0xD800 && cp <= 0xDFFF)) {
                return -1;
            }
            return (cp << 8) | 3;
        }
        if ((b0 & 0xF8) == 0xF0) {
            if (utf8Offset + 3 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8[utf8Offset + 1] & 0xFF;
            int b2 = utf8[utf8Offset + 2] & 0xFF;
            int b3 = utf8[utf8Offset + 3] & 0xFF;
            if ((b1 & 0xC0) != 0x80 || (b2 & 0xC0) != 0x80 || (b3 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x07) << 18) | ((b1 & 0x3F) << 12) | ((b2 & 0x3F) << 6) | (b3 & 0x3F);
            if (cp < 0x10000 || cp > 0x10FFFF) {
                return -1;
            }
            return (cp << 8) | 4;
        }
        return -1;
    }

    private static int decodeUtf8CodePoint(ByteBuffer utf8, int utf8Offset, int utf8Limit) {
        if (utf8 == null || utf8Offset < 0 || utf8Offset >= utf8Limit || utf8Limit > utf8.limit()) {
            return -1;
        }
        int b0 = utf8.get(utf8Offset) & 0xFF;
        if (b0 < 0x80) {
            return (b0 << 8) | 1;
        }
        if ((b0 & 0xE0) == 0xC0) {
            if (utf8Offset + 1 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8.get(utf8Offset + 1) & 0xFF;
            if ((b1 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x1F) << 6) | (b1 & 0x3F);
            if (cp < 0x80) {
                return -1;
            }
            return (cp << 8) | 2;
        }
        if ((b0 & 0xF0) == 0xE0) {
            if (utf8Offset + 2 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8.get(utf8Offset + 1) & 0xFF;
            int b2 = utf8.get(utf8Offset + 2) & 0xFF;
            if ((b1 & 0xC0) != 0x80 || (b2 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x0F) << 12) | ((b1 & 0x3F) << 6) | (b2 & 0x3F);
            if (cp < 0x800 || (cp >= 0xD800 && cp <= 0xDFFF)) {
                return -1;
            }
            return (cp << 8) | 3;
        }
        if ((b0 & 0xF8) == 0xF0) {
            if (utf8Offset + 3 >= utf8Limit) {
                return -1;
            }
            int b1 = utf8.get(utf8Offset + 1) & 0xFF;
            int b2 = utf8.get(utf8Offset + 2) & 0xFF;
            int b3 = utf8.get(utf8Offset + 3) & 0xFF;
            if ((b1 & 0xC0) != 0x80 || (b2 & 0xC0) != 0x80 || (b3 & 0xC0) != 0x80) {
                return -1;
            }
            int cp = ((b0 & 0x07) << 18) | ((b1 & 0x3F) << 12) | ((b2 & 0x3F) << 6) | (b3 & 0x3F);
            if (cp < 0x10000 || cp > 0x10FFFF) {
                return -1;
            }
            return (cp << 8) | 4;
        }
        return -1;
    }

    private static int compareUtf8ToUTF16Prefix(byte[] utf8, int utf8Offset, int utf8Len, ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
        if (utf8 == null || utf16Data == null || utf8Len < 0 || utf8Offset < 0 || utf16LenBytes < 0) {
            return -1;
        }
        long utf8EndLong = (long) utf8Offset + utf8Len;
        if (utf8EndLong > utf8.length || utf8EndLong > Integer.MAX_VALUE) {
            return -1;
        }
        if (utf16Offset < 0 || (utf16LenBytes & 1) != 0) {
            return -1;
        }
        long utf16LimitLong = (long) utf16Offset + utf16LenBytes;
        if (utf16LimitLong > utf16Data.limit() || utf16LimitLong > Integer.MAX_VALUE) {
            return -1;
        }
        int utf16Limit = (int) utf16LimitLong;

        int utf8Pos = utf8Offset;
        int utf8Limit = (int) utf8EndLong;
        int matched = 0;
        for (int pos = utf16Offset; pos < utf16Limit; ) {
            if (pos + 1 >= utf16Limit) {
                return -1;
            }
            int word = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
            pos += 2;
            int codePoint;
            if (word >= 0xD800 && word < 0xDC00) {
                if (pos + 1 >= utf16Limit) {
                    return -1;
                }
                int word2 = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
                if (word2 < 0xDC00 || word2 >= 0xE000) {
                    return -1;
                }
                codePoint = ((word - 0xD800) << 10) + (word2 - 0xDC00) + 0x10000;
                pos += 2;
            } else if (word >= 0xDC00 && word < 0xE000) {
                return -1;
            } else {
                codePoint = word;
            }

            if (utf8Pos >= utf8Limit) {
                return -1;
            }
            int utf8Decoded = decodeUtf8CodePoint(utf8, utf8Pos, utf8Limit);
            if (utf8Decoded < 0) {
                return -1;
            }
            int utf8CodePoint = utf8Decoded >>> 8;
            int utf8CodePointLen = utf8Decoded & 0xFF;
            if (matched + utf8CodePointLen > utf8Len || utf8CodePoint != codePoint) {
                return -1;
            }
            matched += utf8CodePointLen;
            utf8Pos += utf8CodePointLen;
        }
        return matched;
    }

    private static int compareUtf8ToUTF16Prefix(ByteBuffer utf8, int utf8Offset, int utf8Len, ByteBuffer utf16Data, int utf16Offset, int utf16LenBytes) {
        if (utf8 == null || utf16Data == null || utf8Len < 0 || utf8Offset < 0 || utf16LenBytes < 0) {
            return -1;
        }
        long utf8EndLong = (long) utf8Offset + utf8Len;
        if (utf8EndLong > utf8.limit() || utf8EndLong > Integer.MAX_VALUE) {
            return -1;
        }
        if (utf16Offset < 0 || (utf16LenBytes & 1) != 0) {
            return -1;
        }
        long utf16LimitLong = (long) utf16Offset + utf16LenBytes;
        if (utf16LimitLong > utf16Data.limit() || utf16LimitLong > Integer.MAX_VALUE) {
            return -1;
        }
        int utf16Limit = (int) utf16LimitLong;

        int utf8Pos = utf8Offset;
        int utf8Limit = (int) utf8EndLong;
        int matched = 0;
        for (int pos = utf16Offset; pos < utf16Limit; ) {
            if (pos + 1 >= utf16Limit) {
                return -1;
            }
            int word = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
            pos += 2;
            int codePoint;
            if (word >= 0xD800 && word < 0xDC00) {
                if (pos + 1 >= utf16Limit) {
                    return -1;
                }
                int word2 = ((utf16Data.get(pos) & 0xFF) << 8) | (utf16Data.get(pos + 1) & 0xFF);
                if (word2 < 0xDC00 || word2 >= 0xE000) {
                    return -1;
                }
                codePoint = ((word - 0xD800) << 10) + (word2 - 0xDC00) + 0x10000;
                pos += 2;
            } else if (word >= 0xDC00 && word < 0xE000) {
                return -1;
            } else {
                codePoint = word;
            }

            if (utf8Pos >= utf8Limit) {
                return -1;
            }
            int utf8Decoded = decodeUtf8CodePoint(utf8, utf8Pos, utf8Limit);
            if (utf8Decoded < 0) {
                return -1;
            }
            int utf8CodePoint = utf8Decoded >>> 8;
            int utf8CodePointLen = utf8Decoded & 0xFF;
            if (matched + utf8CodePointLen > utf8Len || utf8CodePoint != codePoint) {
                return -1;
            }
            matched += utf8CodePointLen;
            utf8Pos += utf8CodePointLen;
        }
        return matched;
    }

    public static int stbtt_CompareUTF8toUTF16_bigendian(ByteBuffer s1, int len1, ByteBuffer s2, int len2) {
        if (s1 == null || s2 == null) {
            return 0;
        }
        int aLen = len1 < 0 ? s1.remaining() : Math.min(len1, s1.remaining());
        int bLen = len2 < 0 ? s2.remaining() : Math.min(len2, s2.remaining());
        return compareUtf8ToUTF16Prefix(s1, s1.position(), aLen, s2, s2.position(), bLen) == aLen ? 1 : 0;
    }

    /**
     * @deprecated Prefer {@link #stbtt_CompareUTF8toUTF16_bigendian(ByteBuffer, int, ByteBuffer, int)}.
     */
    @Deprecated
    public static int stbtt_CompareUTF8toUTF16_bigendian(byte[] s1, int len1, byte[] s2, int len2) {
        return s1 == null || s2 == null
                ? 0
                : stbtt_CompareUTF8toUTF16_bigendian(ByteBuffer.wrap(s1), len1, ByteBuffer.wrap(s2), len2);
    }

    private static ByteBuffer findSVGDocBuffer(StbttFontInfo info, int glyph) {
        if (info == null || !info.isInitialized() || glyph < 0) {
            return null;
        }
        int svgTag = findTable(info.data, tag("SVG "), info.fontstart);
        if (svgTag <= 0 || !canRead(info.data, svgTag, 6)) {
            return null;
        }

        long docListOffset = readULong(info.data, svgTag + 2);
        long docListLong = (long) svgTag + docListOffset;
        if (docListLong > Integer.MAX_VALUE || !canRead(info.data, (int) docListLong, 2)) {
            return null;
        }
        int docList = (int) docListLong;
        int entries = readUShort(info.data, docList);
        int ptr = docList + 2;

        for (int i = 0; i < entries; i++) {
            long entryLong = (long) ptr + (long) i * 12L;
            if (entryLong > Integer.MAX_VALUE || !canRead(info.data, (int) entryLong, 12)) {
                return null;
            }
            int entry = (int) entryLong;
            int startGlyph = readUShort(info.data, entry);
            int endGlyph = readUShort(info.data, entry + 2);
            if (glyph < startGlyph || glyph > endGlyph) {
                continue;
            }
            long docOffset = readULong(info.data, entry + 4);
            long docLen = readULong(info.data, entry + 8);
            long payload = (long) docList + docOffset;
            if (payload > Integer.MAX_VALUE || docLen > Integer.MAX_VALUE
                    || !canRead(info.data, (int) payload, (int) docLen)) {
                return null;
            }
            ByteBuffer slice = info.data.duplicate();
            slice.position((int) payload);
            slice.limit(checkedOffset((int) payload, docLen));
            return slice.slice();
        }
        return null;
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindSVGDocBuffer(StbttFontInfo, int)}.
     */
    @Deprecated
    public static byte[] stbtt_FindSVGDoc(StbttFontInfo info, int glyph) {
        ByteBuffer doc = findSVGDocBuffer(info, glyph);
        return doc == null ? null : toByteArray(doc, doc.remaining());
    }

    public static ByteBuffer stbtt_FindSVGDocBuffer(StbttFontInfo info, int glyph) {
        return findSVGDocBuffer(info, glyph);
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetCodepointSVGBuffer(StbttFontInfo, int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public static int stbtt_GetCodepointSVG(StbttFontInfo info, int codepoint, String[] svg) {
        if (info == null || !info.isInitialized()) {
            if (svg != null && svg.length > 0) {
                svg[0] = null;
            }
            return 0;
        }
        return stbtt_GetGlyphSVG(info, stbtt_FindGlyphIndex(info, codepoint), svg);
    }

    public static ByteBuffer stbtt_GetCodepointSVGBuffer(StbttFontInfo info, int codepoint) {
        if (info == null || !info.isInitialized()) {
            return null;
        }
        return stbtt_GetGlyphSVGBuffer(info, stbtt_FindGlyphIndex(info, codepoint));
    }

    public static void stbtt_FreeSDF(ByteBuffer bitmap, Object userData) {
        // Java-managed buffers are GC-managed; no explicit free required.
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetGlyphSVGBuffer(StbttFontInfo, int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public static int stbtt_GetGlyphSVG(StbttFontInfo info, int glyph, String[] svg) {
        ByteBuffer bytes = stbtt_FindSVGDocBuffer(info, glyph);
        if (svg != null && svg.length > 0) {
            svg[0] = bytes == null ? null : StandardCharsets.UTF_8.decode(bytes.duplicate()).toString();
        }
        return bytes == null ? 0 : bytes.remaining();
    }

    public static ByteBuffer stbtt_GetGlyphSVGBuffer(StbttFontInfo info, int glyph) {
        ByteBuffer bytes = stbtt_FindSVGDocBuffer(info, glyph);
        return bytes == null ? null : bytes.duplicate();
    }

    public static int stbtt_BakeFontBitmap(ByteBuffer data, int offset, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                          int numChars, StbttBakedChar[] chardata) {
        if (data == null) {
            return 0;
        }
        StbttFontInfo info = new StbttFontInfo();
        if (stbtt_InitFont(info, data, offset) == 0) {
            return -1;
        }
        return stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), null);
    }

    public static int stbtt_BakeFontBitmap(StbttFontInfo info, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                          int numChars, StbttBakedChar[] chardata,
                                          AtomicInteger advanceWidth, AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                          StbttRasterWorkspace workspace) {
        ByteBuffer target = writableSlice(pixels);
        if (info == null || !info.isInitialized() || target == null || chardata == null || pw <= 0 || ph <= 0
                || numChars <= 0 || advanceWidth == null || boxX0 == null || boxY0 == null || boxX1 == null || boxY1 == null) {
            return 0;
        }

        long atlasSize = (long) pw * ph;
        if (atlasSize < 0 || atlasSize > target.limit() || atlasSize > Integer.MAX_VALUE) {
            return 0;
        }
        for (int p = 0; p < (int) atlasSize; p++) {
            target.put(p, (byte) 0);
        }

        int x = 1;
        int y = 1;
        int bottomY = 1;
        float scale = stbtt_ScaleForPixelHeight(info, pixelHeight);
        AtomicInteger aw = advanceWidth;
        AtomicInteger bw = boxX1;
        AtomicInteger bh = boxY1;
        AtomicInteger xo = boxX0;
        AtomicInteger yo = boxY0;

        int count = Math.min(numChars, chardata.length);
        for (int i = 0; i < count; i++) {
            long cpLong = (long) firstChar + i;
            int cp = cpLong < Integer.MIN_VALUE || cpLong > Integer.MAX_VALUE ? -1 : (int) cpLong;
            int glyph = stbtt_FindGlyphIndex(info, cp);
            StbttBakedChar bc = chardata[i];
            if (bc == null) {
                continue;
            }

            bw.set(0);
            bh.set(0);
            xo.set(0);
            yo.set(0);
            stbtt_GetGlyphBitmapBox(info, glyph, scale, scale, xo, yo, bw, bh);
            int gw = bw.get() - xo.get();
            int gh = bh.get() - yo.get();
            if (gw < 0 || gh < 0) {
                continue;
            }
            if ((long) x + gw + 1L >= pw) {
                y = bottomY;
                x = 1;
            }
            if ((long) y + gh + 1L >= ph) {
                return -i;
            }
            long bakedX1 = (long) x + gw;
            long bakedY1 = (long) y + gh;
            if (x < 0 || x > 0xffff || y < 0 || y > 0xffff
                    || bakedX1 < 0 || bakedX1 > 0xffff
                    || bakedY1 < 0 || bakedY1 > 0xffff) {
                return -i;
            }
            if (gw > 0 && gh > 0) {
                long outOffsetLong = (long) y * pw + x;
                long required = outOffsetLong + (long) (gh - 1) * pw + gw;
                if (outOffsetLong < 0 || outOffsetLong > Integer.MAX_VALUE || required > target.limit()) {
                    return -i;
                }
                ByteBuffer dst = target.duplicate();
                dst.position((int) outOffsetLong);
                renderGlyphBitmapForGlyphToOutput(info, scale, scale, 0f, 0f, glyph,
                        null, null, null, null, dst.slice(), gw, gh, pw, workspace);
            }
            bc.x0 = (short) x;
            bc.y0 = (short) y;
            bc.x1 = (short) bakedX1;
            bc.y1 = (short) bakedY1;
            bc.xoff = xo.get();
            bc.yoff = yo.get();
            stbtt_GetGlyphHMetrics(info, glyph, aw, null);
            bc.xadvance = aw.get() * scale;
            long nextX = (long) x + gw + 1L;
            if (nextX > Integer.MAX_VALUE) {
                return -i;
            }
            x = (int) nextX;
            long nextBottom = (long) y + gh + 1L;
            if (nextBottom > Integer.MAX_VALUE) {
                return -i;
            }
            if (nextBottom > bottomY) {
                bottomY = (int) nextBottom;
            }
        }
        return bottomY;
    }

    public static int stbtt_BakeFontBitmap(StbttFontInfo info, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                          int numChars, StbttBakedChar[] chardata, StbttRasterWorkspace workspace) {
        return stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), workspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_BakeFontBitmap(ByteBuffer, int, float, ByteBuffer, int, int, int, int, StbttBakedChar[])}
     * for ByteBuffer font/pixel inputs.
     */
    @Deprecated
    public static int stbtt_BakeFontBitmap(byte[] data, int offset, float pixelHeight, byte[] pixels, int pw, int ph, int firstChar,
                                          int numChars, StbttBakedChar[] chardata) {
        return stbtt_BakeFontBitmap(data, offset, pixelHeight, pixels == null ? null : ByteBuffer.wrap(pixels), pw, ph, firstChar, numChars, chardata);
    }

    /**
     * @deprecated Prefer {@link #stbtt_BakeFontBitmap(ByteBuffer, int, float, ByteBuffer, int, int, int, int, StbttBakedChar[])}.
     */
    @Deprecated
    public static int stbtt_BakeFontBitmap(byte[] data, int offset, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                          int numChars, StbttBakedChar[] chardata) {
        return stbtt_BakeFontBitmap(data == null ? null : ByteBuffer.wrap(data), offset, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata);
    }

    public static void stbtt_GetBakedQuad(StbttBakedChar[] chardata, int pw, int ph, int charIndex,
                                         AtomicReference<Float> xpos, AtomicReference<Float> ypos, StbttAlignedQuad q, int openglFillRule) {
        if (chardata == null || charIndex < 0 || charIndex >= chardata.length || q == null || pw <= 0 || ph <= 0) {
            return;
        }
        StbttBakedChar bc = chardata[charIndex];
        if (bc == null) {
            return;
        }
        float x = xpos != null ? xpos.get() : 0f;
        float y = ypos != null ? ypos.get() : 0f;
        float d3dBias = openglFillRule != 0 ? 0f : -0.5f;
        int roundX = (int) Math.floor((x + bc.xoff) + 0.5f);
        int roundY = (int) Math.floor((y + bc.yoff) + 0.5f);
        int bx0 = bc.x0u();
        int by0 = bc.y0u();
        int bx1 = bc.x1u();
        int by1 = bc.y1u();

        q.x0 = roundX + d3dBias;
        q.y0 = roundY + d3dBias;
        q.x1 = roundX + (bx1 - bx0) + d3dBias;
        q.y1 = roundY + (by1 - by0) + d3dBias;
        q.s0 = (float) bx0 / pw;
        q.t0 = (float) by0 / ph;
        q.s1 = (float) bx1 / pw;
        q.t1 = (float) by1 / ph;

        if (xpos != null) {
            xpos.set(xpos.get() + bc.xadvance);
        }
    }

    public static int stbtt_PackBegin(StbttPackContext spc, ByteBuffer pixels, int width, int height, int strideInBytes, int padding, Object allocContext) {
        if (spc == null) {
            return 0;
        }
        spc.pixels = null;
        spc.width = 0;
        spc.height = 0;
        spc.strideInBytes = 0;
        spc.padding = 0;
        spc.h_oversample = 1;
        spc.v_oversample = 1;
        spc.skip_missing = 0;
        spc.rasterWorkspace = null;
        spc.prefilterWorkspace = null;
        spc.clearPackingBounds();
        ByteBuffer target = writableSlice(pixels);
        if (target == null || width <= 0 || height <= 0) {
            return 0;
        }
        int stride = strideInBytes <= 0 ? width : strideInBytes;
        long required = (long) (height - 1) * stride + width;
        if (stride < width || required < 0 || required > target.limit()) {
            return 0;
        }
        if (stbtt_ClearPixels(target, width, height, stride) == 0) {
            return 0;
        }
        spc.pixels = target;
        spc.width = width;
        spc.height = height;
        spc.strideInBytes = stride;
        spc.padding = Math.max(0, padding);
        spc.setPackingBounds(width - spc.padding, height - spc.padding);
        return 1;
    }

    /**
     * @deprecated Prefer {@link #stbtt_PackBegin(StbttPackContext, ByteBuffer, int, int, int, int, Object)}.
     */
    @Deprecated
    public static int stbtt_PackBegin(StbttPackContext spc, byte[] pixels, int width, int height, int strideInBytes, int padding, Object allocContext) {
        return stbtt_PackBegin(spc, pixels == null ? null : ByteBuffer.wrap(pixels), width, height, strideInBytes, padding, allocContext);
    }

    public static void stbtt_PackEnd(StbttPackContext spc) {
        if (spc == null) {
            return;
        }
        spc.pixels = null;
        spc.width = 0;
        spc.height = 0;
        spc.strideInBytes = 0;
        spc.padding = 0;
        spc.h_oversample = 1;
        spc.v_oversample = 1;
        spc.skip_missing = 0;
        spc.rasterWorkspace = null;
        spc.prefilterWorkspace = null;
        spc.clearPackingBounds();
    }

    public static int stbtt_PackFontRangesGatherRects(StbttPackContext spc, StbttFontInfo info, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_PackFontRangesGatherRects(StbttPackContext spc, StbttFontInfo info,
                                                      StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                                      AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (spc == null || info == null || ranges == null || rects == null
                || x0 == null || y0 == null || x1 == null || y1 == null) {
            return 0;
        }
        int n = 0;
        boolean missingGlyphAdded = false;
        int rangeCount = Math.min(numRanges, ranges.length);
        for (int i = 0; i < rangeCount; i++) {
            StbttPackRange r = ranges[i];
            if (r == null || r.chardata_for_range == null) {
                continue;
            }
            if (r.num_chars <= 0) {
                continue;
            }

            int availableChars = Math.min(r.num_chars, r.chardata_for_range.length);
            if (r.array_of_unicode_codepoints != null) {
                availableChars = Math.min(availableChars, r.array_of_unicode_codepoints.length);
            }
            if (availableChars <= 0) {
                continue;
            }

            int hOver = clampOversample(spc.h_oversample);
            int vOver = clampOversample(spc.v_oversample);
            r.h_oversample = hOver;
            r.v_oversample = vOver;
            float scale = (r.font_size > 0 ? stbtt_ScaleForPixelHeight(info, r.font_size) : stbtt_ScaleForMappingEmToPixels(info, -r.font_size));
            for (int j = 0; j < availableChars; j++) {
                long cpLong = r.array_of_unicode_codepoints == null ? (long) r.first_unicode_codepoint_in_range + j : r.array_of_unicode_codepoints[j];
                int cp = cpLong < Integer.MIN_VALUE || cpLong > Integer.MAX_VALUE ? -1 : (int) cpLong;
                int glyph = stbtt_FindGlyphIndex(info, cp);
                if (n >= rects.length) {
                    return n;
                }
                StbrpRect rc = rects[n];
                if (rc == null) {
                    rc = new StbrpRect();
                    rects[n] = rc;
                }
                if (glyph == 0 && (spc.skip_missing != 0 || missingGlyphAdded)) {
                    rc.w = 0;
                    rc.h = 0;
                } else {
                    stbtt_GetGlyphBitmapBoxSubpixel(info,
                            glyph,
                            scale * hOver,
                            scale * vOver,
                            0f,
                            0f,
                            x0,
                            y0,
                            x1,
                            y1);
                    long rectW = (long) x1.get() - x0.get() + spc.padding + hOver - 1L;
                    long rectH = (long) y1.get() - y0.get() + spc.padding + vOver - 1L;
                    rc.w = rectW <= 0 ? 0 : rectW > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) rectW;
                    rc.h = rectH <= 0 ? 0 : rectH > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) rectH;
                    if (glyph == 0) {
                        missingGlyphAdded = true;
                    }
                }
                if (rc.w < 0) {
                    rc.w = 0;
                }
                if (rc.h < 0) {
                    rc.h = 0;
                }
                rc.x = 0;
                rc.y = 0;
                rc.id = n;
                rc.was_packed = 0;
                n++;
            }
        }
        return n;
    }

    public static void stbtt_PackFontRangesPackRects(StbttPackContext spc, StbrpRect[] rects, int numRects) {
        if (spc == null || rects == null) {
            return;
        }
        spc.packRectangles(rects, numRects);
    }

    private static void copyPackedChar(StbttPackedChar dst, StbttPackedChar src) {
        if (dst == null || src == null) {
            return;
        }
        dst.x0 = src.x0;
        dst.y0 = src.y0;
        dst.x1 = src.x1;
        dst.y1 = src.y1;
        dst.xoff = src.xoff;
        dst.yoff = src.yoff;
        dst.xoff2 = src.xoff2;
        dst.yoff2 = src.yoff2;
        dst.xadvance = src.xadvance;
    }

    public static int stbtt_PackFontRangesRenderIntoRects(StbttPackContext spc, StbttFontInfo info, StbttPackRange[] ranges, int numRanges,
                                                         StbrpRect[] rects) {
        return stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_PackFontRangesRenderIntoRects(StbttPackContext spc, StbttFontInfo info,
                                                          StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                                          AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                                          AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (spc == null || info == null || ranges == null || rects == null
                || advanceWidth == null || leftSideBearing == null || x0 == null || y0 == null || x1 == null || y1 == null) {
            return 0;
        }
        int oldHOver = spc.h_oversample;
        int oldVOver = spc.v_oversample;
        int returnValue = 1;
        StbttPackedChar missingGlyph = null;
        int rectCursor = 0;
        int rangeCount = Math.min(numRanges, ranges.length);
        AtomicInteger aw = advanceWidth;
        AtomicInteger lsb = leftSideBearing;
        for (int i = 0; i < rangeCount; i++) {
            StbttPackRange range = ranges[i];
            if (range == null || range.chardata_for_range == null) {
                continue;
            }
            int availableChars = Math.min(range.num_chars, range.chardata_for_range.length);
            if (range.array_of_unicode_codepoints != null) {
                availableChars = Math.min(availableChars, range.array_of_unicode_codepoints.length);
            }
            if (availableChars <= 0) {
                continue;
            }
            float scale = (range.font_size > 0 ? stbtt_ScaleForPixelHeight(info, range.font_size)
                    : stbtt_ScaleForMappingEmToPixels(info, -range.font_size));
            int hOver = clampOversample(range.h_oversample);
            int vOver = clampOversample(range.v_oversample);
            spc.h_oversample = hOver;
            spc.v_oversample = vOver;
            float recipH = 1f / hOver;
            float recipV = 1f / vOver;
            float subX = stbtt_oversample_shift(hOver);
            float subY = stbtt_oversample_shift(vOver);
            for (int j = 0; j < availableChars; j++) {
                long cpLong = range.array_of_unicode_codepoints == null ? (long) range.first_unicode_codepoint_in_range + j : range.array_of_unicode_codepoints[j];
                int cp = cpLong < Integer.MIN_VALUE || cpLong > Integer.MAX_VALUE ? -1 : (int) cpLong;
                if (rectCursor >= rects.length) {
                    returnValue = 0;
                    continue;
                }
                StbrpRect rc = rects[rectCursor++];
                int gi = stbtt_FindGlyphIndex(info, cp);
                StbttPackedChar pc = range.chardata_for_range[j];
                if (rc == null || pc == null) {
                    returnValue = 0;
                } else if (rc.was_packed != 0 && rc.w != 0 && rc.h != 0) {
                    long drawXLong = (long) rc.x + spc.padding;
                    long drawYLong = (long) rc.y + spc.padding;
                    long drawWLong = (long) rc.w - spc.padding;
                    long drawHLong = (long) rc.h - spc.padding;
                    if (drawXLong < 0 || drawXLong > Integer.MAX_VALUE || drawYLong < 0 || drawYLong > Integer.MAX_VALUE
                            || drawWLong < 0 || drawWLong > Integer.MAX_VALUE || drawHLong < 0 || drawHLong > Integer.MAX_VALUE) {
                        returnValue = 0;
                        continue;
                    }
                    int drawX = (int) drawXLong;
                    int drawY = (int) drawYLong;
                    int drawW = (int) drawWLong;
                    int drawH = (int) drawHLong;

                    stbtt_GetGlyphHMetrics(info, gi, aw, lsb);
                    stbtt_GetGlyphBitmapBox(info,
                            gi,
                            scale * hOver,
                            scale * vOver,
                            x0,
                            y0,
                            x1,
                            y1);
                    long outOffsetLong = (long) drawY * spc.strideInBytes + drawX;
                    if (spc.pixels == null || spc.pixels.isReadOnly() || outOffsetLong < 0 || outOffsetLong > Integer.MAX_VALUE) {
                        returnValue = 0;
                        continue;
                    }
                    int outOffset = (int) outOffsetLong;
                    long required = drawW > 0 && drawH > 0
                            ? outOffsetLong + (long) (drawH - 1) * spc.strideInBytes + drawW
                            : outOffsetLong;
                    if (required > spc.pixels.limit()) {
                        returnValue = 0;
                        continue;
                    }

                    int renderW = drawW - hOver + 1;
                    int renderH = drawH - vOver + 1;
                    if (renderW > 0 && renderH > 0) {
                        ByteBuffer dst = spc.pixels.duplicate();
                        dst.position(outOffset);
                        ByteBuffer slice = dst.slice();
                        if ((hOver > 1 || vOver > 1) && spc.prefilterWorkspace != null
                                && stbtt_PrefilterWorkspaceFits(spc.prefilterWorkspace) == 0) {
                            returnValue = 0;
                            continue;
                        }
                        GlyphBitmap packedGlyph = renderGlyphBitmapForGlyphToOutput(
                                info,
                                scale * hOver,
                                scale * vOver,
                                0f,
                                0f,
                                gi,
                                null,
                                null,
                                null,
                                null,
                                slice,
                                renderW,
                                renderH,
                                spc.strideInBytes,
                                spc.rasterWorkspace);
                        if (packedGlyph == EMPTY_BITMAP) {
                            if (stbtt_IsGlyphEmpty(info, gi) == 0) {
                                returnValue = 0;
                                continue;
                            }
                        }
                        if (hOver > 1) {
                            stbtt__h_prefilter(slice, drawW, drawH, spc.strideInBytes, hOver, spc.prefilterWorkspace);
                        }
                        if (vOver > 1) {
                            stbtt__v_prefilter(slice, drawW, drawH, spc.strideInBytes, vOver, spc.prefilterWorkspace);
                        }
                    }

                    pc.x0 = drawX;
                    pc.y0 = drawY;
                    long drawX1 = (long) drawX + drawW;
                    long drawY1 = (long) drawY + drawH;
                    pc.x1 = drawX1 > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) drawX1;
                    pc.y1 = drawY1 > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) drawY1;
                    pc.xadvance = aw.get() * scale;
                    pc.xoff = (float) x0.get() * recipH + subX;
                    pc.yoff = (float) y0.get() * recipV + subY;
                    pc.xoff2 = (float) ((long) x0.get() + drawW) * recipH + subX;
                    pc.yoff2 = (float) ((long) y0.get() + drawH) * recipV + subY;
                    if (gi == 0) {
                        missingGlyph = pc;
                    }
                } else if (spc.skip_missing != 0) {
                    returnValue = 0;
                } else if (rc.was_packed != 0 && rc.w == 0 && rc.h == 0 && missingGlyph != null) {
                    copyPackedChar(pc, missingGlyph);
                } else {
                    returnValue = 0;
                }
            }
        }
        spc.h_oversample = oldHOver;
        spc.v_oversample = oldVOver;
        return returnValue;
    }

    public static int stbtt_PackFontRangesRequiredRects(StbttPackRange[] ranges, int numRanges) {
        if (ranges == null || numRanges <= 0) {
            return 0;
        }
        long rectCount = 0;
        for (int i = 0; i < numRanges && i < ranges.length; i++) {
            StbttPackRange range = ranges[i];
            if (range == null || range.chardata_for_range == null) {
                continue;
            }
            int availableChars = Math.max(0, range.num_chars);
            availableChars = Math.min(availableChars, range.chardata_for_range.length);
            if (range.array_of_unicode_codepoints != null) {
                availableChars = Math.min(availableChars, range.array_of_unicode_codepoints.length);
            }
            if (availableChars <= 0) {
                continue;
            }
            rectCount += availableChars;
            if (rectCount > Integer.MAX_VALUE) {
                return 0;
            }
        }
        return (int) rectCount;
    }

    public static int stbtt_ResetPackRects(StbrpRect[] rects, int numRects) {
        if (rects == null || numRects < 0) {
            return 0;
        }
        int count = Math.min(numRects, rects.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetPackRect(rects[i], i) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetPackRect(StbrpRect rect, int id) {
        if (rect == null) {
            return 0;
        }
        rect.x = 0;
        rect.y = 0;
        rect.w = 0;
        rect.h = 0;
        rect.was_packed = 0;
        rect.id = id;
        return 1;
    }

    public static int stbtt_ResetPackedChars(StbttPackedChar[] chars, int numChars) {
        if (chars == null || numChars < 0) {
            return 0;
        }
        int count = Math.min(numChars, chars.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetPackedChar(chars[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetPackedChar(StbttPackedChar ch) {
        if (ch == null) {
            return 0;
        }
        ch.x0 = 0;
        ch.y0 = 0;
        ch.x1 = 0;
        ch.y1 = 0;
        ch.xoff = 0f;
        ch.yoff = 0f;
        ch.xoff2 = 0f;
        ch.yoff2 = 0f;
        ch.xadvance = 0f;
        return 1;
    }

    public static int stbtt_ResetPackedCharRanges(StbttPackRange[] ranges, int numRanges) {
        if (ranges == null || numRanges < 0) {
            return 0;
        }
        int count = Math.min(numRanges, ranges.length);
        for (int i = 0; i < count; i++) {
            StbttPackRange range = ranges[i];
            if (range == null || range.chardata_for_range == null) {
                return 0;
            }
            int chars = Math.max(0, range.num_chars);
            chars = Math.min(chars, range.chardata_for_range.length);
            if (stbtt_ResetPackedChars(range.chardata_for_range, chars) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetBakedChars(StbttBakedChar[] chars, int numChars) {
        if (chars == null || numChars < 0) {
            return 0;
        }
        int count = Math.min(numChars, chars.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetBakedChar(chars[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetBakedChar(StbttBakedChar ch) {
        if (ch == null) {
            return 0;
        }
        ch.x0 = 0;
        ch.y0 = 0;
        ch.x1 = 0;
        ch.y1 = 0;
        ch.xoff = 0f;
        ch.yoff = 0f;
        ch.xadvance = 0f;
        return 1;
    }

    public static int stbtt_ResetKerningEntries(StbttKerningEntry[] entries, int numEntries) {
        if (entries == null || numEntries < 0) {
            return 0;
        }
        int count = Math.min(numEntries, entries.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetKerningEntry(entries[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_ResetKerningEntry(StbttKerningEntry entry) {
        if (entry == null) {
            return 0;
        }
        entry.glyph1 = 0;
        entry.glyph2 = 0;
        entry.advance = 0;
        return 1;
    }

    public static int stbtt_ResetPackRange(StbttPackRange range) {
        if (range == null) {
            return 0;
        }
        range.array_of_unicode_codepoints = null;
        range.chardata_for_range = null;
        range.first_unicode_codepoint_in_range = 0;
        range.num_chars = 0;
        range.font_size = 0f;
        range.h_oversample = 0;
        range.v_oversample = 0;
        return 1;
    }

    public static int stbtt_ResetPackRanges(StbttPackRange[] ranges, int numRanges) {
        if (ranges == null || numRanges < 0) {
            return 0;
        }
        int count = Math.min(numRanges, ranges.length);
        for (int i = 0; i < count; i++) {
            if (stbtt_ResetPackRange(ranges[i]) == 0) {
                return 0;
            }
        }
        return 1;
    }

    public static int stbtt_InitPackRange(StbttPackRange range, float fontSize,
                                          int firstUnicodeCodepointInRange, int numCharsInRange,
                                          StbttPackedChar[] chardataForRange) {
        if (range == null || chardataForRange == null || numCharsInRange < 0) {
            return 0;
        }
        range.font_size = fontSize;
        range.first_unicode_codepoint_in_range = firstUnicodeCodepointInRange;
        range.array_of_unicode_codepoints = null;
        range.num_chars = Math.min(numCharsInRange, chardataForRange.length);
        range.chardata_for_range = chardataForRange;
        range.h_oversample = 0;
        range.v_oversample = 0;
        return 1;
    }

    public static int stbtt_InitPackRange(StbttPackRange range, float fontSize,
                                          int[] arrayOfUnicodeCodepoints, int numCharsInRange,
                                          StbttPackedChar[] chardataForRange) {
        if (range == null || arrayOfUnicodeCodepoints == null || chardataForRange == null || numCharsInRange < 0) {
            return 0;
        }
        range.font_size = fontSize;
        range.first_unicode_codepoint_in_range = 0;
        range.array_of_unicode_codepoints = arrayOfUnicodeCodepoints;
        range.num_chars = Math.min(Math.min(numCharsInRange, chardataForRange.length), arrayOfUnicodeCodepoints.length);
        range.chardata_for_range = chardataForRange;
        range.h_oversample = 0;
        range.v_oversample = 0;
        return 1;
    }

    public static int stbtt_PackFontRangesWithRects(StbttPackContext spc, StbttFontInfo info,
                                                    StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_PackFontRangesWithRects(StbttPackContext spc, StbttFontInfo info,
                                                    StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                                    AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                                    AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (spc == null || info == null || !info.isInitialized() || ranges == null || rects == null
                || advanceWidth == null || leftSideBearing == null || x0 == null || y0 == null || x1 == null || y1 == null) {
            return 0;
        }
        long rectCountLong = 0;
        for (int i = 0; i < numRanges && i < ranges.length; i++) {
            StbttPackRange range = ranges[i];
            if (range == null || range.chardata_for_range == null) {
                continue;
            }
            int availableChars = Math.max(0, range.num_chars);
            availableChars = Math.min(availableChars, range.chardata_for_range.length);
            if (range.array_of_unicode_codepoints != null) {
                availableChars = Math.min(availableChars, range.array_of_unicode_codepoints.length);
            }
            if (availableChars <= 0) {
                continue;
            }
            rectCountLong += availableChars;
            if (rectCountLong > Integer.MAX_VALUE || rectCountLong > rects.length) {
                return 0;
            }
            for (int j = 0; j < availableChars; j++) {
                StbttPackedChar pc = range.chardata_for_range[j];
                if (pc != null) {
                    pc.x0 = pc.y0 = pc.x1 = pc.y1 = 0;
                }
            }
        }
        if (rectCountLong <= 0) {
            return 0;
        }
        int rectCount = (int) rectCountLong;
        for (int i = 0; i < rectCount; i++) {
            if (rects[i] == null) {
                return 0;
            }
        }
        int n = stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects, x0, y0, x1, y1);
        if (n <= 0) {
            return 0;
        }
        spc.resetPacking();
        stbtt_PackFontRangesPackRects(spc, rects, n);
        return stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public static int stbtt_PackFontRangesWithRects(StbttPackContext spc, ByteBuffer fontdata, int fontIndex,
                                                    StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return stbtt_PackFontRangesWithRects(spc, fontdata, fontIndex, ranges, numRanges, rects,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public static int stbtt_PackFontRangesWithRects(StbttPackContext spc, ByteBuffer fontdata, int fontIndex,
                                                    StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                                    AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                                    AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (fontdata == null) {
            return 0;
        }
        StbttFontInfo info = new StbttFontInfo();
        if (stbtt_InitFont(info, fontdata, stbtt_GetFontOffsetForIndex(fontdata, fontIndex)) == 0) {
            return 0;
        }
        return stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public static int stbtt_PackFontRanges(StbttPackContext spc, ByteBuffer fontdata, int fontIndex, StbttPackRange[] ranges, int numRanges) {
        if (spc == null || fontdata == null || ranges == null) {
            return 0;
        }
        long rectCountLong = 0;
        for (int i = 0; i < numRanges && i < ranges.length; i++) {
            StbttPackRange range = ranges[i];
            if (range == null || range.chardata_for_range == null) {
                continue;
            }
            int availableChars = Math.max(0, range.num_chars);
            availableChars = Math.min(availableChars, range.chardata_for_range.length);
            if (range.array_of_unicode_codepoints != null) {
                availableChars = Math.min(availableChars, range.array_of_unicode_codepoints.length);
            }
            if (availableChars <= 0) {
                continue;
            }
            rectCountLong += availableChars;
            if (rectCountLong > Integer.MAX_VALUE) {
                return 0;
            }
            int dataLen = availableChars;
            for (int j = 0; j < dataLen; j++) {
                StbttPackedChar pc = range.chardata_for_range[j];
                if (pc != null) {
                    pc.x0 = pc.y0 = pc.x1 = pc.y1 = 0;
                }
            }
        }
        if (rectCountLong <= 0) {
            return 0;
        }
        int rectCount = (int) rectCountLong;
        StbttFontInfo info = new StbttFontInfo();
        if (stbtt_InitFont(info, fontdata, stbtt_GetFontOffsetForIndex(fontdata, fontIndex)) == 0) {
            return 0;
        }
        StbrpRect[] tmp = new StbrpRect[rectCount];
        for (int i = 0; i < rectCount; i++) {
            tmp[i] = new StbrpRect();
        }
        int n = stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, tmp);
        if (n <= 0) {
            return 0;
        }
        spc.resetPacking();
        stbtt_PackFontRangesPackRects(spc, tmp, n);
        return stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, tmp);
    }

    /**
     * @deprecated Prefer {@link #stbtt_PackFontRanges(StbttPackContext, ByteBuffer, int, StbttPackRange[], int)}.
     */
    @Deprecated
    public static int stbtt_PackFontRanges(StbttPackContext spc, byte[] fontdata, int fontIndex, StbttPackRange[] ranges, int numRanges) {
        return stbtt_PackFontRanges(spc, fontdata == null ? null : ByteBuffer.wrap(fontdata), fontIndex, ranges, numRanges);
    }

    /**
     * @deprecated Prefer {@link #stbtt_PackFontRange(StbttPackContext, ByteBuffer, int, float, int, int, StbttPackedChar[])}.
     */
    @Deprecated
    public static int stbtt_PackFontRange(StbttPackContext spc, byte[] fontdata, int fontIndex, float fontSize,
                                         int firstUnicodeCodepointInRange, int numCharsInRange, StbttPackedChar[] chardataForRange) {
        StbttPackRange r = new StbttPackRange();
        r.font_size = fontSize;
        r.first_unicode_codepoint_in_range = firstUnicodeCodepointInRange;
        r.num_chars = numCharsInRange;
        r.chardata_for_range = chardataForRange;
        return stbtt_PackFontRanges(spc, fontdata, fontIndex, new StbttPackRange[]{r}, 1);
    }

    public static int stbtt_PackFontRange(StbttPackContext spc, ByteBuffer fontdata, int fontIndex, float fontSize,
                                          int firstUnicodeCodepointInRange, int numCharsInRange, StbttPackedChar[] chardataForRange) {
        StbttPackRange r = new StbttPackRange();
        r.font_size = fontSize;
        r.first_unicode_codepoint_in_range = firstUnicodeCodepointInRange;
        r.num_chars = numCharsInRange;
        r.chardata_for_range = chardataForRange;
        return stbtt_PackFontRanges(spc, fontdata, fontIndex, new StbttPackRange[]{r}, 1);
    }

    public static void stbtt_PackSetOversampling(StbttPackContext spc, int hOversample, int vOversample) {
        if (spc != null) {
            spc.h_oversample = clampOversample(hOversample);
            spc.v_oversample = clampOversample(vOversample);
        }
    }

    public static void stbtt_PackSetSkipMissingCodepoints(StbttPackContext spc, int skip) {
        if (spc != null) {
            spc.skip_missing = skip;
        }
    }

    public static void stbtt_PackSetRasterWorkspace(StbttPackContext spc, StbttRasterWorkspace workspace) {
        if (spc != null) {
            spc.rasterWorkspace = workspace;
        }
    }

    public static void stbtt_PackSetPrefilterWorkspace(StbttPackContext spc, int[] prefilterWorkspace) {
        if (spc != null) {
            spc.prefilterWorkspace = prefilterWorkspace;
        }
    }

    public static void stbtt_GetPackedQuad(StbttPackedChar[] chardata, int pw, int ph, int charIndex, AtomicReference<Float> xpos, AtomicReference<Float> ypos,
                                          StbttAlignedQuad q, int alignToInteger) {
        if (chardata == null || charIndex < 0 || charIndex >= chardata.length || q == null || pw <= 0 || ph <= 0) {
            return;
        }
        StbttPackedChar c = chardata[charIndex];
        if (c == null) {
            return;
        }
        float xposValue = xpos != null ? xpos.get() : 0f;
        float yposValue = ypos != null ? ypos.get() : 0f;
        float x;
        float y;

        if (alignToInteger != 0) {
            x = (float) Math.floor(xposValue + c.xoff + 0.5f);
            y = (float) Math.floor(yposValue + c.yoff + 0.5f);
            q.x0 = x;
            q.y0 = y;
            q.x1 = x + c.xoff2 - c.xoff;
            q.y1 = y + c.yoff2 - c.yoff;
        } else {
            x = xposValue + c.xoff;
            y = yposValue + c.yoff;
            q.x0 = x;
            q.y0 = y;
            q.x1 = xposValue + c.xoff2;
            q.y1 = yposValue + c.yoff2;
        }
        float ipw = 1.0f / pw;
        float iph = 1.0f / ph;
        q.s0 = c.x0 * ipw;
        q.t0 = c.y0 * iph;
        q.s1 = c.x1 * ipw;
        q.t1 = c.y1 * iph;

        if (xpos != null) {
            xpos.set(xpos.get() + c.xadvance);
        }
    }

    public static void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                                  float scaleX, float scaleY, float shiftX, float shiftY,
                                                                  int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                                  int codepoint) {
        stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, codepoint, null);
    }

    public static void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                                  float scaleX, float scaleY, float shiftX, float shiftY,
                                                                  int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                                  int codepoint, StbttRasterWorkspace workspace) {
        stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, codepoint, workspace, null);
    }

    public static void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                                  float scaleX, float scaleY, float shiftX, float shiftY,
                                                                  int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                                  int codepoint, StbttRasterWorkspace workspace,
                                                                  int[] prefilterWorkspace) {
        int glyph = info == null ? -1 : stbtt_FindGlyphIndex(info, codepoint);
        stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph, workspace, prefilterWorkspace);
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo, ByteBuffer, int, int, int, float, float, float, float, int, int, AtomicReference<Float>, AtomicReference<Float>, int)}.
     */
    @Deprecated
    public static void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, byte[] output, int outW, int outH, int outStride,
                                                                  float scaleX, float scaleY, float shiftX, float shiftY,
                                                                  int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                                  int codepoint) {
        stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output == null ? null : ByteBuffer.wrap(output), outW, outH, outStride, scaleX, scaleY, shiftX, shiftY, oversampleX, oversampleY, subX, subY, codepoint);
    }

    public static void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                             float scaleX, float scaleY, float shiftX, float shiftY,
                                                             int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                             int glyph) {
        stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph, null);
    }

    public static void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                             float scaleX, float scaleY, float shiftX, float shiftY,
                                                             int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                             int glyph, StbttRasterWorkspace workspace) {
        stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph, workspace, null);
    }

    public static void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                             float scaleX, float scaleY, float shiftX, float shiftY,
                                                             int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                             int glyph, StbttRasterWorkspace workspace,
                                                             int[] prefilterWorkspace) {
        int stride = outStride <= 0 ? outW : outStride;
        int hOver = clampOversample(oversampleX);
        int vOver = clampOversample(oversampleY);
        if (subX != null) {
            subX.set(stbtt_oversample_shift(hOver));
        }
        if (subY != null) {
            subY.set(stbtt_oversample_shift(vOver));
        }
        ByteBuffer target = writableSlice(output);
        if (target == null || outW <= 0 || outH <= 0 || info == null || glyph < 0) {
            return;
        }
        if ((hOver > 1 || vOver > 1) && prefilterWorkspace != null
                && stbtt_PrefilterWorkspaceFits(prefilterWorkspace) == 0) {
            return;
        }

        int renderW = outW - (hOver - 1);
        int renderH = outH - (vOver - 1);
        if (renderW > 0 && renderH > 0) {
            renderGlyphBitmapForGlyphToOutput(info, scaleX, scaleY, shiftX, shiftY, glyph, null, null, null, null,
                    target, renderW, renderH, stride, workspace);
        }
        if (hOver > 1) {
            stbtt__h_prefilter(target, outW, outH, stride, hOver, prefilterWorkspace);
        }
        if (vOver > 1) {
            stbtt__v_prefilter(target, outW, outH, stride, vOver, prefilterWorkspace);
        }
    }

    /**
     * @deprecated Prefer {@link #stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo, ByteBuffer, int, int, int, float, float, float, float, int, int, AtomicReference<Float>, AtomicReference<Float>, int)}.
     */
    @Deprecated
    public static void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, byte[] output, int outW, int outH, int outStride,
                                                             float scaleX, float scaleY, float shiftX, float shiftY,
                                                             int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                             int glyph) {
        stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output == null ? null : ByteBuffer.wrap(output), outW, outH, outStride, scaleX, scaleY, shiftX, shiftY, oversampleX, oversampleY, subX, subY, glyph);
    }

    private static int clampOversample(int oversample) {
        return oversample <= 1 ? 1 : Math.min(STBTT_MAX_OVERSAMPLE, oversample);
    }

    public static int stbtt_GetPrefilterWorkspaceSize() {
        return STBTT_MAX_OVERSAMPLE;
    }

    public static int stbtt_PrefilterWorkspaceFits(int[] prefilterWorkspace) {
        return prefilterWorkspace != null && prefilterWorkspace.length >= STBTT_MAX_OVERSAMPLE ? 1 : 0;
    }

    public static int stbtt_ResetPrefilterWorkspace(int[] prefilterWorkspace) {
        if (stbtt_PrefilterWorkspaceFits(prefilterWorkspace) == 0) {
            return 0;
        }
        Arrays.fill(prefilterWorkspace, 0, STBTT_MAX_OVERSAMPLE, 0);
        return 1;
    }

    private static float stbtt_oversample_shift(int oversample) {
        if (oversample <= 0) {
            return 0f;
        }
        return (float) -(oversample - 1) / (2.0f * (float) oversample);
    }

    private static void stbtt__h_prefilter(ByteBuffer pixels, int w, int h, int strideInBytes, int kernelWidth) {
        stbtt__h_prefilter(pixels, w, h, strideInBytes, kernelWidth, null);
    }

    private static void stbtt__h_prefilter(ByteBuffer pixels, int w, int h, int strideInBytes, int kernelWidth,
                                           int[] prefilterWorkspace) {
        if (pixels == null || pixels.isReadOnly() || w <= 0 || h <= 0 || strideInBytes <= 0) {
            return;
        }
        long required = (long) (h - 1) * strideInBytes + w;
        if (required < 0 || required > pixels.limit()) {
            return;
        }
        int kernel = clampOversample(kernelWidth);
        if (kernel <= 1) {
            return;
        }
        if (kernel > w) {
            return;
        }
        int safeW = w - kernel;
        int[] buffer = prefilterWorkspace;
        if (buffer == null) {
            buffer = new int[STBTT_MAX_OVERSAMPLE];
        } else if (buffer.length < STBTT_MAX_OVERSAMPLE) {
            return;
        }

        for (int j = 0; j < h; ++j) {
            int i;
            int total = 0;
            Arrays.fill(buffer, 0, kernel, 0);

            int row = (int) ((long) j * strideInBytes);
            switch (kernel) {
                case 2:
                    for (i = 0; i <= safeW; ++i) {
                        int px = pixels.get(row + i) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(row + i, (byte) (total / 2));
                    }
                    break;
                case 3:
                    for (i = 0; i <= safeW; ++i) {
                        int px = pixels.get(row + i) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(row + i, (byte) (total / 3));
                    }
                    break;
                case 4:
                    for (i = 0; i <= safeW; ++i) {
                        int px = pixels.get(row + i) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(row + i, (byte) (total / 4));
                    }
                    break;
                case 5:
                    for (i = 0; i <= safeW; ++i) {
                        int px = pixels.get(row + i) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(row + i, (byte) (total / 5));
                    }
                    break;
                default:
                    for (i = 0; i <= safeW; ++i) {
                        int px = pixels.get(row + i) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(row + i, (byte) (total / kernel));
                    }
                    break;
            }

            for (; i < w; ++i) {
                total -= buffer[i & STBTT__OVER_MASK];
                pixels.put(row + i, (byte) (total / kernel));
            }
        }
    }

    private static void stbtt__v_prefilter(ByteBuffer pixels, int w, int h, int strideInBytes, int kernelWidth) {
        stbtt__v_prefilter(pixels, w, h, strideInBytes, kernelWidth, null);
    }

    private static void stbtt__v_prefilter(ByteBuffer pixels, int w, int h, int strideInBytes, int kernelWidth,
                                           int[] prefilterWorkspace) {
        if (pixels == null || pixels.isReadOnly() || w <= 0 || h <= 0 || strideInBytes <= 0) {
            return;
        }
        long required = (long) (h - 1) * strideInBytes + w;
        if (required < 0 || required > pixels.limit()) {
            return;
        }
        int kernel = clampOversample(kernelWidth);
        if (kernel <= 1) {
            return;
        }
        if (kernel > h) {
            return;
        }
        int safeH = h - kernel;
        int[] buffer = prefilterWorkspace;
        if (buffer == null) {
            buffer = new int[STBTT_MAX_OVERSAMPLE];
        } else if (buffer.length < STBTT_MAX_OVERSAMPLE) {
            return;
        }

        for (int j = 0; j < w; ++j) {
            int i;
            int total = 0;
            Arrays.fill(buffer, 0, kernel, 0);

            switch (kernel) {
                case 2:
                    for (i = 0; i <= safeH; ++i) {
                        int idx = (int) ((long) i * strideInBytes + j);
                        int px = pixels.get(idx) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(idx, (byte) (total / 2));
                    }
                    break;
                case 3:
                    for (i = 0; i <= safeH; ++i) {
                        int idx = (int) ((long) i * strideInBytes + j);
                        int px = pixels.get(idx) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(idx, (byte) (total / 3));
                    }
                    break;
                case 4:
                    for (i = 0; i <= safeH; ++i) {
                        int idx = (int) ((long) i * strideInBytes + j);
                        int px = pixels.get(idx) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(idx, (byte) (total / 4));
                    }
                    break;
                case 5:
                    for (i = 0; i <= safeH; ++i) {
                        int idx = (int) ((long) i * strideInBytes + j);
                        int px = pixels.get(idx) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(idx, (byte) (total / 5));
                    }
                    break;
                default:
                    for (i = 0; i <= safeH; ++i) {
                        int idx = (int) ((long) i * strideInBytes + j);
                        int px = pixels.get(idx) & 0xFF;
                        total += px - buffer[i & STBTT__OVER_MASK];
                        buffer[(i + kernel) & STBTT__OVER_MASK] = px;
                        pixels.put(idx, (byte) (total / kernel));
                    }
                    break;
            }

            for (; i < h; ++i) {
                int idx = (int) ((long) i * strideInBytes + j);
                total -= buffer[i & STBTT__OVER_MASK];
                pixels.put(idx, (byte) (total / kernel));
            }
        }
    }

    public static void stbtt_Rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                                       float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff, int invert) {
        stbtt_Rasterize(result, flatnessInPixels, vertices, numVerts, scaleX, scaleY, shiftX, shiftY,
                xOff, yOff, invert, null);
    }

    public static void stbtt_Rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                                       float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff,
                                       int invert, StbttRasterWorkspace workspace) {
        if (result == null || vertices == null || numVerts <= 0 || result.data == null || result.data.isReadOnly()
                || result.width <= 0 || result.height <= 0) {
            return;
        }
        float rasterScaleY = invert != 0 ? scaleY : -scaleY;
        ByteBuffer target = writableSlice(result.data);
        if (target == null) {
            return;
        }
        int stride = result.stride <= 0 ? result.width : Math.max(result.width, result.stride);
        rasterizeGlyphFromVerticesToOutput(vertices, numVerts, scaleX, rasterScaleY, shiftX, shiftY,
                target, result.width, result.height, stride, flatnessInPixels, xOff, yOff, workspace);
    }

    private static GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, int glyph, AtomicReference<Float> sx, AtomicReference<Float> sy,
                                             AtomicInteger outW, AtomicInteger outH, AtomicInteger xoff, AtomicInteger yoff) {
        return stbtt_GetGlyphBitmapSubpixel(info, sx.get(), sy.get(), 0f, 0f, glyph, outW, outH, xoff, yoff);
    }

    private static void fillBitmap(byte[] target, int width, int height, int x, int y, int w, int h, GlyphBitmap src) {
        fillBitmap(target == null ? null : ByteBuffer.wrap(target), width, height, x, y, w, h, src);
    }

    private static void fillBitmap(ByteBuffer target, int width, int height, int x, int y, int w, int h, GlyphBitmap src) {
        if (target == null || target.isReadOnly() || src == null || src.data == null || width <= 0 || height <= 0
                || w <= 0 || h <= 0 || src.width <= 0 || src.height <= 0) {
            return;
        }
        ByteBuffer srcBuf = src.data;
        int srcStride = src.stride <= 0 ? src.width : Math.max(src.width, src.stride);
        if ((long) (height - 1) * width + width > target.limit()
                || (long) (src.height - 1) * srcStride + src.width > srcBuf.limit()) {
            return;
        }
        for (int j = 0; j < h; j++) {
            long pyLong = (long) y + j;
            if (pyLong < Integer.MIN_VALUE || pyLong > Integer.MAX_VALUE) {
                continue;
            }
            int py = (int) pyLong;
            if (py < 0 || py >= height) {
                continue;
            }
            for (int i = 0; i < w; i++) {
                long pxLong = (long) x + i;
                if (pxLong < Integer.MIN_VALUE || pxLong > Integer.MAX_VALUE) {
                    continue;
                }
                int px = (int) pxLong;
                if (px < 0 || px >= width) {
                    continue;
                }
                long dst = (long) py * width + px;
                long si = (long) j * srcStride + i;
                if (dst >= 0 && dst < target.limit() && si >= 0 && si < srcBuf.limit()) {
                    target.put((int) dst, srcBuf.get((int) si));
                }
            }
        }
    }

    private static void copyBitmapToOutput(byte[] output, int outW, int outH, int outStride,
                                          int bmpW, int bmpH, GlyphBitmap bmp, int xoff, int yoff) {
        copyBitmapToOutput(output == null ? null : ByteBuffer.wrap(output), outW, outH, outStride, bmpW, bmpH, bmp, xoff, yoff);
    }

    private static void copyBitmapToOutput(ByteBuffer output, int outW, int outH, int outStride,
                                          int bmpW, int bmpH, GlyphBitmap bmp, int xoff, int yoff) {
        ByteBuffer target = writableSlice(output);
        if (target == null || bmp == null) {
            return;
        }
        if (outW <= 0 || outH <= 0 || bmpW <= 0 || bmpH <= 0) {
            return;
        }
        int dstStride = Math.max(outW, outStride);
        fillBitmap(target, dstStride, outH, xoff, yoff, bmpW, bmpH, bmp);
    }

    private static float distancePointSegment(float px, float py, float x0, float y0, float x1, float y1) {
        return distancePointSegment(px, py, x0, y0, x1, y1, 0f);
    }

    private static float distancePointSegment(float px, float py, float x0, float y0, float x1, float y1, float precomputedInvLen) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len2 = dx * dx + dy * dy;
        if (len2 <= 0f || precomputedInvLen < 0f) {
            float ox = px - x0;
            float oy = py - y0;
            return (float) Math.sqrt(ox * ox + oy * oy);
        }
        float invLen2 = precomputedInvLen > 0f ? precomputedInvLen * precomputedInvLen : 1f / len2;
        float t = ((px - x0) * dx + (py - y0) * dy) * invLen2;
        if (t < 0f) {
            t = 0f;
        } else if (t > 1f) {
            t = 1f;
        }
        float cx = x0 + t * dx;
        float cy = y0 + t * dy;
        float ox = px - cx;
        float oy = py - cy;
        return (float) Math.sqrt(ox * ox + oy * oy);
    }

    private static float sdfDistanceLineStb(float sx, float sy, float x0, float y0, float x1, float y1, float precomputedInvLen) {
        float dist2 = (x0 - sx) * (x0 - sx) + (y0 - sy) * (y0 - sy);
        float minDist = (float) Math.sqrt(dist2);
        if (precomputedInvLen == 0.0f) {
            return minDist;
        }
        float dist = Math.abs((x1 - x0) * (y0 - sy) - (y1 - y0) * (x0 - sx)) * precomputedInvLen;
        if (dist < minDist) {
            float dx = x1 - x0;
            float dy = y1 - y0;
            float px = x0 - sx;
            float py = y0 - sy;
            float t = -(px * dx + py * dy) / (dx * dx + dy * dy);
            if (t >= 0.0f && t <= 1.0f) {
                minDist = dist;
            }
        }
        return minDist;
    }

    private static float quadPoint(float p0, float p1, float p2, float t) {
        float omt = 1f - t;
        return omt * omt * p0 + 2f * omt * t * p1 + t * t * p2;
    }

    private static float cubicPoint(float p0, float p1, float p2, float p3, float t) {
        float omt = 1f - t;
        return omt * omt * omt * p0 + 3f * omt * omt * t * p1 + 3f * omt * t * t * p2 + t * t * t * p3;
    }

    private static float cuberoot(float x) {
        return x < 0f ? -(float) Math.pow(-x, 1.0 / 3.0) : (float) Math.pow(x, 1.0 / 3.0);
    }

    private static int solveCubic(float a, float b, float c, float[] roots) {
        float s = -a / 3f;
        float p = b - a * a / 3f;
        float q = a * (2f * a * a - 9f * b) / 27f + c;
        float p3 = p * p * p;
        float d = q * q + 4f * p3 / 27f;
        if (d >= 0f) {
            float z = (float) Math.sqrt(d);
            float u = cuberoot((-q + z) / 2f);
            float v = cuberoot((-q - z) / 2f);
            roots[0] = s + u + v;
            return 1;
        }
        float u = (float) Math.sqrt(-p / 3f);
        float v = (float) Math.acos(-Math.sqrt(-27f / p3) * q / 2f) / 3f;
        float m = (float) Math.cos(v);
        float n = (float) Math.cos(v - Math.PI / 2.0) * 1.732050808f;
        roots[0] = s + u * 2f * m;
        roots[1] = s - u * (m + n);
        roots[2] = s - u * (m - n);
        return 3;
    }

    private static float distancePointQuadratic(float px, float py, float x0, float y0, float cx, float cy, float x1, float y1, float[] roots) {
        return distancePointQuadratic(px, py, x0, y0, cx, cy, x1, y1, roots, 0f);
    }

    private static float distancePointQuadratic(float px, float py, float x0, float y0, float cx, float cy, float x1, float y1,
                                                float[] roots, float precomputedAInv) {
        final float eps = 1f / 1024f;
        final float eps2 = eps * eps;
        float ax = cx - x0;
        float ay = cy - y0;
        float bx = x0 - 2f * cx + x1;
        float by = y0 - 2f * cy + y1;
        float mx = x0 - px;
        float my = y0 - py;
        float len2 = bx * bx + by * by;
        float best2 = (x0 - px) * (x0 - px) + (y0 - py) * (y0 - py);
        int count = 0;

        if (precomputedAInv == 0f && len2 < eps2) {
            float a = 3f * (ax * bx + ay * by);
            float b = 2f * (ax * ax + ay * ay) + (mx * bx + my * by);
            float c = mx * ax + my * ay;
            if (Math.abs(a) < eps2) {
                if (Math.abs(b) >= eps2) {
                    roots[count++] = -c / b;
                }
            } else {
                float discriminant = b * b - 4f * a * c;
                if (discriminant >= 0f) {
                    float root = (float) Math.sqrt(discriminant);
                    roots[count++] = (-b - root) / (2f * a);
                    roots[count++] = (-b + root) / (2f * a);
                }
            }
        } else {
            float aInv = precomputedAInv != 0f ? precomputedAInv : 1f / len2;
            float b = 3f * (ax * bx + ay * by) * aInv;
            float c = (2f * (ax * ax + ay * ay) + (mx * bx + my * by)) * aInv;
            float d = (mx * ax + my * ay) * aInv;
            count = solveCubic(b, c, d, roots);
        }

        for (int i = 0; i < count; i++) {
            float t = roots[i];
            if (t >= 0f && t <= 1f) {
                float qx = quadPoint(x0, cx, x1, t);
                float qy = quadPoint(y0, cy, y1, t);
                float dx = qx - px;
                float dy = qy - py;
                float dist2 = dx * dx + dy * dy;
                if (dist2 < best2) {
                    best2 = dist2;
                }
            }
        }
        return (float) Math.sqrt(best2);
    }

    private static float distancePointCubic(float px, float py, float x0, float y0, float cx0, float cy0, float cx1, float cy1, float x1, float y1) {
        float best = Float.POSITIVE_INFINITY;
        float lastX = x0;
        float lastY = y0;
        for (int i = 1; i <= 32; i++) {
            float t = i / 32f;
            float qx = cubicPoint(x0, cx0, cx1, x1, t);
            float qy = cubicPoint(y0, cy0, cy1, y1, t);
            best = Math.min(best, distancePointSegment(px, py, lastX, lastY, qx, qy));
            lastX = qx;
            lastY = qy;
        }
        return best;
    }

    private static void precomputeSDFEdges(GlyphVertex[] verts, int nVerts, float scaleX, float scaleY, float[] precompute) {
        if (precompute == null) {
            return;
        }
        final float eps = 1f / 1024f;
        final float eps2 = eps * eps;
        float penX = 0f;
        float penY = 0f;
        boolean hasPen = false;
        for (int i = 0; i < nVerts; i++) {
            precompute[i] = 0f;
            GlyphVertex v = verts[i];
            if (v == null) {
                continue;
            }
            float x = v.x * scaleX;
            float y = v.y * scaleY;
            if (v.type == GlyphVertex.STBTT_vmove) {
                penX = x;
                penY = y;
                hasPen = true;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vline) {
                float dx = x - penX;
                float dy = y - penY;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                precompute[i] = dist < eps ? 0f : 1f / dist;
                penX = x;
                penY = y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcurve) {
                float cx = v.cx * scaleX;
                float cy = v.cy * scaleY;
                float bx = penX - 2f * cx + x;
                float by = penY - 2f * cy + y;
                float len2 = bx * bx + by * by;
                precompute[i] = len2 >= eps2 ? 1f / len2 : 0f;
                penX = x;
                penY = y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcubic) {
                penX = x;
                penY = y;
            }
        }
    }

    private static float sdfMinDistanceToShape(GlyphVertex[] verts, int nVerts, float sx, float sy, float scaleX, float scaleY, float[] roots) {
        return sdfMinDistanceToShape(verts, nVerts, sx, sy, scaleX, scaleY, roots, null);
    }

    private static float sdfMinDistanceToShape(GlyphVertex[] verts, int nVerts, float sx, float sy, float scaleX, float scaleY,
                                               float[] roots, float[] precompute) {
        float best = Float.POSITIVE_INFINITY;
        float penX = 0f;
        float penY = 0f;
        boolean hasPen = false;
        for (int i = 0; i < nVerts; i++) {
            GlyphVertex v = verts[i];
            if (v == null) {
                continue;
            }
            float x = v.x * scaleX;
            float y = v.y * scaleY;
            if (v.type == GlyphVertex.STBTT_vmove) {
                penX = x;
                penY = y;
                hasPen = true;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vline) {
                float invLen = precompute != null ? precompute[i] : 0f;
                best = Math.min(best, sdfDistanceLineStb(sx, sy, x, y, penX, penY, invLen));
                penX = x;
                penY = y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcurve) {
                float cx = v.cx * scaleX;
                float cy = v.cy * scaleY;
                float aInv = precompute != null ? precompute[i] : 0f;
                best = Math.min(best, distancePointQuadratic(sx, sy, x, y, cx, cy, penX, penY, roots, aInv));
                penX = x;
                penY = y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcubic) {
                penX = x;
                penY = y;
            }
        }
        return best == Float.POSITIVE_INFINITY ? 999999f : best;
    }

    private static int crossingSegment(float x, float y, float x0, float y0, float x1, float y1) {
        if (y > Math.min(y0, y1) && y < Math.max(y0, y1) && x > Math.min(x0, x1)) {
            float xIntersect = (y - y0) / (y1 - y0) * (x1 - x0) + x0;
            if (xIntersect < x) {
                return y0 < y1 ? 1 : -1;
            }
        }
        return 0;
    }

    private static int crossingQuadraticX(float x, float y, float x0, float y0, float cx, float cy, float x1, float y1) {
        if ((x0 == cx && y0 == cy) || (cx == x1 && cy == y1)) {
            return crossingSegment(x, y, x0, y0, x1, y1);
        }
        float minX = Math.min(x0, Math.min(cx, x1));
        float minY = Math.min(y0, Math.min(cy, y1));
        float maxY = Math.max(y0, Math.max(cy, y1));
        if (!(y > minY && y < maxY && x > minX)) {
            return 0;
        }

        float a = y0 - 2f * cy + y1;
        float b = cy - y0;
        float c = y0 - y;
        float root0 = 0f;
        float root1 = 0f;
        int count = 0;
        if (a != 0f) {
            float discriminant = b * b - a * c;
            if (discriminant > 0f) {
                float inv = -1f / a;
                float d = (float) Math.sqrt(discriminant);
                float s0 = (b + d) * inv;
                float s1 = (b - d) * inv;
                if (s0 >= 0f && s0 <= 1f) {
                    root0 = s0;
                    count = 1;
                }
                if (d > 0f && s1 >= 0f && s1 <= 1f) {
                    if (count == 0) {
                        root0 = s1;
                    } else {
                        root1 = s1;
                    }
                    count++;
                }
            }
        } else if (b != 0f) {
            float s = c / (-2f * b);
            if (s >= 0f && s <= 1f) {
                root0 = s;
                count = 1;
            }
        }

        int winding = 0;
        for (int i = 0; i < count; i++) {
            float t = i == 0 ? root0 : root1;
            float qx = quadPoint(x0, cx, x1, t);
            if (qx < x) {
                float derivative = a * t + b;
                winding += derivative < 0f ? -1 : 1;
            }
        }
        return winding;
    }

    private static int computeCrossingsX(float x, float y, GlyphVertex[] verts, int nVerts) {
        float yFrac = y - (float) Math.floor(y);
        if (yFrac < 0.01f) {
            y += 0.01f;
        } else if (yFrac > 0.99f) {
            y -= 0.01f;
        }

        int winding = 0;
        float penX = 0f;
        float penY = 0f;
        boolean hasPen = false;
        for (int i = 0; i < nVerts; i++) {
            GlyphVertex v = verts[i];
            if (v == null) {
                continue;
            }
            if (v.type == GlyphVertex.STBTT_vmove) {
                penX = v.x;
                penY = v.y;
                hasPen = true;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vline) {
                winding += crossingSegment(x, y, penX, penY, v.x, v.y);
                penX = v.x;
                penY = v.y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcurve) {
                winding += crossingQuadraticX(x, y, penX, penY, v.cx, v.cy, v.x, v.y);
                penX = v.x;
                penY = v.y;
            } else if (hasPen && v.type == GlyphVertex.STBTT_vcubic) {
                penX = v.x;
                penY = v.y;
            }
        }
        return winding;
    }


}
