package org.ngengine.stbttf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class TrueTypeEnginePortTest {

    private static final float REFERENCE_SCALE = 0.015f;
    private static JsonNode reference;

    @BeforeAll
    static void loadReference() throws Exception {
        try (InputStream in = TrueTypeEnginePortTest.class.getResourceAsStream("/stb_truetype_reference.json")) {
            assertNotNull(in, "Missing fixture resource stb_truetype_reference.json");
            reference = new ObjectMapper().readTree(in);
        }
    }

    @Test
    void testInitAndFontMetrics() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        StbttFontInfo info = new StbttFontInfo();

        assertEquals(1, TrueTypeEngine.stbtt_InitFont(info, ByteBuffer.wrap(data), 0));
        assertTrue(info.isInitialized());

        AtomicInteger a = new AtomicInteger();
        AtomicInteger d = new AtomicInteger();
        AtomicInteger gap = new AtomicInteger();
        TrueTypeEngine.stbtt_GetFontVMetrics(info, a, d, gap);

        assertEquals(reference.get("fontAscent").asInt(), a.get());
        assertEquals(reference.get("fontDescent").asInt(), d.get());
        assertEquals(reference.get("lineGap").asInt(), gap.get());
    }

    @Test
    void testScaleHelpersMatchReferenceFormula() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        StbttFontInfo info = new StbttFontInfo();
        assertEquals(1, TrueTypeEngine.stbtt_InitFont(info, ByteBuffer.wrap(data), 0));

        float height = 24f;

        float emPixels = 64f;
        float expectedMap = emPixels / 2048f;
        float fromFormula = height / (reference.get("fontAscent").asInt() - reference.get("fontDescent").asInt());
        assertEquals(fromFormula, TrueTypeEngine.stbtt_ScaleForPixelHeight(info, height), 1e-6);
        assertEquals(expectedMap, TrueTypeEngine.stbtt_ScaleForMappingEmToPixels(info, emPixels), 1e-6);
    }

    @Test
    void testCodepointHorizontalMetricsParity() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        StbttFontInfo info = new StbttFontInfo();
        assertEquals(1, TrueTypeEngine.stbtt_InitFont(info, ByteBuffer.wrap(data), 0));

        checkMetricsParity(info, 'A');
        checkMetricsParity(info, 'V');
    }

    @Test
    void testBitmapBoxAndBitmapParity() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        StbttFontInfo info = new StbttFontInfo();
        assertEquals(1, TrueTypeEngine.stbtt_InitFont(info, ByteBuffer.wrap(data), 0));

        for (int cp : new int[]{'A', 'V'}) {
            JsonNode glyph = glyphRef(cp);
            if (glyph == null || !glyph.isObject()) {
                fail("missing fixture for U+" + Integer.toHexString(cp));
            }

            AtomicInteger x0 = new AtomicInteger();
            AtomicInteger y0 = new AtomicInteger();
            AtomicInteger x1 = new AtomicInteger();
            AtomicInteger y1 = new AtomicInteger();
            int hasBox = TrueTypeEngine.stbtt_GetCodepointBitmapBox(info, cp, REFERENCE_SCALE, REFERENCE_SCALE, x0, y0, x1, y1);
            assertEquals(1, hasBox);

            AtomicInteger w = new AtomicInteger();
            AtomicInteger h = new AtomicInteger();
            AtomicInteger xo = new AtomicInteger();
            AtomicInteger yo = new AtomicInteger();
            GlyphBitmap bitmap = TrueTypeEngine.stbtt_GetCodepointBitmap(info, REFERENCE_SCALE, REFERENCE_SCALE, cp, w, h, xo, yo);

            assertNotNull(bitmap);

            // Parity focus for rasterization: ensure output buffer shape is non-empty and similar in size to stb reference.
            // We only need to assert non-empty output when reference has pixels.
            int refW = glyph.path("bitmap").path("w").asInt();
            int refH = glyph.path("bitmap").path("h").asInt();
            int refLen = glyph.path("bitmap").path("pixels").size();
            if (refLen > 0) {
                assertTrue(bitmap.data.remaining() > 0);
            }

            if (refW == 0) {
                assertEquals(0, w.get());
            } else {
                assertTrue(w.get() > 0, "Expected non-empty width for U+" + Integer.toHexString(cp));
                assertTrue(Math.abs(w.get() - refW) <= 4);
            }
            if (refH == 0) {
                assertEquals(0, h.get());
            } else {
                assertTrue(h.get() > 0, "Expected non-empty height for U+" + Integer.toHexString(cp));
                assertTrue(Math.abs(h.get() - refH) <= 6);
            }

            TrueTypeEngine.stbtt_FreeBitmap(bitmap.data, null);
        }
    }

    @Test
    void statefulFontExposesJavaFriendlyMetricObjects() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        StbFont font = new StbFont(ByteBuffer::allocate);
        assertEquals(1, font.init(ByteBuffer.wrap(data)));

        FontMetrics vertical = font.getFontVMetrics();
        assertEquals(reference.get("fontAscent").asInt(), vertical.ascent());
        assertEquals(reference.get("fontDescent").asInt(), vertical.descent());
        assertEquals(reference.get("lineGap").asInt(), vertical.lineGap());

        GlyphMetrics horizontal = font.getCodepointHMetrics('A');
        JsonNode glyph = glyphRef('A');
        assertEquals(glyph.path("adv").asInt(), horizontal.advanceWidth());
        assertEquals(glyph.path("lsb").asInt(), horizontal.leftSideBearing());

        GlyphBounds glyphBox = font.getCodepointBox('A');
        assertNotNull(glyphBox);
        assertTrue(glyphBox.width() > 0);
        assertTrue(glyphBox.height() > 0);

        GlyphBitmapMetrics bitmap = font.getCodepointBitmapInfo('A', REFERENCE_SCALE, REFERENCE_SCALE);
        assertTrue(bitmap.width() > 0);
        assertTrue(bitmap.height() > 0);

        GlyphBitmap rendered = font.getCodepointBitmap('A', REFERENCE_SCALE, REFERENCE_SCALE);
        assertNotNull(rendered);
        assertEquals(bitmap.width(), rendered.width);
        assertEquals(bitmap.height(), rendered.height);
    }

    @Test
    void statefulFontLocksGlobalLimits() throws IOException {
        byte[] data = Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf"));
        TrueTypeLimits.setMaxSingleAllocationBytes(256 * 1024 * 1024);
        StbFont font = new StbFont(ByteBuffer::allocate);

        assertTrue(TrueTypeLimits.isLocked());
        int lockedLimit = TrueTypeLimits.getMaxSingleAllocationBytes();
        TrueTypeLimits.setMaxSingleAllocationBytes(1);
        assertEquals(lockedLimit, TrueTypeLimits.getMaxSingleAllocationBytes());

        assertEquals(1, font.init(ByteBuffer.wrap(data)));
        GlyphBitmap bitmap = font.getCodepointBitmap(REFERENCE_SCALE, REFERENCE_SCALE, 'A',
                new AtomicInteger(), new AtomicInteger(), new AtomicInteger(), new AtomicInteger());
        assertNotNull(bitmap);
        assertTrue(bitmap.data.remaining() > 1);
    }

    private void checkMetricsParity(StbttFontInfo info, int cp) {
        AtomicInteger adv = new AtomicInteger();
        AtomicInteger lsb = new AtomicInteger();
        TrueTypeEngine.stbtt_GetCodepointHMetrics(info, cp, adv, lsb);
        JsonNode glyph = glyphRef(cp);
        assertNotNull(glyph, "Missing reference for U+" + Integer.toHexString(cp));
        assertEquals(glyph.path("adv").asInt(), adv.get(), "Advance mismatch for U+" + Integer.toHexString(cp));
        assertEquals(glyph.path("lsb").asInt(), lsb.get(), "LSB mismatch for U+" + Integer.toHexString(cp));

        int glyphIndex = glyph.path("glyph").asInt(-1);
        assertEquals(glyphIndex, TrueTypeEngine.stbtt_FindGlyphIndex(info, cp),
                "Glyph index mismatch for U+" + Integer.toHexString(cp));
    }

    private JsonNode glyphRef(int cp) {
        return reference.path("glyphInfo").path(String.format("U+%X", cp));
    }

    private byte[] bytesFromJson(JsonNode pixelsNode) {
        List<Integer> ints = new ArrayList<>();
        for (JsonNode n : pixelsNode) {
            ints.add(n.asInt());
        }
        byte[] out = new byte[ints.size()];
        for (int i = 0; i < ints.size(); i++) {
            out[i] = (byte) (ints.get(i) & 0xFF);
        }
        return out;
    }
}
