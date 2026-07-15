package org.ngengine.stbttf;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StbTrueTypeApiTest {

    @Test
    void loadsAndRendersThroughObjectApi() throws Exception {
        ByteBuffer data = ByteBuffer.wrap(Files.readAllBytes(Paths.get("src/test/resources/DejaVuSans.ttf")));
        StbTrueType loader = new StbTrueType(ByteBuffer::allocate);

        assertEquals(1, loader.getFontCount(data));

        StbFont font = loader.load(data);
        assertTrue(font.isInitialized());
        assertTrue(font.getData().isReadOnly());
        assertNotNull(font.getMetrics());
        assertNotNull(font.getBounds());

        StbGlyph glyph = font.glyph('A');
        assertEquals('A', glyph.getCodepoint());
        assertEquals(font.findGlyphIndex('A'), glyph.getIndex());
        assertFalse(glyph.isEmpty());
        assertNotNull(glyph.getMetrics());
        assertNotNull(glyph.getBounds());
        assertTrue(glyph.getShape().length > 0);

        GlyphBitmap bitmap = glyph.render(32.0f);
        assertFalse(bitmap.isEmpty());
        assertEquals(bitmap.getWidth(), bitmap.getStride());
        assertTrue(bitmap.getData().hasRemaining());
    }
}
