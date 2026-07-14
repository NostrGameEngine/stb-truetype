package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.util.function.IntFunction;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * An initialized font face backed by a TrueType, OpenType or collection buffer.
 *
 * Instances are normally created by {@link StbTrueType}. A font owns its parsed
 * state and allocator; glyph-specific operations are exposed through
 * {@link #glyph(int)} and {@link #glyphByIndex(int)}.
 */
public final class StbFont {

    private static final IntFunction<ByteBuffer> DEFAULT_ALLOCATOR = ByteBuffer::allocate;

    private final StbttFontInfo info = new StbttFontInfo();
    private final TrueTypeContext context;
    private ByteBuffer fontData;
    private int fontOffset = -1;
    private int cachedFontIndex = -2;

    public StbFont() {
        this(DEFAULT_ALLOCATOR);
    }

    public StbFont(IntFunction<ByteBuffer> allocator) {
        this.context = new TrueTypeContext(allocator == null ? DEFAULT_ALLOCATOR : allocator);
    }

    public StbttFontInfo info() {
        return info;
    }

    public IntFunction<ByteBuffer> getAllocator() {
        return context.getAllocator();
    }

    /** Returns the glyph mapped from a Unicode code point. */
    public StbGlyph glyph(int codepoint) {
        requireInitialized();
        if (!Character.isValidCodePoint(codepoint)) {
            throw new IllegalArgumentException("Invalid Unicode code point: " + codepoint);
        }
        return new StbGlyph(this, codepoint, findGlyphIndex(codepoint));
    }

    /** Returns a glyph by its font-local glyph index. */
    public StbGlyph glyphByIndex(int glyphIndex) {
        requireInitialized();
        if (glyphIndex < 0) {
            throw new IllegalArgumentException("Glyph index must be non-negative");
        }
        return new StbGlyph(this, -1, glyphIndex);
    }

    /** Returns a read-only view of the bytes backing this font. */
    public ByteBuffer getData() {
        requireInitialized();
        return fontData.asReadOnlyBuffer();
    }

    /** Idiomatic alias for {@link #getFontVMetrics()}. */
    public FontMetrics getMetrics() {
        requireInitialized();
        return getFontVMetrics();
    }

    /** Idiomatic alias for {@link #getFontBoundingBox()}. */
    public GlyphBounds getBounds() {
        requireInitialized();
        return getFontBoundingBox();
    }

    /** Returns kerning in unscaled font units for two glyph objects. */
    public int getKerning(StbGlyph left, StbGlyph right) {
        if (left == null || right == null || left.getFont() != this || right.getFont() != this) {
            throw new IllegalArgumentException("Both glyphs must belong to this font");
        }
        return getGlyphKernAdvance(left.getIndex(), right.getIndex());
    }

    private void requireInitialized() {
        if (!isInitialized()) {
            throw new StbTrueTypeException("Font is not initialized");
        }
    }

    public int init(ByteBuffer fontData) {
        return init(fontData, 0);
    }

    public int init(ByteBuffer fontData, int offset) {
        ByteBuffer readOnlyFontData = fontData == null ? null : fontData.asReadOnlyBuffer();
        int result = context.stbtt_InitFont(info, readOnlyFontData, offset);
        this.fontData = result == 0 ? null : readOnlyFontData;
        fontOffset = result == 0 ? -1 : offset;
        cachedFontIndex = -2;
        return result;
    }

    /**
     * @deprecated Prefer {@link #init(ByteBuffer, int)} to keep the API ByteBuffer-only.
     */
    @Deprecated
    public int init(byte[] fontData, int offset) {
        if (fontData == null) {
            return init((ByteBuffer) null, offset);
        }
        return init(ByteBuffer.wrap(fontData), offset);
    }

    public boolean isInitialized() {
        return info.isInitialized();
    }

    public int getFontOffset() {
        return fontOffset;
    }

    public int getFontOffsetForIndex(int index) {
        if (fontData == null) {
            return -1;
        }
        return TrueTypeEngine.stbtt_GetFontOffsetForIndex(fontData, index);
    }

    public int getFontOffsetForIndex(ByteBuffer data, int index) {
        return TrueTypeEngine.stbtt_GetFontOffsetForIndex(data, index);
    }

    public int getNumberOfFonts() {
        if (fontData == null) {
            return -1;
        }
        return TrueTypeEngine.stbtt_GetNumberOfFonts(fontData);
    }

    public int getNumberOfFonts(ByteBuffer data) {
        return TrueTypeEngine.stbtt_GetNumberOfFonts(data);
    }

    /**
     * @deprecated Prefer {@link #findMatchingFont(ByteBuffer, int, int)}
     * to pass UTF-8 bytes directly without constructing a Java String.
     */
    @Deprecated
    public int findMatchingFont(String name, int flags) {
        if (fontData == null) {
            return -1;
        }
        return context.stbtt_FindMatchingFont(fontData, name, flags);
    }

    public int findMatchingFont(ByteBuffer nameUtf8, int nameLen, int flags) {
        if (fontData == null) {
            return -1;
        }
        return context.stbtt_FindMatchingFont(fontData, nameUtf8, nameLen, flags);
    }

    /**
     * @deprecated Prefer {@link #findMatchingFont(ByteBuffer, int, int)}.
     */
    @Deprecated
    public int findMatchingFont(byte[] nameUtf8, int nameLen, int flags) {
        if (fontData == null || nameUtf8 == null) {
            return -1;
        }
        return context.stbtt_FindMatchingFont(fontData, ByteBuffer.wrap(nameUtf8), nameLen, flags);
    }

    public int getFontIndex() {
        return getCurrentFontIndex();
    }

    public int getKerningTableLength() {
        return TrueTypeEngine.stbtt_GetKerningTableLength(info);
    }

    public int getKerningTable(StbttKerningEntry[] table) {
        return TrueTypeEngine.stbtt_GetKerningTable(info, table, table == null ? 0 : table.length);
    }

    public int resetKerningEntries(StbttKerningEntry[] entries, int numEntries) {
        return context.stbtt_ResetKerningEntries(entries, numEntries);
    }

    public int resetKerningEntry(StbttKerningEntry entry) {
        return context.stbtt_ResetKerningEntry(entry);
    }

    public int bakeFontBitmap(float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                             int numChars, StbttBakedChar[] chardata) {
        if (fontData == null) {
            return 0;
        }
        return context.stbtt_BakeFontBitmap(fontData, fontOffset, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata);
    }

    public int bakeFontBitmap(float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                             int numChars, StbttBakedChar[] chardata,
                             AtomicInteger advanceWidth, AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                             StbttRasterWorkspace workspace) {
        if (!info.isInitialized()) {
            return 0;
        }
        return context.stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata,
                advanceWidth, boxX0, boxY0, boxX1, boxY1, workspace);
    }

    public int bakeFontBitmap(float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                             int numChars, StbttBakedChar[] chardata, StbttRasterWorkspace workspace) {
        if (!info.isInitialized()) {
            return 0;
        }
        return context.stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata, workspace);
    }

    public void getBakedQuad(StbttBakedChar[] chardata, int pw, int ph, int charIndex,
                             AtomicReference<Float> xpos, AtomicReference<Float> ypos, StbttAlignedQuad q, int openglFillRule) {
        TrueTypeEngine.stbtt_GetBakedQuad(chardata, pw, ph, charIndex, xpos, ypos, q, openglFillRule);
    }

    public void getFontVMetrics(AtomicInteger ascent, AtomicInteger descent, AtomicInteger lineGap) {
        TrueTypeEngine.stbtt_GetFontVMetrics(info, ascent, descent, lineGap);
    }

    public FontMetrics getFontVMetrics() {
        AtomicInteger ascent = new AtomicInteger();
        AtomicInteger descent = new AtomicInteger();
        AtomicInteger lineGap = new AtomicInteger();
        getFontVMetrics(ascent, descent, lineGap);
        return new FontMetrics(ascent.get(), descent.get(), lineGap.get());
    }

    public float scaleForPixelHeight(float pixels) {
        return context.stbtt_ScaleForPixelHeight(info, pixels);
    }

    public float scaleForMappingEmToPixels(float pixels) {
        return context.stbtt_ScaleForMappingEmToPixels(info, pixels);
    }

    public void getScaledFontVMetrics(int index, float size, AtomicReference<Float> ascent, AtomicReference<Float> descent, AtomicReference<Float> lineGap) {
        if (fontData == null) {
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
        TrueTypeEngine.stbtt_GetScaledFontVMetrics(fontData, index, size, ascent, descent, lineGap);
    }

    public ScaledFontMetrics getScaledFontVMetrics(int index, float size) {
        AtomicReference<Float> ascent = new AtomicReference<>(0f);
        AtomicReference<Float> descent = new AtomicReference<>(0f);
        AtomicReference<Float> lineGap = new AtomicReference<>(0f);
        getScaledFontVMetrics(index, size, ascent, descent, lineGap);
        return new ScaledFontMetrics(ascent.get(), descent.get(), lineGap.get());
    }

    public int findGlyphIndex(int codepoint) {
        return TrueTypeEngine.stbtt_FindGlyphIndex(info, codepoint);
    }

    public int getCodepointHMetrics(int codepoint, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        return TrueTypeEngine.stbtt_GetCodepointHMetrics(info, codepoint, advanceWidth, leftSideBearing);
    }

    public GlyphMetrics getCodepointHMetrics(int codepoint) {
        AtomicInteger advanceWidth = new AtomicInteger();
        AtomicInteger leftSideBearing = new AtomicInteger();
        getCodepointHMetrics(codepoint, advanceWidth, leftSideBearing);
        return new GlyphMetrics(advanceWidth.get(), leftSideBearing.get());
    }

    public int getFontVMetricsOS2(AtomicInteger ascender, AtomicInteger descender, AtomicInteger lineGap) {
        return TrueTypeEngine.stbtt_GetFontVMetricsOS2(info, ascender, descender, lineGap);
    }

    public FontMetrics getFontVMetricsOS2() {
        AtomicInteger ascender = new AtomicInteger();
        AtomicInteger descender = new AtomicInteger();
        AtomicInteger lineGap = new AtomicInteger();
        getFontVMetricsOS2(ascender, descender, lineGap);
        return new FontMetrics(ascender.get(), descender.get(), lineGap.get());
    }

    public void getFontBoundingBox(AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetFontBoundingBox(info, x0, y0, x1, y1);
    }

    public GlyphBounds getFontBoundingBox() {
        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        getFontBoundingBox(x0, y0, x1, y1);
        return new GlyphBounds(x0.get(), y0.get(), x1.get(), y1.get());
    }

    public int getCodepointKernAdvance(int codepoint1, int codepoint2) {
        return TrueTypeEngine.stbtt_GetCodepointKernAdvance(info, codepoint1, codepoint2);
    }

    public int getGlyphKernAdvance(int glyph1, int glyph2) {
        return TrueTypeEngine.stbtt_GetGlyphKernAdvance(info, glyph1, glyph2);
    }

    public int getCodepointBox(int codepoint, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetCodepointBox(info, codepoint, x0, y0, x1, y1);
    }

    public GlyphBounds getCodepointBox(int codepoint) {
        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        int hasBox = getCodepointBox(codepoint, x0, y0, x1, y1);
        return hasBox == 0 ? null : new GlyphBounds(x0.get(), y0.get(), x1.get(), y1.get());
    }

    public int getGlyphHMetrics(int glyphIndex, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        return TrueTypeEngine.stbtt_GetGlyphHMetrics(info, glyphIndex, advanceWidth, leftSideBearing);
    }

    public GlyphMetrics getGlyphHMetrics(int glyphIndex) {
        AtomicInteger advanceWidth = new AtomicInteger();
        AtomicInteger leftSideBearing = new AtomicInteger();
        getGlyphHMetrics(glyphIndex, advanceWidth, leftSideBearing);
        return new GlyphMetrics(advanceWidth.get(), leftSideBearing.get());
    }

    public int getGlyphBox(int glyphIndex, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetGlyphBox(info, glyphIndex, x0, y0, x1, y1);
    }

    public GlyphBounds getGlyphBox(int glyphIndex) {
        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        int hasBox = getGlyphBox(glyphIndex, x0, y0, x1, y1);
        return hasBox == 0 ? null : new GlyphBounds(x0.get(), y0.get(), x1.get(), y1.get());
    }

    public int getCodepointBitmapBoxSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                            AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapBoxSubpixel(info, scaleX, scaleY, shiftX, shiftY,
                codepoint, x0, y0, x1, y1);
    }

    public GlyphBounds getCodepointBitmapBoxSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY) {
        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        getCodepointBitmapBoxSubpixel(codepoint, scaleX, scaleY, shiftX, shiftY, x0, y0, x1, y1);
        return new GlyphBounds(x0.get(), y0.get(), x1.get(), y1.get());
    }

    public GlyphBounds getCodepointBitmapBox(int codepoint, float scaleX, float scaleY) {
        return getCodepointBitmapBoxSubpixel(codepoint, scaleX, scaleY, 0f, 0f);
    }

    public int getGlyphBitmapBoxSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                        AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapBoxSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                x0, y0, x1, y1);
    }

    public GlyphBounds getGlyphBitmapBoxSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY) {
        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        getGlyphBitmapBoxSubpixel(glyphIndex, scaleX, scaleY, shiftX, shiftY, x0, y0, x1, y1);
        return new GlyphBounds(x0.get(), y0.get(), x1.get(), y1.get());
    }

    public GlyphBounds getGlyphBitmapBox(int glyphIndex, float scaleX, float scaleY) {
        return getGlyphBitmapBoxSubpixel(glyphIndex, scaleX, scaleY, 0f, 0f);
    }

    public int getGlyphBitmapSize(int glyphIndex, float scaleX, float scaleY,
                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmapSize(info, glyphIndex, scaleX, scaleY, width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getGlyphBitmapInfo(int glyphIndex, float scaleX, float scaleY) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getGlyphBitmapSize(glyphIndex, scaleX, scaleY, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getGlyphBitmapSize(int glyphIndex, float scaleX, float scaleY, int strideInBytes,
                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmapSize(info, glyphIndex, scaleX, scaleY, strideInBytes, width, height, xoff, yoff);
    }

    public int getGlyphBitmapSize(int glyphIndex, float scaleX, float scaleY,
                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapSize(info, glyphIndex, scaleX, scaleY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapSize(int glyphIndex, float scaleX, float scaleY, int strideInBytes,
                                  AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapSize(info, glyphIndex, scaleX, scaleY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmapSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getGlyphBitmapInfoSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getGlyphBitmapSizeSubpixel(glyphIndex, scaleX, scaleY, shiftX, shiftY, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getGlyphBitmapSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY, int strideInBytes,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmapSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff);
    }

    public int getGlyphBitmapSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY, int strideInBytes,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapByteSize(int glyphIndex, float scaleX, float scaleY) {
        return context.stbtt_GetGlyphBitmapByteSize(info, glyphIndex, scaleX, scaleY);
    }

    public int getGlyphBitmapByteSize(int glyphIndex, float scaleX, float scaleY, int strideInBytes) {
        return context.stbtt_GetGlyphBitmapByteSize(info, glyphIndex, scaleX, scaleY, strideInBytes);
    }

    public int getGlyphBitmapByteSize(int glyphIndex, float scaleX, float scaleY,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapByteSize(info, glyphIndex, scaleX, scaleY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapByteSize(int glyphIndex, float scaleX, float scaleY, int strideInBytes,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapByteSize(info, glyphIndex, scaleX, scaleY, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapByteSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY) {
        return context.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY);
    }

    public int getGlyphBitmapByteSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                              int strideInBytes) {
        return context.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                strideInBytes);
    }

    public int getGlyphBitmapByteSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphBitmapByteSizeSubpixel(int glyphIndex, float scaleX, float scaleY, float shiftX, float shiftY,
                                              int strideInBytes,
                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyphIndex, scaleX, scaleY, shiftX, shiftY,
                strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapSize(int codepoint, float scaleX, float scaleY,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getCodepointBitmapInfo(int codepoint, float scaleX, float scaleY) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getCodepointBitmapSize(codepoint, scaleX, scaleY, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getCodepointBitmapSize(int codepoint, float scaleX, float scaleY, int strideInBytes,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, strideInBytes, width, height, xoff, yoff);
    }

    public int getCodepointBitmapSize(int codepoint, float scaleX, float scaleY,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapSize(int codepoint, float scaleX, float scaleY, int strideInBytes,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getCodepointBitmapInfoSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getCodepointBitmapSizeSubpixel(codepoint, scaleX, scaleY, shiftX, shiftY, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getCodepointBitmapSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY, int strideInBytes,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff);
    }

    public int getCodepointBitmapSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY, int strideInBytes,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                              AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapByteSize(int codepoint, float scaleX, float scaleY) {
        return context.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY);
    }

    public int getCodepointBitmapByteSize(int codepoint, float scaleX, float scaleY, int strideInBytes) {
        return context.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY, strideInBytes);
    }

    public int getCodepointBitmapByteSize(int codepoint, float scaleX, float scaleY,
                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapByteSize(int codepoint, float scaleX, float scaleY, int strideInBytes,
                                          AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapByteSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY) {
        return context.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY);
    }

    public int getCodepointBitmapByteSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                                  int strideInBytes) {
        return context.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                strideInBytes);
    }

    public int getCodepointBitmapByteSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointBitmapByteSizeSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                                  int strideInBytes,
                                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointShape(int codepoint, GlyphVertex[] outVertices) {
        return context.stbtt_GetCodepointShape(info, codepoint, outVertices);
    }

    public int getCodepointShapeCount(int codepoint) {
        return context.stbtt_GetCodepointShapeCount(info, codepoint);
    }

    public GlyphVertex[] getCodepointShape(int codepoint) {
        return context.stbtt_GetCodepointShape(info, codepoint);
    }

    public int getGlyphShape(int glyphIndex, GlyphVertex[] outVertices) {
        return context.stbtt_GetGlyphShape(info, glyphIndex, outVertices);
    }

    public int getGlyphShapeCount(int glyphIndex) {
        return context.stbtt_GetGlyphShapeCount(info, glyphIndex);
    }

    public GlyphVertex[] getGlyphShape(int glyphIndex) {
        return context.stbtt_GetGlyphShape(info, glyphIndex);
    }

    public void freeShape(GlyphVertex[] vertices) {
        TrueTypeEngine.stbtt_FreeShape(info, vertices);
    }

    public int resetShape(GlyphVertex[] vertices, int numVertices) {
        return context.stbtt_ResetShape(vertices, numVertices);
    }

    public int resetVertex(GlyphVertex vertex) {
        return context.stbtt_ResetVertex(vertex);
    }

    public int resetAlignedQuad(StbttAlignedQuad quad) {
        return context.stbtt_ResetAlignedQuad(quad);
    }

    public int resetAtomicInteger(AtomicInteger ref) {
        return context.stbtt_ResetAtomicInteger(ref);
    }

    public int resetAtomicFloatReference(AtomicReference<Float> ref) {
        return context.stbtt_ResetAtomicFloatReference(ref);
    }

    public int resetAtomicIntegers(AtomicInteger[] refs, int numRefs) {
        return context.stbtt_ResetAtomicIntegers(refs, numRefs);
    }

    public int resetAtomicFloatReferences(AtomicReference<Float>[] refs, int numRefs) {
        return context.stbtt_ResetAtomicFloatReferences(refs, numRefs);
    }

    public int clearPixels(ByteBuffer pixels, int width, int height, int strideInBytes) {
        return context.stbtt_ClearPixels(pixels, width, height, strideInBytes);
    }

    public int pixelsFit(ByteBuffer pixels, int width, int height, int strideInBytes) {
        return context.stbtt_PixelsFit(pixels, width, height, strideInBytes);
    }

    public int pixelsRectFit(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                             int x, int y, int width, int height) {
        return context.stbtt_PixelsRectFit(pixels, bufferWidth, bufferHeight, strideInBytes, x, y, width, height);
    }

    public int clearPixelsRect(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                               int x, int y, int width, int height) {
        return context.stbtt_ClearPixelsRect(pixels, bufferWidth, bufferHeight, strideInBytes, x, y, width, height);
    }

    public int clearBitmap(GlyphBitmap bitmap) {
        return context.stbtt_ClearBitmap(bitmap);
    }

    public int bitmapFits(GlyphBitmap bitmap) {
        return context.stbtt_BitmapFits(bitmap);
    }

    public int bitmapRectFits(GlyphBitmap bitmap, int x, int y, int width, int height) {
        return context.stbtt_BitmapRectFits(bitmap, x, y, width, height);
    }

    public int clearBitmapRect(GlyphBitmap bitmap, int x, int y, int width, int height) {
        return context.stbtt_ClearBitmapRect(bitmap, x, y, width, height);
    }

    public int isGlyphEmpty(int glyphIndex) {
        return TrueTypeEngine.stbtt_IsGlyphEmpty(info, glyphIndex);
    }

    /**
     * @deprecated Prefer {@link #getFontNameStringBuffer(AtomicInteger, int, int, int, int)}
     * for raw STB-like pointer/length semantics without decoding or copying.
     */
    @Deprecated
    public String getFontNameString(AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        return context.stbtt_GetFontNameString(info, length, platformID, encodingID, languageID, nameID);
    }

    public ByteBuffer getFontNameStringBuffer(AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        return context.stbtt_GetFontNameStringBuffer(info, length, platformID, encodingID, languageID, nameID);
    }

    /**
     * @deprecated Prefer {@link #getFontNameStringBuffer(AtomicInteger, int, int, int, int)}
     * for raw STB-like pointer/length semantics without decoding or copying.
     */
    @Deprecated
    public String getFontNameString(int platformID, int encodingID, int languageID, int nameID) {
        return context.stbtt_GetFontNameString(info, null, platformID, encodingID, languageID, nameID);
    }

    public int compareUTF8toUTF16BigEndian(ByteBuffer s1, int len1, ByteBuffer s2, int len2) {
        return TrueTypeEngine.stbtt_CompareUTF8toUTF16_bigendian(s1, len1, s2, len2);
    }

    public void initFontVerticalOrigin() {
        TrueTypeEngine.stbtt_InitFontVerticalOrigin(info);
    }

    public int getCodepointBitmapBox(int codepoint, float scaleX, float scaleY, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapBox(info, codepoint, scaleX, scaleY, x0, y0, x1, y1);
    }

    public int getGlyphBitmapBox(int glyph, float scaleX, float scaleY, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapBox(info, glyph, scaleX, scaleY, x0, y0, x1, y1);
    }

    public GlyphBitmap getCodepointBitmap(int codepoint, float scaleX, float scaleY) {
        return getCodepointBitmap(scaleX, scaleY, codepoint,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public GlyphBitmap getCodepointBitmap(float scaleX, float scaleY, int codepoint, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmap(info, scaleX, scaleY, codepoint, width, height, xoff, yoff);
    }

    public GlyphBitmap getCodepointBitmapSubpixel(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY) {
        return getCodepointBitmap(codepoint, scaleX, scaleY, shiftX, shiftY,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public GlyphBitmap getCodepointBitmap(int codepoint, float scaleX, float scaleY, float shiftX, float shiftY,
                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, codepoint,
                width, height, xoff, yoff);
    }

    public GlyphBitmap getGlyphBitmap(int glyph, float scaleX, float scaleY) {
        return getGlyphBitmap(scaleX, scaleY, glyph,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public GlyphBitmap getGlyphBitmap(float scaleX, float scaleY, int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmap(info, scaleX, scaleY, glyph, width, height, xoff, yoff);
    }

    public GlyphBitmap getGlyphBitmapSubpixel(int glyph, float scaleX, float scaleY, float shiftX, float shiftY) {
        return getGlyphBitmap(scaleX, scaleY, glyph, shiftX, shiftY,
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
    }

    public GlyphBitmap getGlyphBitmap(float scaleX, float scaleY, int glyph, float shiftX, float shiftY,
                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, glyph,
                width, height, xoff, yoff);
    }

    public ByteBuffer getCodepointSDF(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointSDF(info, scale, codepoint, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
    }

    public ByteBuffer getCodepointSDF(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                      GlyphVertex[] vertices,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                      float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_GetCodepointSDF(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int getCodepointSDFPrecomputeSize(int codepoint) {
        return context.stbtt_GetCodepointSDFPrecomputeSize(info, codepoint);
    }

    public int getCodepointSDFByteSize(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale) {
        return context.stbtt_GetCodepointSDFByteSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale);
    }

    public int getCodepointSDFByteSizeWithStride(int codepoint, float scale, int padding, int onedgeValue,
                                                 float pixelDistScale, int strideInBytes) {
        return context.stbtt_GetCodepointSDFByteSizeWithStride(info, scale, codepoint, padding, onedgeValue,
                pixelDistScale, strideInBytes);
    }

    public int getCodepointSDFByteSize(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointSDFByteSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointSDFByteSizeWithStride(int codepoint, float scale, int padding, int onedgeValue,
                                                 float pixelDistScale, int strideInBytes,
                                                 AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointSDFByteSizeWithStride(info, scale, codepoint, padding, onedgeValue,
                pixelDistScale, strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int makeCodepointSDF(ByteBuffer output, int outW, int outH, int outStride,
                                float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff);
    }

    public int makeCodepointSDF(ByteBuffer output, int outW, int outH, int outStride,
                                float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                float[] sdfRoots) {
        return context.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots);
    }

    public int makeCodepointSDF(ByteBuffer output, int outW, int outH, int outStride,
                                float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int getCodepointSDFSize(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                   AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointSDFSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getCodepointSDFInfo(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getCodepointSDFSize(codepoint, scale, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getCodepointSDFSizeWithStride(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                             int strideInBytes, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetCodepointSDFSizeWithStride(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff);
    }

    public int getCodepointSDFSize(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                   AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointSDFSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getCodepointSDFSizeWithStride(int codepoint, float scale, int padding, int onedgeValue, float pixelDistScale,
                                             int strideInBytes, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetCodepointSDFSizeWithStride(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphSDFSize(int glyph, float scale, int padding, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return getGlyphSDFSize(glyph, scale, padding, 0, 1f, width, height, xoff, yoff);
    }

    public int getGlyphSDFSize(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale,
                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff);
    }

    public GlyphBitmapMetrics getGlyphSDFInfo(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale) {
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xoff = new AtomicInteger();
        AtomicInteger yoff = new AtomicInteger();
        getGlyphSDFSize(glyph, scale, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
        return new GlyphBitmapMetrics(width.get(), height.get(), xoff.get(), yoff.get());
    }

    public int getGlyphSDFSizeWithStride(int glyph, float scale, int padding, int strideInBytes,
                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return getGlyphSDFSizeWithStride(glyph, scale, padding, 0, 1f, strideInBytes, width, height, xoff, yoff);
    }

    public int getGlyphSDFSizeWithStride(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale,
                                         int strideInBytes, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff);
    }

    public int getGlyphSDFSize(int glyph, float scale, int padding, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return getGlyphSDFSize(glyph, scale, padding, 0, 1f, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphSDFSize(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale,
                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphSDFSizeWithStride(int glyph, float scale, int padding, int strideInBytes,
                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return getGlyphSDFSizeWithStride(glyph, scale, padding, 0, 1f, strideInBytes, width, height, xoff, yoff,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphSDFSizeWithStride(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale,
                                         int strideInBytes, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public ByteBuffer getGlyphSDF(float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphSDF(info, scale, glyph, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
    }

    public ByteBuffer getGlyphSDF(float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                 GlyphVertex[] vertices,
                                 AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                 float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_GetGlyphSDF(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int getGlyphSDFPrecomputeSize(int glyph) {
        return context.stbtt_GetGlyphSDFPrecomputeSize(info, glyph);
    }

    public int getBitmapByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1) {
        return context.stbtt_GetBitmapByteSizeFromBox(boxX0, boxY0, boxX1, boxY1);
    }

    public int getBitmapByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes) {
        return context.stbtt_GetBitmapByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes);
    }

    public int getBitmapSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1,
                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetBitmapSizeFromBox(boxX0, boxY0, boxX1, boxY1,
                width, height, xoff, yoff);
    }

    public int getBitmapSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes,
                                              AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetBitmapSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes,
                width, height, xoff, yoff);
    }

    public int getGlyphSDFByteSize(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale) {
        return context.stbtt_GetGlyphSDFByteSize(info, scale, glyph, padding, onedgeValue, pixelDistScale);
    }

    public int getGlyphSDFByteSizeWithStride(int glyph, float scale, int padding, int onedgeValue,
                                             float pixelDistScale, int strideInBytes) {
        return context.stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue,
                pixelDistScale, strideInBytes);
    }

    public int getGlyphSDFByteSize(int glyph, float scale, int padding, int onedgeValue, float pixelDistScale,
                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphSDFByteSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int getGlyphSDFByteSizeWithStride(int glyph, float scale, int padding, int onedgeValue,
                                             float pixelDistScale, int strideInBytes,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return context.stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue,
                pixelDistScale, strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int precomputeGlyphSDFEdges(GlyphVertex[] vertices, int numVertices, float scale, float[] sdfPrecompute) {
        return context.stbtt_PrecomputeGlyphSDFEdges(vertices, numVertices, scale, sdfPrecompute);
    }

    public int getSDFByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding) {
        return context.stbtt_GetSDFByteSizeFromBox(boxX0, boxY0, boxX1, boxY1, padding);
    }

    public int getSDFByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                               int strideInBytes) {
        return context.stbtt_GetSDFByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, strideInBytes);
    }

    public int getSDFSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetSDFSizeFromBox(boxX0, boxY0, boxX1, boxY1, padding,
                width, height, xoff, yoff);
    }

    public int getSDFSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                           int strideInBytes,
                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetSDFSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, strideInBytes,
                width, height, xoff, yoff);
    }

    public int makeGlyphSDF(ByteBuffer output, int outW, int outH, int outStride,
                            float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                            AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff);
    }

    public int makeGlyphSDF(ByteBuffer output, int outW, int outH, int outStride,
                            float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                            AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                            float[] sdfRoots) {
        return context.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots);
    }

    public int makeGlyphSDF(ByteBuffer output, int outW, int outH, int outStride,
                            float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                            AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                            float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                     float[] sdfRoots) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     int boxX0, int boxY0, int boxX1, int boxY1,
                                     float[] sdfRoots) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                     float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     int boxX0, int boxY0, int boxX1, int boxY1,
                                     float[] sdfRoots, float[] sdfPrecompute) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                     float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots,
                sdfPrecompute, sdfPrecomputeReady);
    }

    public int makeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                     float scale, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                     int boxX0, int boxY0, int boxX1, int boxY1,
                                     float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        return context.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots,
                sdfPrecompute, sdfPrecomputeReady);
    }

    public ByteBuffer getGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                 GlyphVertex[] vertices, int numVertices,
                                                 int boxX0, int boxY0, int boxX1, int boxY1,
                                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, width, height, xoff, yoff);
    }

    public ByteBuffer getGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                 GlyphVertex[] vertices, int numVertices,
                                                 int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes,
                                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return context.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, strideInBytes, width, height, xoff, yoff);
    }

    public ByteBuffer getGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                 GlyphVertex[] vertices, int numVertices,
                                                 int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes,
                                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                 float[] sdfRoots, float[] sdfPrecompute,
                                                 boolean sdfPrecomputeReady) {
        return context.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, strideInBytes, width, height, xoff, yoff,
                sdfRoots, sdfPrecompute, sdfPrecomputeReady);
    }

    /**
     * @deprecated Prefer {@link #getGlyphSVGBuffer(int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public int getGlyphSVG(int glyph, String[] svg) {
        return context.stbtt_GetGlyphSVG(info, glyph, svg);
    }

    public ByteBuffer getGlyphSVGBuffer(int glyph) {
        return context.stbtt_GetGlyphSVGBuffer(info, glyph);
    }

    /**
     * @deprecated Prefer {@link #getCodepointSVGBuffer(int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public int getCodepointSVG(int codepoint, String[] svg) {
        return context.stbtt_GetCodepointSVG(info, codepoint, svg);
    }

    public ByteBuffer getCodepointSVGBuffer(int codepoint) {
        return context.stbtt_GetCodepointSVGBuffer(info, codepoint);
    }

    /**
     * @deprecated Prefer {@link #findSVGDocBuffer(int)} to avoid copying SVG bytes.
     */
    @Deprecated
    public byte[] findSVGDoc(int glyph) {
        return context.stbtt_FindSVGDoc(info, glyph);
    }

    public ByteBuffer findSVGDocBuffer(int glyph) {
        return context.stbtt_FindSVGDocBuffer(info, glyph);
    }

    public void makeCodepointBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                   float scaleX, float scaleY, int codepoint) {
        context.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, codepoint);
    }

    public void makeCodepointBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                   float scaleX, float scaleY, int codepoint, StbttRasterWorkspace workspace) {
        context.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, codepoint,
                workspace);
    }

    public void makeCodepointBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                   float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        context.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, codepoint);
    }

    public void makeCodepointBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                   float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                   StbttRasterWorkspace workspace) {
        context.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, codepoint, workspace);
    }

    public void makeCodepointBitmapSubpixel(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                            float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        context.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, codepoint);
    }

    public void makeCodepointBitmapSubpixel(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                            float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                            StbttRasterWorkspace workspace) {
        context.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY,
                shiftX, shiftY, codepoint, workspace);
    }

    public void makeGlyphBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                float scaleX, float scaleY, int glyph) {
        context.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, glyph);
    }

    public void makeGlyphBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                float scaleX, float scaleY, int glyph, StbttRasterWorkspace workspace) {
        context.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, glyph, workspace);
    }

    public void makeGlyphBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                               float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        context.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, glyph);
    }

    public void makeGlyphBitmap(ByteBuffer output, int outWidth, int outHeight, int outStride,
                               float scaleX, float scaleY, float shiftX, float shiftY, int glyph,
                               StbttRasterWorkspace workspace) {
        context.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, glyph, workspace);
    }

    public void makeGlyphBitmapSubpixel(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                        float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        context.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, glyph);
    }

    public void makeGlyphBitmapSubpixel(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                        float scaleX, float scaleY, float shiftX, float shiftY, int glyph,
                                        StbttRasterWorkspace workspace) {
        context.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX,
                shiftY, glyph, workspace);
    }

    public int makeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                        float scaleX, float scaleY, float shiftX, float shiftY,
                                        GlyphVertex[] vertices, int numVertices, int xoff, int yoff) {
        return context.stbtt_MakeGlyphBitmapWithShape(output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, xoff, yoff);
    }

    public int makeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                        float scaleX, float scaleY, float shiftX, float shiftY,
                                        GlyphVertex[] vertices, int numVertices, int xoff, int yoff,
                                        StbttRasterWorkspace workspace) {
        return context.stbtt_MakeGlyphBitmapWithShape(output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, xoff, yoff, workspace);
    }

    public int getRasterWorkspaceEdgeCapacity(GlyphVertex[] vertices, int numVertices,
                                              float scaleX, float scaleY, float flatnessInPixels) {
        return context.stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
    }

    public int getRasterWorkspaceScanCapacity(GlyphVertex[] vertices, int numVertices,
                                              float scaleX, float scaleY, float flatnessInPixels) {
        return context.stbtt_GetRasterWorkspaceScanCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
    }

    public int getRasterWorkspaceRowCoverageCapacity(int outWidth) {
        return context.stbtt_GetRasterWorkspaceRowCoverageCapacity(outWidth);
    }

    public int getRasterWorkspaceCapacities(GlyphVertex[] vertices, int numVertices,
                                            float scaleX, float scaleY, float flatnessInPixels, int outWidth,
                                            AtomicInteger edgeCapacity, AtomicInteger scanCapacity, AtomicInteger rowCoverageCapacity) {
        return context.stbtt_GetRasterWorkspaceCapacities(vertices, numVertices, scaleX, scaleY, flatnessInPixels,
                outWidth, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int getRasterWorkspaceCapacitiesForBox(GlyphVertex[] vertices, int numVertices,
                                                  float scaleX, float scaleY, float flatnessInPixels,
                                                  int boxX0, int boxX1,
                                                  AtomicInteger edgeCapacity, AtomicInteger scanCapacity,
                                                  AtomicInteger rowCoverageCapacity) {
        return context.stbtt_GetRasterWorkspaceCapacitiesForBox(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int rasterWorkspaceCapacitiesValid(GlyphVertex[] vertices, int numVertices,
                                              float scaleX, float scaleY, float flatnessInPixels,
                                              int outWidth) {
        return context.stbtt_RasterWorkspaceCapacitiesValid(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, outWidth);
    }

    public int rasterWorkspaceCapacitiesValidForBox(GlyphVertex[] vertices, int numVertices,
                                                    float scaleX, float scaleY, float flatnessInPixels,
                                                    int boxX0, int boxX1) {
        return context.stbtt_RasterWorkspaceCapacitiesValidForBox(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1);
    }

    public int rasterWorkspaceFits(StbttRasterWorkspace workspace, int edgeCapacity,
                                   int scanCapacity, int rowCoverageCapacity) {
        return context.stbtt_RasterWorkspaceFits(workspace, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int rasterWorkspaceFits(StbttRasterWorkspace workspace, GlyphVertex[] vertices, int numVertices,
                                   float scaleX, float scaleY, float flatnessInPixels, int outWidth) {
        return context.stbtt_RasterWorkspaceFits(workspace, vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, outWidth);
    }

    public int rasterWorkspaceFitsForBox(StbttRasterWorkspace workspace,
                                         GlyphVertex[] vertices, int numVertices,
                                         float scaleX, float scaleY, float flatnessInPixels,
                                         int boxX0, int boxX1) {
        return context.stbtt_RasterWorkspaceFitsForBox(workspace, vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1);
    }

    public int initRasterWorkspace(StbttRasterWorkspace workspace,
                                   float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1, int[] edgeDir,
                                   float[] scanX, int[] scanDir, float[] rowCoverage) {
        return context.stbtt_InitRasterWorkspace(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir,
                scanX, scanDir, rowCoverage);
    }

    public int initRasterWorkspaceChecked(StbttRasterWorkspace workspace,
                                          float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                          int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                          int edgeCapacity, int scanCapacity, int rowCoverageCapacity) {
        return context.stbtt_InitRasterWorkspaceChecked(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir,
                scanX, scanDir, rowCoverage, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int initRasterWorkspaceCheckedForBox(StbttRasterWorkspace workspace,
                                                float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                GlyphVertex[] vertices, int numVertices,
                                                float scaleX, float scaleY, float flatnessInPixels,
                                                int boxX0, int boxX1) {
        return context.stbtt_InitRasterWorkspaceCheckedForBox(workspace, edgeX0, edgeY0, edgeX1, edgeY1,
                edgeDir, scanX, scanDir, rowCoverage, vertices, numVertices, scaleX, scaleY, flatnessInPixels,
                boxX0, boxX1);
    }

    public void resetRasterWorkspace(StbttRasterWorkspace workspace) {
        context.stbtt_ResetRasterWorkspace(workspace);
    }

    public int getPrefilterWorkspaceSize() {
        return context.stbtt_GetPrefilterWorkspaceSize();
    }

    public int prefilterWorkspaceFits(int[] prefilterWorkspace) {
        return context.stbtt_PrefilterWorkspaceFits(prefilterWorkspace);
    }

    public int resetPrefilterWorkspace(int[] prefilterWorkspace) {
        return context.stbtt_ResetPrefilterWorkspace(prefilterWorkspace);
    }

    public int makeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY,
                                              GlyphVertex[] vertices, int numVertices,
                                              int boxX0, int boxY0, int boxX1, int boxY1) {
        return context.stbtt_MakeGlyphBitmapWithShapeAndBox(output, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, boxX0, boxY0, boxX1, boxY1);
    }

    public int makeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY,
                                              GlyphVertex[] vertices, int numVertices,
                                              int boxX0, int boxY0, int boxX1, int boxY1,
                                              StbttRasterWorkspace workspace) {
        return context.stbtt_MakeGlyphBitmapWithShapeAndBox(output, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, workspace);
    }

    public GlyphBitmap getGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                GlyphVertex[] vertices, int numVertices,
                                                int boxX0, int boxY0, int boxX1, int boxY1) {
        return context.stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1);
    }

    public GlyphBitmap getGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                GlyphVertex[] vertices, int numVertices,
                                                int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes) {
        return context.stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, strideInBytes);
    }

    public void makeCodepointBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY,
                                                    int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY, int codepoint) {
        context.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, codepoint);
    }

    public void makeCodepointBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY,
                                                    int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                    int codepoint, StbttRasterWorkspace workspace) {
        context.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, codepoint, workspace);
    }

    public void makeCodepointBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY,
                                                    int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                    int codepoint, StbttRasterWorkspace workspace,
                                                    int[] prefilterWorkspace) {
        context.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, codepoint, workspace, prefilterWorkspace);
    }

    public void makeGlyphBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                float scaleX, float scaleY, float shiftX, float shiftY,
                                                int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY, int glyph) {
        context.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, glyph);
    }

    public void makeGlyphBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                float scaleX, float scaleY, float shiftX, float shiftY,
                                                int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                int glyph, StbttRasterWorkspace workspace) {
        context.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, glyph, workspace);
    }

    public void makeGlyphBitmapSubpixelPrefilter(ByteBuffer output, int outW, int outH, int outStride,
                                                float scaleX, float scaleY, float shiftX, float shiftY,
                                                int oversampleX, int oversampleY, AtomicReference<Float> subX, AtomicReference<Float> subY,
                                                int glyph, StbttRasterWorkspace workspace,
                                                int[] prefilterWorkspace) {
        context.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY,
                shiftX, shiftY, oversampleX, oversampleY, subX, subY, glyph, workspace, prefilterWorkspace);
    }

    public int packBegin(StbttPackContext spc, ByteBuffer pixels, int width, int height, int strideInBytes, int padding) {
        return TrueTypeEngine.stbtt_PackBegin(spc, pixels, width, height, strideInBytes, padding, context);
    }

    public void packEnd(StbttPackContext spc) {
        TrueTypeEngine.stbtt_PackEnd(spc);
    }

    public int packFontRange(StbttPackContext spc, float fontSize, int firstUnicodeCodepointInRange, int numCharsInRange,
                             StbttPackedChar[] chardataForRange) {
        int fontIndex = getCurrentFontIndex();
        if (fontIndex < 0 || fontData == null || spc == null) {
            return 0;
        }
        return context.stbtt_PackFontRange(spc, fontData, fontIndex, fontSize, firstUnicodeCodepointInRange, numCharsInRange, chardataForRange);
    }

    public int packFontRanges(StbttPackContext spc, StbttPackRange[] ranges, int numRanges) {
        int fontIndex = getCurrentFontIndex();
        if (fontIndex < 0 || fontData == null || spc == null) {
            return 0;
        }
        return context.stbtt_PackFontRanges(spc, fontData, fontIndex, ranges, numRanges);
    }

    public int packFontRangesRequiredRects(StbttPackRange[] ranges, int numRanges) {
        return context.stbtt_PackFontRangesRequiredRects(ranges, numRanges);
    }

    public int resetPackRects(StbrpRect[] rects, int numRects) {
        return context.stbtt_ResetPackRects(rects, numRects);
    }

    public int resetPackRect(StbrpRect rect, int id) {
        return context.stbtt_ResetPackRect(rect, id);
    }

    public int resetPackedChars(StbttPackedChar[] chars, int numChars) {
        return context.stbtt_ResetPackedChars(chars, numChars);
    }

    public int resetPackedChar(StbttPackedChar ch) {
        return context.stbtt_ResetPackedChar(ch);
    }

    public int resetPackedCharRanges(StbttPackRange[] ranges, int numRanges) {
        return context.stbtt_ResetPackedCharRanges(ranges, numRanges);
    }

    public int resetBakedChars(StbttBakedChar[] chars, int numChars) {
        return context.stbtt_ResetBakedChars(chars, numChars);
    }

    public int resetBakedChar(StbttBakedChar ch) {
        return context.stbtt_ResetBakedChar(ch);
    }

    public int resetPackRange(StbttPackRange range) {
        return context.stbtt_ResetPackRange(range);
    }

    public int resetPackRanges(StbttPackRange[] ranges, int numRanges) {
        return context.stbtt_ResetPackRanges(ranges, numRanges);
    }

    public int initPackRange(StbttPackRange range, float fontSize, int firstUnicodeCodepointInRange,
                             int numCharsInRange, StbttPackedChar[] chardataForRange) {
        return context.stbtt_InitPackRange(range, fontSize, firstUnicodeCodepointInRange, numCharsInRange, chardataForRange);
    }

    public int initPackRange(StbttPackRange range, float fontSize, int[] arrayOfUnicodeCodepoints,
                             int numCharsInRange, StbttPackedChar[] chardataForRange) {
        return context.stbtt_InitPackRange(range, fontSize, arrayOfUnicodeCodepoints, numCharsInRange, chardataForRange);
    }

    public int packFontRangesWithRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        if (!info.isInitialized() || spc == null) {
            return 0;
        }
        return context.stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects);
    }

    public int packFontRangesWithRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                       AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                       AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        if (!info.isInitialized() || spc == null) {
            return 0;
        }
        return context.stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public int packFontRangesGatherRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return TrueTypeEngine.stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects);
    }

    public int packFontRangesGatherRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                         AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects, x0, y0, x1, y1);
    }

    public void packFontRangesPackRects(StbttPackContext spc, StbrpRect[] rects, int numRects) {
        TrueTypeEngine.stbtt_PackFontRangesPackRects(spc, rects, numRects);
    }

    public int packFontRangesRenderIntoRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return TrueTypeEngine.stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects);
    }

    public int packFontRangesRenderIntoRects(StbttPackContext spc, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                             AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                             AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public void packSetOversampling(StbttPackContext spc, int hOversample, int vOversample) {
        TrueTypeEngine.stbtt_PackSetOversampling(spc, hOversample, vOversample);
    }

    public void packSetSkipMissingCodepoints(StbttPackContext spc, int skipMissingCodepoints) {
        TrueTypeEngine.stbtt_PackSetSkipMissingCodepoints(spc, skipMissingCodepoints);
    }

    public void packSetRasterWorkspace(StbttPackContext spc, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_PackSetRasterWorkspace(spc, workspace);
    }

    public void packSetPrefilterWorkspace(StbttPackContext spc, int[] prefilterWorkspace) {
        TrueTypeEngine.stbtt_PackSetPrefilterWorkspace(spc, prefilterWorkspace);
    }

    public void getPackedQuad(StbttPackedChar[] chardata, int pw, int ph, int charIndex, AtomicReference<Float> xpos, AtomicReference<Float> ypos,
                             StbttAlignedQuad q, int alignToInteger) {
        TrueTypeEngine.stbtt_GetPackedQuad(chardata, pw, ph, charIndex, xpos, ypos, q, alignToInteger);
    }

    public void freeBitmap(ByteBuffer bitmap) {
        context.stbtt_FreeBitmap(bitmap, null);
    }

    public void freeSDF(ByteBuffer bitmap) {
        context.stbtt_FreeSDF(bitmap, null);
    }

    public void rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                          float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff, int invert) {
        context.stbtt_Rasterize(result, flatnessInPixels, vertices, numVerts, scaleX, scaleY, shiftX, shiftY, xOff, yOff, invert);
    }

    public void rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                          float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff, int invert,
                          StbttRasterWorkspace workspace) {
        context.stbtt_Rasterize(result, flatnessInPixels, vertices, numVerts, scaleX, scaleY, shiftX, shiftY,
                xOff, yOff, invert, workspace);
    }

    private int getCurrentFontIndex() {
        if (fontOffset < 0 || fontData == null) {
            return -1;
        }
        if (cachedFontIndex >= 0) {
            return cachedFontIndex;
        }

        int numFonts = TrueTypeEngine.stbtt_GetNumberOfFonts(fontData);
        if (numFonts <= 0) {
            cachedFontIndex = -1;
            return -1;
        }

        for (int i = 0; i < numFonts; i++) {
            if (TrueTypeEngine.stbtt_GetFontOffsetForIndex(fontData, i) == fontOffset) {
                cachedFontIndex = i;
                return i;
            }
        }

        cachedFontIndex = -1;
        return -1;
    }

    private static void clearRefs(AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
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
    }
}
