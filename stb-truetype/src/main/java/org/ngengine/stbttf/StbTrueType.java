package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Entry point for loading TrueType, OpenType and TrueType Collection data.
 *
 * <p>The loader mirrors the object workflow of {@code stb-image}: configure one
 * instance with an allocator, then obtain stateful objects for each input.</p>
 */
public final class StbTrueType {
    private final IntFunction<ByteBuffer> allocator;

    public StbTrueType() {
        this(ByteBuffer::allocate);
    }

    public StbTrueType(IntFunction<ByteBuffer> allocator) {
        this.allocator = allocator == null ? ByteBuffer::allocate : allocator;
    }

    public IntFunction<ByteBuffer> getAllocator() {
        return allocator;
    }

    public int getFontCount(ByteBuffer data) {
        Objects.requireNonNull(data, "data");
        return TrueTypeEngine.stbtt_GetNumberOfFonts(data.asReadOnlyBuffer());
    }

    public StbFont load(ByteBuffer data) {
        return load(data, 0);
    }

    public StbFont load(ByteBuffer data, int fontIndex) {
        Objects.requireNonNull(data, "data");
        if (fontIndex < 0) {
            throw new IllegalArgumentException("Font index must be non-negative");
        }

        ByteBuffer input = data.asReadOnlyBuffer();
        int offset = TrueTypeEngine.stbtt_GetFontOffsetForIndex(input, fontIndex);
        if (offset < 0) {
            throw new StbTrueTypeException("No font at index " + fontIndex);
        }

        StbFont font = new StbFont(allocator);
        if (font.init(input, offset) == 0) {
            throw new StbTrueTypeException("Invalid or unsupported font at index " + fontIndex);
        }
        return font;
    }

    public List<StbFont> loadCollection(ByteBuffer data) {
        Objects.requireNonNull(data, "data");
        int count = getFontCount(data);
        if (count < 1) {
            throw new StbTrueTypeException("Input does not contain a supported font");
        }
        List<StbFont> fonts = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            fonts.add(load(data, index));
        }
        return Collections.unmodifiableList(fonts);
    }
}
