package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Limits resource usage for every STB TrueType instance.
 *
 * Usually the defaults are fine, but if you wish to change the limits, set them
 * before any {@link StbFont} is initialized.
 * Limits are locked afterwards and subsequent calls to the set methods do nothing.
 *
 * A limit value of {@code 0} disables that specific check and leaves the caller's
 * allocator or JVM policy in charge, except for max dimensions which must be positive.
 */
public final class TrueTypeLimits {

    private static int maxSingleAllocationBytes = 256 * 1024 * 1024;
    private static long maxTotalAllocationPerOperationBytes = 1L * 1024 * 1024 * 1024;
    private static int maxDimensions = 1 << 24;
    private static int maxFontDataBytes = 256 * 1024 * 1024;
    private static int maxGlyphVertices = 1 << 20;
    private static volatile boolean locked = false;

    private TrueTypeLimits() {
    }

    public static void lock() {
        locked = true;
    }

    public static boolean isLocked() {
        return locked;
    }

    public static void setMaxDimensions(int maxDimensions) {
        if (locked) return;
        if (maxDimensions <= 0) {
            throw new IllegalArgumentException("Max dimensions must be positive");
        }
        TrueTypeLimits.maxDimensions = maxDimensions;
    }

    public static int getMaxDimensions() {
        return maxDimensions;
    }

    public static void setMaxSingleAllocationBytes(int maxSingleAllocationBytes) {
        if (locked) return;
        TrueTypeLimits.maxSingleAllocationBytes = maxSingleAllocationBytes;
    }

    public static int getMaxSingleAllocationBytes() {
        return maxSingleAllocationBytes;
    }

    public static void setMaxTotalAllocationPerOperationBytes(long maxTotalAllocationPerOperationBytes) {
        if (locked) return;
        TrueTypeLimits.maxTotalAllocationPerOperationBytes = maxTotalAllocationPerOperationBytes;
    }

    public static long getMaxTotalAllocationPerOperationBytes() {
        return maxTotalAllocationPerOperationBytes;
    }

    public static void setMaxFontDataBytes(int maxFontDataBytes) {
        if (locked) return;
        TrueTypeLimits.maxFontDataBytes = maxFontDataBytes;
    }

    public static int getMaxFontDataBytes() {
        return maxFontDataBytes;
    }

    public static void setMaxGlyphVertices(int maxGlyphVertices) {
        if (locked) return;
        TrueTypeLimits.maxGlyphVertices = maxGlyphVertices;
    }

    public static int getMaxGlyphVertices() {
        return maxGlyphVertices;
    }

    public static boolean fontDataFits(ByteBuffer fontData) {
        if (fontData == null || maxFontDataBytes == 0) {
            return true;
        }
        return fontData.remaining() <= maxFontDataBytes;
    }

    public static void checkFontData(ByteBuffer fontData) {
        if (!fontDataFits(fontData)) {
            throw new StbTrueTypeException("Font data exceeds configured limit: "
                    + fontData.remaining() + " > " + maxFontDataBytes);
        }
    }

    public static void checkMaxSingleAllocationBytes(long size) {
        if (size <= 0 || size > Integer.MAX_VALUE) {
            throw new StbTrueTypeException("Invalid allocation size requested: " + size);
        }
        if (maxSingleAllocationBytes > 0 && size > maxSingleAllocationBytes) {
            throw new StbTrueTypeException("Allocation exceeds per-buffer limit: "
                    + size + " > " + maxSingleAllocationBytes);
        }
    }

    public static void checkMaxTotalAllocationPerOperationBytes(long size) {
        if (size <= 0) {
            throw new StbTrueTypeException("Invalid cumulative allocation size requested: " + size);
        }
        if (maxTotalAllocationPerOperationBytes > 0 && size > maxTotalAllocationPerOperationBytes) {
            throw new StbTrueTypeException("Allocation exceeds per-operation limit: "
                    + size + " > " + maxTotalAllocationPerOperationBytes);
        }
    }

    public static void checkBitmapDimensions(int width, int height) {
        if (width < 0 || height < 0) {
            throw new StbTrueTypeException("Invalid bitmap dimensions: " + width + "x" + height);
        }
        if (maxDimensions > 0 && (width > maxDimensions || height > maxDimensions)) {
            throw new StbTrueTypeException("GlyphBitmap dimensions exceed configured limit: "
                    + width + "x" + height + " > " + maxDimensions);
        }
        long totalPixels = (long) width * height;
        if (totalPixels > Integer.MAX_VALUE) {
            throw new StbTrueTypeException("GlyphBitmap too large");
        }
    }

    public static int checkedBitmapBufferSize(int width, int height, int bytesPerPixel) {
        if (bytesPerPixel <= 0) {
            throw new StbTrueTypeException("Invalid bitmap format");
        }
        checkBitmapDimensions(width, height);
        long size = (long) width * height * bytesPerPixel;
        if (size < 0 || size > Integer.MAX_VALUE) {
            throw new StbTrueTypeException("GlyphBitmap buffer size overflow");
        }
        return (int) size;
    }

    public static void checkVertexCount(int count) {
        if (count < 0) {
            throw new StbTrueTypeException("Invalid glyph vertex count: " + count);
        }
        if (maxGlyphVertices > 0 && count > maxGlyphVertices) {
            throw new StbTrueTypeException("Glyph vertex count exceeds configured limit: "
                    + count + " > " + maxGlyphVertices);
        }
    }

    public static IntFunction<ByteBuffer> limitedAllocator(IntFunction<ByteBuffer> allocator) {
        IntFunction<ByteBuffer> delegate = Objects.requireNonNull(allocator, "allocator");
        return new IntFunction<ByteBuffer>() {
            private long totalAllocated;

            @Override
            public ByteBuffer apply(int size) {
                checkMaxSingleAllocationBytes(size);
                long nextTotal = totalAllocated + (long) size;
                if (nextTotal < totalAllocated) {
                    throw new StbTrueTypeException("Allocation counter overflow");
                }
                checkMaxTotalAllocationPerOperationBytes(nextTotal);
                ByteBuffer out;
                try {
                    out = delegate.apply(size);
                } catch (OutOfMemoryError e) {
                    throw new StbTrueTypeException("Allocator failed for " + size + " bytes", e);
                }
                totalAllocated = nextTotal;
                return out;
            }
        };
    }
}
