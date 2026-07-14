package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

/** A glyph bound to the font face that owns it. */
public final class StbGlyph {
    private final StbFont font;
    private final int codepoint;
    private final int index;

    StbGlyph(StbFont font, int codepoint, int index) {
        this.font = font;
        this.codepoint = codepoint;
        this.index = index;
    }

    public StbFont getFont() {
        return font;
    }

    public int getIndex() {
        return index;
    }

    public boolean hasCodepoint() {
        return codepoint >= 0;
    }

    public int getCodepoint() {
        if (!hasCodepoint()) {
            throw new IllegalStateException("This glyph was loaded by index");
        }
        return codepoint;
    }

    public boolean isEmpty() {
        return font.isGlyphEmpty(index) != 0;
    }

    public GlyphMetrics getMetrics() {
        return font.getGlyphHMetrics(index);
    }

    public GlyphBounds getBounds() {
        return font.getGlyphBox(index);
    }

    public GlyphVertex[] getShape() {
        return font.getGlyphShape(index);
    }

    public GlyphBitmap render(float pixelHeight) {
        float scale = font.scaleForPixelHeight(pixelHeight);
        return render(scale, scale);
    }

    public GlyphBitmap render(float scaleX, float scaleY) {
        return font.getGlyphBitmap(index, scaleX, scaleY);
    }

    public GlyphBitmap renderSubpixel(float scaleX, float scaleY, float shiftX, float shiftY) {
        return font.getGlyphBitmapSubpixel(index, scaleX, scaleY, shiftX, shiftY);
    }

    public GlyphBounds getBitmapBounds(float pixelHeight) {
        float scale = font.scaleForPixelHeight(pixelHeight);
        return font.getGlyphBitmapBox(index, scale, scale);
    }

    public GlyphSdf renderSdf(float pixelHeight, int padding, int edgeValue, float pixelDistanceScale) {
        float scale = font.scaleForPixelHeight(pixelHeight);
        AtomicInteger width = new AtomicInteger();
        AtomicInteger height = new AtomicInteger();
        AtomicInteger xOffset = new AtomicInteger();
        AtomicInteger yOffset = new AtomicInteger();
        ByteBuffer data = font.getGlyphSDF(scale, index, padding, edgeValue, pixelDistanceScale,
                width, height, xOffset, yOffset);
        return new GlyphSdf(width.get(), height.get(), xOffset.get(), yOffset.get(), data);
    }

    /** Returns the raw SVG document embedded for this glyph, or {@code null}. */
    public ByteBuffer getSvg() {
        ByteBuffer svg = font.getGlyphSVGBuffer(index);
        return svg == null ? null : svg.asReadOnlyBuffer();
    }
}
