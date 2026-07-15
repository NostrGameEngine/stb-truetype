package org.ngengine.stbttf;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@Tag("parity")
public class TrueTypeEngineParityDatTest {

    private static final float SCALE = 0.015f;
    private static final float SHIFT_X = 0.35f;
    private static final float SHIFT_Y = 0.2f;
    private static final String[] FIXTURES = {
            "/stb_truetype_reference_dejavu-sans.dat",
            "/stb_truetype_reference_noto-sans.dat",
            "/stb_truetype_reference_source-sans-cff.dat",
            "/stb_truetype_reference_noto-sans-cjk-ttc.dat",
            "/stb_truetype_reference_twemoji-svg.dat"
    };

    @Test
    void generatedStbFixtureMatchesJavaOutputs() throws Exception {
        for (String resource : FIXTURES) {
            assertFixture(resource);
        }
    }

    private static void assertFixture(String resource) throws Exception {
        Fixture fixture = Fixture.load(resource);
        StbttFontInfo info = new StbttFontInfo();
        assertEquals(1, TrueTypeEngine.stbtt_InitFont(info, ByteBuffer.wrap(fixture.fontBytes), fixture.fontOffset), resource);

        assertEquals(fixture.numberOfFonts, TrueTypeEngine.stbtt_GetNumberOfFonts(ByteBuffer.wrap(fixture.fontBytes)), resource + " numberOfFonts");
        assertEquals(fixture.fontOffset, TrueTypeEngine.stbtt_GetFontOffsetForIndex(ByteBuffer.wrap(fixture.fontBytes), 0), resource + " fontOffset");

        AtomicInteger a = new AtomicInteger();
        AtomicInteger d = new AtomicInteger();
        AtomicInteger gap = new AtomicInteger();
        TrueTypeEngine.stbtt_GetFontVMetrics(info, a, d, gap);
        assertEquals(fixture.ascent, a.get());
        assertEquals(fixture.descent, d.get());
        assertEquals(fixture.lineGap, gap.get());

        AtomicInteger os2A = new AtomicInteger();
        AtomicInteger os2D = new AtomicInteger();
        AtomicInteger os2Gap = new AtomicInteger();
        assertEquals(fixture.os2Present, TrueTypeEngine.stbtt_GetFontVMetricsOS2(info, os2A, os2D, os2Gap));
        assertEquals(fixture.os2Ascent, os2A.get());
        assertEquals(fixture.os2Descent, os2D.get());
        assertEquals(fixture.os2LineGap, os2Gap.get());

        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        TrueTypeEngine.stbtt_GetFontBoundingBox(info, x0, y0, x1, y1);
        assertEquals(fixture.fontX0, x0.get());
        assertEquals(fixture.fontY0, y0.get());
        assertEquals(fixture.fontX1, x1.get());
        assertEquals(fixture.fontY1, y1.get());

        assertEquals(Float.floatToIntBits(fixture.scaleFor24px),
                Float.floatToIntBits(TrueTypeEngine.stbtt_ScaleForPixelHeight(info, 24.0f)));
        assertEquals(Float.floatToIntBits(fixture.scaleFor64em),
                Float.floatToIntBits(TrueTypeEngine.stbtt_ScaleForMappingEmToPixels(info, 64.0f)));
        assertEquals(fixture.kerningTableLength, TrueTypeEngine.stbtt_GetKerningTableLength(info));
        assertEquals(fixture.kernAV, TrueTypeEngine.stbtt_GetCodepointKernAdvance(info, 'A', 'V'));
        assertEquals(fixture.kernVA, TrueTypeEngine.stbtt_GetCodepointKernAdvance(info, 'V', 'A'));

        ByteBuffer name = TrueTypeEngine.stbtt_GetFontNameStringBuffer(info, new AtomicInteger(), 3, 1, 0x0409, 1);
        assertArrayEquals(fixture.familyName, bytes(name));

        assertFeatureMatrix(resource, info, fixture);

        for (GlyphCase glyphCase : fixture.cases) {
            assertGlyphCase(resource, info, glyphCase);
        }
    }

    private static void assertFeatureMatrix(String resource, StbttFontInfo info, Fixture fixture) {
        ByteBuffer fontBytes = ByteBuffer.wrap(fixture.fontBytes);
        assertEquals(fixture.matchDejaVuSans,
                TrueTypeEngine.stbtt_FindMatchingFont(fontBytes.duplicate(), "DejaVu Sans", TrueTypeEngine.STBTT_MACSTYLE_DONTCARE),
                "find matching font");
        assertEquals(fixture.matchMissing,
                TrueTypeEngine.stbtt_FindMatchingFont(fontBytes.duplicate(), "Definitely Missing Font", TrueTypeEngine.STBTT_MACSTYLE_DONTCARE),
                "find missing font");
        byte[] utf8Ok = "DejaVu Sans".getBytes();
        byte[] utf16Ok = new byte[]{0, 'D', 0, 'e', 0, 'j', 0, 'a', 0, 'V', 0, 'u', 0, ' ', 0, 'S', 0, 'a', 0, 'n', 0, 's'};
        byte[] utf8No = "DejaVu Serif".getBytes();
        assertEquals(fixture.compareUtfOk,
                TrueTypeEngine.stbtt_CompareUTF8toUTF16_bigendian(utf8Ok, utf8Ok.length, utf16Ok, utf16Ok.length),
                "utf compare match");
        assertEquals(fixture.compareUtfNo,
                TrueTypeEngine.stbtt_CompareUTF8toUTF16_bigendian(utf8No, utf8No.length, utf16Ok, utf16Ok.length),
                "utf compare mismatch");
        assertEquals(fixture.codepointSvgLength, bufferLength(TrueTypeEngine.stbtt_GetCodepointSVGBuffer(info, 'A')), resource + " codepoint SVG length");
        assertEquals(fixture.glyphSvgLength, bufferLength(TrueTypeEngine.stbtt_GetGlyphSVGBuffer(info, TrueTypeEngine.stbtt_FindGlyphIndex(info, 'A'))), resource + " glyph SVG length");

        assertEquals(fixture.kerningTableLength2, TrueTypeEngine.stbtt_GetKerningTableLength(info), "kerning table length full");
        StbttKerningEntry[] table = new StbttKerningEntry[fixture.kerningEntries.length];
        int got = TrueTypeEngine.stbtt_GetKerningTable(info, table, table.length);
        assertEquals(fixture.kerningEntries.length, got, "kerning entries count");
        for (int i = 0; i < fixture.kerningEntries.length; i++) {
            KerningEntry expected = fixture.kerningEntries[i];
            assertEquals(expected.glyph1, table[i].glyph1, "kerning glyph1 " + i);
            assertEquals(expected.glyph2, table[i].glyph2, "kerning glyph2 " + i);
            assertEquals(expected.advance, table[i].advance, "kerning advance " + i);
        }

        ByteBuffer bakePixels = ByteBuffer.allocate(fixture.bake.pixels.length);
        StbttBakedChar[] baked = new StbttBakedChar[fixture.bake.count];
        for (int i = 0; i < baked.length; i++) {
            baked[i] = new StbttBakedChar();
        }
        int bakeResult = TrueTypeEngine.stbtt_BakeFontBitmap(fontBytes.duplicate(), fixture.fontOffset, 24.0f,
                bakePixels, fixture.bake.width, fixture.bake.height, fixture.bake.firstChar, fixture.bake.count, baked);
        assertEquals(fixture.bake.result, bakeResult, "bake result");
        for (int i = 0; i < baked.length; i++) {
            BakedChar expected = fixture.bake.chars[i];
            assertEquals(expected.x0, baked[i].x0u(), "baked x0 " + i);
            assertEquals(expected.y0, baked[i].y0u(), "baked y0 " + i);
            assertEquals(expected.x1, baked[i].x1u(), "baked x1 " + i);
            assertEquals(expected.y1, baked[i].y1u(), "baked y1 " + i);
            assertFloatBits(expected.xoff, baked[i].xoff, "baked xoff " + i);
            assertFloatBits(expected.yoff, baked[i].yoff, "baked yoff " + i);
            assertFloatBits(expected.xadvance, baked[i].xadvance, "baked xadvance " + i);
        }
        assertPixels(fixture.bake.pixels, bytes(bakePixels, fixture.bake.pixels.length), fixture.bake.width, null, resource + " bake pixels");
        AtomicReference<Float> xpos = new AtomicReference<>(0f);
        AtomicReference<Float> ypos = new AtomicReference<>(0f);
        xpos.set(10.25f);
        ypos.set(20.75f);
        StbttAlignedQuad quad = new StbttAlignedQuad();
        TrueTypeEngine.stbtt_GetBakedQuad(baked, fixture.bake.width, fixture.bake.height,
                'A' - fixture.bake.firstChar, xpos, ypos, quad, 1);
        assertQuad(fixture.bake.quad, quad, "baked quad");
        assertFloatBits(fixture.bake.quadX, xpos.get(), "baked quad xpos");
        assertFloatBits(fixture.bake.quadY, ypos.get(), "baked quad ypos");

        ByteBuffer packPixels = ByteBuffer.allocate(fixture.pack.pixels.length);
        StbttPackedChar[] packed = new StbttPackedChar[fixture.pack.count];
        for (int i = 0; i < packed.length; i++) {
            packed[i] = new StbttPackedChar();
        }
        StbttPackContext packContext = new StbttPackContext();
        int packBegin = TrueTypeEngine.stbtt_PackBegin(packContext, packPixels, fixture.pack.width, fixture.pack.height,
                fixture.pack.width, 1, null);
        int packResult = 0;
        if (packBegin != 0) {
            packResult = TrueTypeEngine.stbtt_PackFontRange(packContext, fontBytes.duplicate(), 0, 24.0f,
                    fixture.pack.firstChar, fixture.pack.count, packed);
            TrueTypeEngine.stbtt_PackEnd(packContext);
        }
        assertEquals(fixture.pack.beginResult, packBegin, resource + " pack begin result");
        assertEquals(fixture.pack.packResult, packResult, resource + " pack range result");
        for (int i = 0; i < packed.length; i++) {
            PackedChar expected = fixture.pack.chars[i];
            assertEquals(expected.x0, packed[i].x0, "packed x0 " + i);
            assertEquals(expected.y0, packed[i].y0, "packed y0 " + i);
            assertEquals(expected.x1, packed[i].x1, "packed x1 " + i);
            assertEquals(expected.y1, packed[i].y1, "packed y1 " + i);
            assertFloatBits(expected.xoff, packed[i].xoff, "packed xoff " + i);
            assertFloatBits(expected.yoff, packed[i].yoff, "packed yoff " + i);
            assertFloatBits(expected.xoff2, packed[i].xoff2, "packed xoff2 " + i);
            assertFloatBits(expected.yoff2, packed[i].yoff2, "packed yoff2 " + i);
            assertFloatBits(expected.xadvance, packed[i].xadvance, "packed xadvance " + i);
        }
        assertPixels(fixture.pack.pixels, bytes(packPixels, fixture.pack.pixels.length), fixture.pack.width, null, resource + " pack pixels");
        xpos = new AtomicReference<>(0f);
        ypos = new AtomicReference<>(0f);
        xpos.set(3.5f);
        ypos.set(7.25f);
        quad = new StbttAlignedQuad();
        TrueTypeEngine.stbtt_GetPackedQuad(packed, fixture.pack.width, fixture.pack.height, 0, xpos, ypos, quad, 1);
        assertQuad(fixture.pack.quad, quad, "packed quad");
        assertFloatBits(fixture.pack.quadX, xpos.get(), "packed quad xpos");
        assertFloatBits(fixture.pack.quadY, ypos.get(), "packed quad ypos");

        AtomicInteger w = new AtomicInteger();
        AtomicInteger h = new AtomicInteger();
        AtomicInteger xo = new AtomicInteger();
        AtomicInteger yo = new AtomicInteger();
        ByteBuffer sdf = TrueTypeEngine.stbtt_GetCodepointSDF(info, 0.05f, 'A', 3, 180, 36.0f, w, h, xo, yo, ByteBuffer::allocate);
        assertBitmap(fixture.codepointSdf, new GlyphBitmap(w.get(), h.get(), xo.get(), yo.get(), sdf), w.get(), h.get(), xo.get(), yo.get(), null, resource + " codepoint SDF");
        sdf = TrueTypeEngine.stbtt_GetGlyphSDF(info, 0.05f, TrueTypeEngine.stbtt_FindGlyphIndex(info, 'A'), 3, 180, 36.0f, w, h, xo, yo, ByteBuffer::allocate);
        assertBitmap(fixture.glyphSdf, new GlyphBitmap(w.get(), h.get(), xo.get(), yo.get(), sdf), w.get(), h.get(), xo.get(), yo.get(), null, resource + " glyph SDF");

        ByteBuffer prefilter = ByteBuffer.allocate(fixture.prefilterBitmap.pixels.length);
        AtomicReference<Float> subX = new AtomicReference<>(0f);
        AtomicReference<Float> subY = new AtomicReference<>(0f);
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, prefilter,
                fixture.prefilterBitmap.width, fixture.prefilterBitmap.height, fixture.prefilterBitmap.width,
                SCALE, SCALE, SHIFT_X, SHIFT_Y, 3, 2, subX, subY, 'A');
        assertFloatBits(fixture.prefilterSubX, subX.get(), "prefilter subX");
        assertFloatBits(fixture.prefilterSubY, subY.get(), "prefilter subY");
        assertPixels(fixture.prefilterBitmap.pixels, bytes(prefilter, fixture.prefilterBitmap.pixels.length),
                fixture.prefilterBitmap.width, null, resource + " prefilter pixels");
    }

    private static void assertGlyphCase(String resource, StbttFontInfo info, GlyphCase c) {
        assertEquals(c.glyph, TrueTypeEngine.stbtt_FindGlyphIndex(info, c.codepoint), label(c, "glyph"));
        assertEquals(c.isEmpty, TrueTypeEngine.stbtt_IsGlyphEmpty(info, c.glyph), label(c, "empty"));

        AtomicInteger adv = new AtomicInteger();
        AtomicInteger lsb = new AtomicInteger();
        TrueTypeEngine.stbtt_GetCodepointHMetrics(info, c.codepoint, adv, lsb);
        assertEquals(c.advance, adv.get(), label(c, "advance"));
        assertEquals(c.leftSideBearing, lsb.get(), label(c, "lsb"));

        AtomicInteger x0 = new AtomicInteger();
        AtomicInteger y0 = new AtomicInteger();
        AtomicInteger x1 = new AtomicInteger();
        AtomicInteger y1 = new AtomicInteger();
        assertEquals(c.hasCodepointBox, TrueTypeEngine.stbtt_GetCodepointBox(info, c.codepoint, x0, y0, x1, y1),
                resource + " " + label(c, "codepoint box present"));
        assertBox(c.codepointBox, x0.get(), y0.get(), x1.get(), y1.get(), c, "codepoint box");

        TrueTypeEngine.stbtt_GetCodepointBitmapBox(info, c.codepoint, SCALE, SCALE, x0, y0, x1, y1);
        assertBox(c.bitmapBox, x0.get(), y0.get(), x1.get(), y1.get(), c, "bitmap box");

        TrueTypeEngine.stbtt_GetCodepointBitmapBoxSubpixel(info, SCALE, SCALE, SHIFT_X, SHIFT_Y,
                c.codepoint, x0, y0, x1, y1);
        assertBox(c.subpixelBitmapBox, x0.get(), y0.get(), x1.get(), y1.get(), c, "subpixel bitmap box");

        GlyphVertex[] vertices = TrueTypeEngine.stbtt_GetCodepointShape(info, c.codepoint);
        int actualCount = vertices == null ? 0 : vertices.length;
        assertEquals(c.vertices.length, actualCount, label(c, "shape count"));
        for (int i = 0; i < c.vertices.length; i++) {
            Vertex expected = c.vertices[i];
            GlyphVertex actual = vertices[i];
            assertEquals(expected.type, actual.type, label(c, "vertex type " + i));
            assertEquals(expected.x, actual.x, label(c, "vertex x " + i));
            assertEquals(expected.y, actual.y, label(c, "vertex y " + i));
            if (expected.type == GlyphVertex.STBTT_vcurve || expected.type == GlyphVertex.STBTT_vcubic) {
                assertEquals(expected.cx, actual.cx, label(c, "vertex cx " + i));
                assertEquals(expected.cy, actual.cy, label(c, "vertex cy " + i));
            }
            if (expected.type == GlyphVertex.STBTT_vcubic) {
                assertEquals(expected.cx1, actual.cx1, label(c, "vertex cx1 " + i));
                assertEquals(expected.cy1, actual.cy1, label(c, "vertex cy1 " + i));
            }
        }

        AtomicInteger w = new AtomicInteger();
        AtomicInteger h = new AtomicInteger();
        AtomicInteger xo = new AtomicInteger();
        AtomicInteger yo = new AtomicInteger();
        GlyphBitmap bitmap = TrueTypeEngine.stbtt_GetCodepointBitmap(info, SCALE, SCALE, c.codepoint, w, h, xo, yo);
        assertBitmap(c.bitmap, bitmap, w.get(), h.get(), xo.get(), yo.get(), c, "get bitmap");

        ByteBuffer make = ByteBuffer.allocate(c.makeBitmap.width * c.makeBitmap.height);
        if (c.makeBitmap.width > 0 && c.makeBitmap.height > 0) {
            TrueTypeEngine.stbtt_MakeCodepointBitmap(info, make, c.makeBitmap.width, c.makeBitmap.height,
                    c.makeBitmap.width, SCALE, SCALE, c.codepoint);
        }
        assertArrayEquals(c.makeBitmap.pixels, bytes(make, c.makeBitmap.pixels.length), label(c, "make bitmap pixels"));

        bitmap = TrueTypeEngine.stbtt_GetCodepointBitmapSubpixel(info, SCALE, SCALE, SHIFT_X, SHIFT_Y,
                c.codepoint, w, h, xo, yo);
        assertBitmap(c.subpixelBitmap, bitmap, w.get(), h.get(), xo.get(), yo.get(), c, "subpixel bitmap");
    }

    private static void assertBitmap(BitmapCase expected, GlyphBitmap actual, int w, int h, int xoff, int yoff,
                                     GlyphCase c, String label) {
        assertEquals(expected.width, w, label(c, label + " width ref"));
        assertEquals(expected.height, h, label(c, label + " height ref"));
        assertEquals(expected.xoff, xoff, label(c, label + " xoff ref"));
        assertEquals(expected.yoff, yoff, label(c, label + " yoff ref"));
        assertEquals(expected.width, actual.width, label(c, label + " width"));
        assertEquals(expected.height, actual.height, label(c, label + " height"));
        assertEquals(expected.xoff, actual.xoff, label(c, label + " xoff"));
        assertEquals(expected.yoff, actual.yoff, label(c, label + " yoff"));
        assertPixels(expected.pixels, bytes(actual.data, expected.pixels.length), expected.width, c, label);
    }

    private static void assertPixels(byte[] expected, byte[] actual, int width, GlyphCase c, String label) {
        assertEquals(expected.length, actual.length, label(c, label + " pixel length"));
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] != actual[i]) {
                int row = width == 0 ? 0 : i / width;
                int col = width == 0 ? 0 : i % width;
                StringBuilder expectedRow = new StringBuilder();
                StringBuilder actualRow = new StringBuilder();
                if (width > 0) {
                    int rowStart = row * width;
                    int rowEnd = Math.min(expected.length, rowStart + width);
                    for (int p = rowStart; p < rowEnd; p++) {
                        if (p > rowStart) {
                            expectedRow.append(',');
                            actualRow.append(',');
                        }
                        expectedRow.append(expected[p] & 0xff);
                        actualRow.append(actual[p] & 0xff);
                    }
                }
                fail(label(c, label + " pixels index " + i + " row " + row + " col " + col
                        + " expected " + (expected[i] & 0xff) + " actual " + (actual[i] & 0xff)
                        + " expectedRow [" + expectedRow + "] actualRow [" + actualRow + "]"));
            }
        }
    }

    private static int bufferLength(ByteBuffer buffer) {
        return buffer == null ? 0 : buffer.remaining();
    }

    private static void assertFloatBits(float expected, float actual, String label) {
        assertEquals(Float.floatToIntBits(expected), Float.floatToIntBits(actual), label);
    }

    private static void assertQuad(Quad expected, StbttAlignedQuad actual, String label) {
        assertFloatBits(expected.x0, actual.x0, label + " x0");
        assertFloatBits(expected.y0, actual.y0, label + " y0");
        assertFloatBits(expected.x1, actual.x1, label + " x1");
        assertFloatBits(expected.y1, actual.y1, label + " y1");
        assertFloatBits(expected.s0, actual.s0, label + " s0");
        assertFloatBits(expected.t0, actual.t0, label + " t0");
        assertFloatBits(expected.s1, actual.s1, label + " s1");
        assertFloatBits(expected.t1, actual.t1, label + " t1");
    }

    private static void assertBox(Box expected, int x0, int y0, int x1, int y1, GlyphCase c, String label) {
        assertEquals(expected.x0, x0, label(c, label + " x0"));
        assertEquals(expected.y0, y0, label(c, label + " y0"));
        assertEquals(expected.x1, x1, label(c, label + " x1"));
        assertEquals(expected.y1, y1, label(c, label + " y1"));
    }

    private static String label(GlyphCase c, String what) {
        if (c == null) {
            return what;
        }
        return "U+" + Integer.toHexString(c.codepoint).toUpperCase() + " " + what;
    }

    private static byte[] bytes(ByteBuffer buffer) {
        return bytes(buffer, buffer == null ? 0 : buffer.remaining());
    }

    private static byte[] bytes(ByteBuffer buffer, int len) {
        byte[] out = new byte[len];
        if (buffer == null || len <= 0) {
            return out;
        }
        ByteBuffer dup = buffer.duplicate();
        for (int i = 0; i < len; i++) {
            out[i] = dup.get(i);
        }
        return out;
    }

    private static final class Box {
        private final int x0, y0, x1, y1;
        Box(int x0, int y0, int x1, int y1) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; }
        int x0() { return x0; } int y0() { return y0; } int x1() { return x1; } int y1() { return y1; }
    }

    private static final class BitmapCase {
        private final int width, height, xoff, yoff; private final byte[] pixels;
        BitmapCase(int width, int height, int xoff, int yoff, byte[] pixels) { this.width = width; this.height = height; this.xoff = xoff; this.yoff = yoff; this.pixels = pixels; }
        int width() { return width; } int height() { return height; } int xoff() { return xoff; } int yoff() { return yoff; } byte[] pixels() { return pixels; }
    }

    private static final class KerningEntry {
        private final int glyph1, glyph2, advance;
        KerningEntry(int glyph1, int glyph2, int advance) { this.glyph1 = glyph1; this.glyph2 = glyph2; this.advance = advance; }
        int glyph1() { return glyph1; } int glyph2() { return glyph2; } int advance() { return advance; }
    }

    private static final class BakedChar {
        private final int x0, y0, x1, y1; private final float xoff, yoff, xadvance;
        BakedChar(int x0, int y0, int x1, int y1, float xoff, float yoff, float xadvance) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.xoff = xoff; this.yoff = yoff; this.xadvance = xadvance; }
        int x0() { return x0; } int y0() { return y0; } int x1() { return x1; } int y1() { return y1; } float xoff() { return xoff; } float yoff() { return yoff; } float xadvance() { return xadvance; }
    }

    private static final class Quad {
        private final float x0, y0, x1, y1, s0, t0, s1, t1;
        Quad(float x0, float y0, float x1, float y1, float s0, float t0, float s1, float t1) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.s0 = s0; this.t0 = t0; this.s1 = s1; this.t1 = t1; }
        float x0() { return x0; } float y0() { return y0; } float x1() { return x1; } float y1() { return y1; } float s0() { return s0; } float t0() { return t0; } float s1() { return s1; } float t1() { return t1; }
    }

    private static final class BakeCase {
        private final int result, width, height, firstChar, count; private final byte[] pixels; private final BakedChar[] chars; private final Quad quad; private final float quadX, quadY;
        BakeCase(int result, int width, int height, int firstChar, int count, byte[] pixels, BakedChar[] chars, Quad quad, float quadX, float quadY) { this.result = result; this.width = width; this.height = height; this.firstChar = firstChar; this.count = count; this.pixels = pixels; this.chars = chars; this.quad = quad; this.quadX = quadX; this.quadY = quadY; }
        int result() { return result; } int width() { return width; } int height() { return height; } int firstChar() { return firstChar; } int count() { return count; } byte[] pixels() { return pixels; } BakedChar[] chars() { return chars; } Quad quad() { return quad; } float quadX() { return quadX; } float quadY() { return quadY; }
    }

    private static final class PackedChar {
        private final int x0, y0, x1, y1; private final float xoff, yoff, xoff2, yoff2, xadvance;
        PackedChar(int x0, int y0, int x1, int y1, float xoff, float yoff, float xoff2, float yoff2, float xadvance) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.xoff = xoff; this.yoff = yoff; this.xoff2 = xoff2; this.yoff2 = yoff2; this.xadvance = xadvance; }
        int x0() { return x0; } int y0() { return y0; } int x1() { return x1; } int y1() { return y1; } float xoff() { return xoff; } float yoff() { return yoff; } float xoff2() { return xoff2; } float yoff2() { return yoff2; } float xadvance() { return xadvance; }
    }

    private static final class PackCase {
        private final int beginResult, packResult, width, height, firstChar, count; private final byte[] pixels; private final PackedChar[] chars; private final Quad quad; private final float quadX, quadY;
        PackCase(int beginResult, int packResult, int width, int height, int firstChar, int count, byte[] pixels, PackedChar[] chars, Quad quad, float quadX, float quadY) { this.beginResult = beginResult; this.packResult = packResult; this.width = width; this.height = height; this.firstChar = firstChar; this.count = count; this.pixels = pixels; this.chars = chars; this.quad = quad; this.quadX = quadX; this.quadY = quadY; }
        int beginResult() { return beginResult; } int packResult() { return packResult; } int width() { return width; } int height() { return height; } int firstChar() { return firstChar; } int count() { return count; } byte[] pixels() { return pixels; } PackedChar[] chars() { return chars; } Quad quad() { return quad; } float quadX() { return quadX; } float quadY() { return quadY; }
    }

    private static final class Vertex {
        private final int type, x, y, cx, cy, cx1, cy1;
        Vertex(int type, int x, int y, int cx, int cy, int cx1, int cy1) { this.type = type; this.x = x; this.y = y; this.cx = cx; this.cy = cy; this.cx1 = cx1; this.cy1 = cy1; }
        int type() { return type; } int x() { return x; } int y() { return y; } int cx() { return cx; } int cy() { return cy; } int cx1() { return cx1; } int cy1() { return cy1; }
    }

    private static final class GlyphCase {
        private final int codepoint, glyph, isEmpty, advance, leftSideBearing, hasCodepointBox; private final Box codepointBox, bitmapBox, subpixelBitmapBox; private final BitmapCase bitmap, makeBitmap, subpixelBitmap; private final Vertex[] vertices;
        GlyphCase(int codepoint, int glyph, int isEmpty, int advance, int leftSideBearing, int hasCodepointBox, Box codepointBox, Box bitmapBox, Box subpixelBitmapBox, BitmapCase bitmap, BitmapCase makeBitmap, BitmapCase subpixelBitmap, Vertex[] vertices) { this.codepoint = codepoint; this.glyph = glyph; this.isEmpty = isEmpty; this.advance = advance; this.leftSideBearing = leftSideBearing; this.hasCodepointBox = hasCodepointBox; this.codepointBox = codepointBox; this.bitmapBox = bitmapBox; this.subpixelBitmapBox = subpixelBitmapBox; this.bitmap = bitmap; this.makeBitmap = makeBitmap; this.subpixelBitmap = subpixelBitmap; this.vertices = vertices; }
        int codepoint() { return codepoint; } int glyph() { return glyph; } int isEmpty() { return isEmpty; } int advance() { return advance; } int leftSideBearing() { return leftSideBearing; } int hasCodepointBox() { return hasCodepointBox; } Box codepointBox() { return codepointBox; } Box bitmapBox() { return bitmapBox; } Box subpixelBitmapBox() { return subpixelBitmapBox; } BitmapCase bitmap() { return bitmap; } BitmapCase makeBitmap() { return makeBitmap; } BitmapCase subpixelBitmap() { return subpixelBitmap; } Vertex[] vertices() { return vertices; }
    }

    private static final class Fixture {
        private final int version, numberOfFonts, fontOffset, ascent, descent, lineGap, os2Present, os2Ascent, os2Descent, os2LineGap, fontX0, fontY0, fontX1, fontY1, kerningTableLength, kernAV, kernVA, matchDejaVuSans, matchMissing, compareUtfOk, compareUtfNo, codepointSvgLength, glyphSvgLength, kerningTableLength2;
        private final byte[] fontBytes, familyName; private final float scaleFor24px, scaleFor64em, prefilterSubX, prefilterSubY; private final KerningEntry[] kerningEntries; private final BakeCase bake; private final PackCase pack; private final BitmapCase codepointSdf, glyphSdf, prefilterBitmap; private final GlyphCase[] cases;
        Fixture(int version, int numberOfFonts, int fontOffset, byte[] fontBytes, int ascent, int descent, int lineGap, int os2Present, int os2Ascent, int os2Descent, int os2LineGap, int fontX0, int fontY0, int fontX1, int fontY1, float scaleFor24px, float scaleFor64em, int kerningTableLength, int kernAV, int kernVA, byte[] familyName, int matchDejaVuSans, int matchMissing, int compareUtfOk, int compareUtfNo, int codepointSvgLength, int glyphSvgLength, int kerningTableLength2, KerningEntry[] kerningEntries, BakeCase bake, PackCase pack, BitmapCase codepointSdf, BitmapCase glyphSdf, float prefilterSubX, float prefilterSubY, BitmapCase prefilterBitmap, GlyphCase[] cases) {
            this.version = version; this.numberOfFonts = numberOfFonts; this.fontOffset = fontOffset; this.fontBytes = fontBytes; this.ascent = ascent; this.descent = descent; this.lineGap = lineGap; this.os2Present = os2Present; this.os2Ascent = os2Ascent; this.os2Descent = os2Descent; this.os2LineGap = os2LineGap; this.fontX0 = fontX0; this.fontY0 = fontY0; this.fontX1 = fontX1; this.fontY1 = fontY1; this.scaleFor24px = scaleFor24px; this.scaleFor64em = scaleFor64em; this.kerningTableLength = kerningTableLength; this.kernAV = kernAV; this.kernVA = kernVA; this.familyName = familyName; this.matchDejaVuSans = matchDejaVuSans; this.matchMissing = matchMissing; this.compareUtfOk = compareUtfOk; this.compareUtfNo = compareUtfNo; this.codepointSvgLength = codepointSvgLength; this.glyphSvgLength = glyphSvgLength; this.kerningTableLength2 = kerningTableLength2; this.kerningEntries = kerningEntries; this.bake = bake; this.pack = pack; this.codepointSdf = codepointSdf; this.glyphSdf = glyphSdf; this.prefilterSubX = prefilterSubX; this.prefilterSubY = prefilterSubY; this.prefilterBitmap = prefilterBitmap; this.cases = cases;
        }
        int version() { return version; } int numberOfFonts() { return numberOfFonts; } int fontOffset() { return fontOffset; } byte[] fontBytes() { return fontBytes; } int ascent() { return ascent; } int descent() { return descent; } int lineGap() { return lineGap; } int os2Present() { return os2Present; } int os2Ascent() { return os2Ascent; } int os2Descent() { return os2Descent; } int os2LineGap() { return os2LineGap; } int fontX0() { return fontX0; } int fontY0() { return fontY0; } int fontX1() { return fontX1; } int fontY1() { return fontY1; } float scaleFor24px() { return scaleFor24px; } float scaleFor64em() { return scaleFor64em; } int kerningTableLength() { return kerningTableLength; } int kernAV() { return kernAV; } int kernVA() { return kernVA; } byte[] familyName() { return familyName; } int matchDejaVuSans() { return matchDejaVuSans; } int matchMissing() { return matchMissing; } int compareUtfOk() { return compareUtfOk; } int compareUtfNo() { return compareUtfNo; } int codepointSvgLength() { return codepointSvgLength; } int glyphSvgLength() { return glyphSvgLength; } int kerningTableLength2() { return kerningTableLength2; } KerningEntry[] kerningEntries() { return kerningEntries; } BakeCase bake() { return bake; } PackCase pack() { return pack; } BitmapCase codepointSdf() { return codepointSdf; } BitmapCase glyphSdf() { return glyphSdf; } float prefilterSubX() { return prefilterSubX; } float prefilterSubY() { return prefilterSubY; } BitmapCase prefilterBitmap() { return prefilterBitmap; } GlyphCase[] cases() { return cases; }

        static Fixture load(String resource) throws IOException {
            try (InputStream raw = TrueTypeEngineParityDatTest.class.getResourceAsStream(resource)) {
                assertNotNull(raw, "Missing generated fixture " + resource);
                DataInputStream in = new DataInputStream(raw);
                byte[] magic = new byte[8];
                in.readFully(magic);
                assertArrayEquals("STBTPAR1".getBytes(), magic);
                int version = in.readInt();
                int numberOfFonts = in.readInt();
                int fontOffset = in.readInt();
                byte[] fontBytes = readBytes(in);
                int ascent = in.readInt();
                int descent = in.readInt();
                int lineGap = in.readInt();
                int os2Present = in.readInt();
                int os2Ascent = in.readInt();
                int os2Descent = in.readInt();
                int os2LineGap = in.readInt();
                int fontX0 = in.readInt();
                int fontY0 = in.readInt();
                int fontX1 = in.readInt();
                int fontY1 = in.readInt();
                float scaleFor24px = Float.intBitsToFloat(in.readInt());
                float scaleFor64em = Float.intBitsToFloat(in.readInt());
                int kerningTableLength = in.readInt();
                int kernAV = in.readInt();
                int kernVA = in.readInt();
                byte[] familyName = readBytes(in);
                int matchDejaVuSans = in.readInt();
                int matchMissing = in.readInt();
                int compareUtfOk = in.readInt();
                int compareUtfNo = in.readInt();
                int codepointSvgLength = in.readInt();
                int glyphSvgLength = in.readInt();
                int kerningTableLength2 = in.readInt();
                int kerningGot = in.readInt();
                KerningEntry[] kerningEntries = new KerningEntry[kerningGot];
                for (int i = 0; i < kerningEntries.length; i++) {
                    kerningEntries[i] = new KerningEntry(in.readInt(), in.readInt(), in.readInt());
                }
                BakeCase bake = readBakeCase(in);
                PackCase pack = readPackCase(in);
                BitmapCase codepointSdf = readBitmap(in);
                BitmapCase glyphSdf = readBitmap(in);
                float prefilterSubX = Float.intBitsToFloat(in.readInt());
                float prefilterSubY = Float.intBitsToFloat(in.readInt());
                BitmapCase prefilterBitmap = readBitmap(in);
                GlyphCase[] cases = new GlyphCase[in.readInt()];
                for (int i = 0; i < cases.length; i++) {
                    cases[i] = readGlyphCase(in);
                }
                return new Fixture(version, numberOfFonts, fontOffset, fontBytes, ascent, descent, lineGap,
                        os2Present, os2Ascent, os2Descent, os2LineGap, fontX0, fontY0, fontX1, fontY1,
                        scaleFor24px, scaleFor64em, kerningTableLength, kernAV, kernVA, familyName,
                        matchDejaVuSans, matchMissing, compareUtfOk, compareUtfNo, codepointSvgLength, glyphSvgLength,
                        kerningTableLength2, kerningEntries, bake, pack, codepointSdf, glyphSdf,
                        prefilterSubX, prefilterSubY, prefilterBitmap, cases);
            }
        }

        private static BakeCase readBakeCase(DataInputStream in) throws IOException {
            int result = in.readInt();
            int width = in.readInt();
            int height = in.readInt();
            int firstChar = in.readInt();
            int count = in.readInt();
            byte[] pixels = readBytes(in);
            BakedChar[] chars = new BakedChar[count];
            for (int i = 0; i < chars.length; i++) {
                chars[i] = new BakedChar(in.readInt(), in.readInt(), in.readInt(), in.readInt(),
                        Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                        Float.intBitsToFloat(in.readInt()));
            }
            Quad quad = new Quad(Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()));
            float quadX = Float.intBitsToFloat(in.readInt());
            float quadY = Float.intBitsToFloat(in.readInt());
            return new BakeCase(result, width, height, firstChar, count, pixels, chars, quad, quadX, quadY);
        }

        private static PackCase readPackCase(DataInputStream in) throws IOException {
            int beginResult = in.readInt();
            int packResult = in.readInt();
            int width = in.readInt();
            int height = in.readInt();
            int firstChar = in.readInt();
            int count = in.readInt();
            byte[] pixels = readBytes(in);
            PackedChar[] chars = new PackedChar[count];
            for (int i = 0; i < chars.length; i++) {
                chars[i] = new PackedChar(in.readInt(), in.readInt(), in.readInt(), in.readInt(),
                        Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                        Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                        Float.intBitsToFloat(in.readInt()));
            }
            Quad quad = new Quad(Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()),
                    Float.intBitsToFloat(in.readInt()), Float.intBitsToFloat(in.readInt()));
            float quadX = Float.intBitsToFloat(in.readInt());
            float quadY = Float.intBitsToFloat(in.readInt());
            return new PackCase(beginResult, packResult, width, height, firstChar, count, pixels, chars, quad, quadX, quadY);
        }

        private static GlyphCase readGlyphCase(DataInputStream in) throws IOException {
            int codepoint = in.readInt();
            int glyph = in.readInt();
            int isEmpty = in.readInt();
            int advance = in.readInt();
            int leftSideBearing = in.readInt();
            int hasCodepointBox = in.readInt();
            Box codepointBox = readBox(in);
            Box bitmapBox = readBox(in);
            Box subpixelBitmapBox = readBox(in);
            BitmapCase bitmap = readBitmap(in);
            BitmapCase makeBitmap = readBitmap(in);
            BitmapCase subpixelBitmap = readBitmap(in);
            Vertex[] vertices = new Vertex[in.readInt()];
            for (int i = 0; i < vertices.length; i++) {
                vertices[i] = new Vertex(in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(),
                        in.readInt(), in.readInt());
            }
            return new GlyphCase(codepoint, glyph, isEmpty, advance, leftSideBearing, hasCodepointBox,
                    codepointBox, bitmapBox, subpixelBitmapBox, bitmap, makeBitmap, subpixelBitmap, vertices);
        }

        private static Box readBox(DataInputStream in) throws IOException {
            return new Box(in.readInt(), in.readInt(), in.readInt(), in.readInt());
        }

        private static BitmapCase readBitmap(DataInputStream in) throws IOException {
            int width = in.readInt();
            int height = in.readInt();
            int xoff = in.readInt();
            int yoff = in.readInt();
            return new BitmapCase(width, height, xoff, yoff, readBytes(in));
        }

        private static byte[] readBytes(DataInputStream in) throws IOException {
            int len = in.readInt();
            assertTrue(len >= 0, "Negative byte-array length in fixture");
            byte[] out = new byte[len];
            in.readFully(out);
            return out;
        }
    }
}
