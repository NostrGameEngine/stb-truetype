package org.ngengine.stbttf;

import java.nio.ByteBuffer;
import java.util.function.IntFunction;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Internal allocator-aware execution context used by {@link StbFont}.
 */
final class TrueTypeContext {

    private static final IntFunction<ByteBuffer> DEFAULT_ALLOCATOR = ByteBuffer::allocate;
    private final IntFunction<ByteBuffer> allocator;

    TrueTypeContext() {
        this(DEFAULT_ALLOCATOR);
    }

    TrueTypeContext(IntFunction<ByteBuffer> allocator) {
        TrueTypeLimits.lock();
        this.allocator = allocator == null ? DEFAULT_ALLOCATOR : allocator;
    }

    IntFunction<ByteBuffer> getAllocator() {
        return allocator;
    }

    private IntFunction<ByteBuffer> operationAllocator() {
        return TrueTypeLimits.limitedAllocator(allocator);
    }

    private void checkBitmapRequest(int width, int height) {
        TrueTypeLimits.checkBitmapDimensions(width, height);
        if (width > 0 && height > 0) {
            TrueTypeLimits.checkMaxSingleAllocationBytes((long) width * height);
        }
    }

    private void checkBoxRequest(int boxX0, int boxY0, int boxX1, int boxY1) {
        long width = (long) boxX1 - boxX0;
        long height = (long) boxY1 - boxY0;
        if (width < 0 || height < 0 || width > Integer.MAX_VALUE || height > Integer.MAX_VALUE) {
            throw new StbTrueTypeException("Invalid bitmap box");
        }
        checkBitmapRequest((int) width, (int) height);
    }

    private void checkPaddedBoxRequest(int boxX0, int boxY0, int boxX1, int boxY1, int padding) {
        if (padding < 0) {
            throw new StbTrueTypeException("Invalid negative padding: " + padding);
        }
        long width = (long) boxX1 - boxX0 + 2L * padding;
        long height = (long) boxY1 - boxY0 + 2L * padding;
        if (width < 0 || height < 0 || width > Integer.MAX_VALUE || height > Integer.MAX_VALUE) {
            throw new StbTrueTypeException("Invalid padded bitmap box");
        }
        checkBitmapRequest((int) width, (int) height);
    }

    private void checkVertices(GlyphVertex[] vertices, int numVertices) {
        TrueTypeLimits.checkVertexCount(numVertices);
        if (vertices != null && numVertices > vertices.length) {
            throw new StbTrueTypeException("Glyph vertex count exceeds supplied vertex buffer");
        }
    }

    public int stbtt_InitFont(StbttFontInfo info, ByteBuffer data, int offset) {
        TrueTypeLimits.checkFontData(data);
        return TrueTypeEngine.stbtt_InitFont(info, data, offset);
    }

    public int stbtt_InitFont(StbttFontInfo info, ByteBuffer data) {
        return stbtt_InitFont(info, data, 0);
    }

    public GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, float scaleX, float scaleY, int codepoint,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmap(info, scaleX, scaleY, codepoint, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                          int shiftX, int shiftY, AtomicInteger width, AtomicInteger height,
                                          AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetCodepointBitmap(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                          float shiftX, float shiftY, AtomicInteger width, AtomicInteger height,
                                          AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetCodepointBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                                  int codepoint, AtomicInteger width, AtomicInteger height,
                                                  AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, codepoint, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, float scaleX, float scaleY, int glyph,
                                      AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmap(info, scaleX, scaleY, glyph, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, float scaleX, float scaleY, int glyph,
                                      int shiftX, int shiftY, AtomicInteger width, AtomicInteger height,
                                      AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetGlyphBitmap(StbttFontInfo info, float scaleX, float scaleY, int glyph,
                                      float shiftX, float shiftY, AtomicInteger width, AtomicInteger height,
                                      AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff, operationAllocator());
    }

    public GlyphBitmap stbtt_GetGlyphBitmapSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY,
                                             int glyph, AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSubpixel(info, scaleX, scaleY, shiftX, shiftY, glyph, width, height, xoff, yoff, operationAllocator());
    }

    public void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                          float scaleX, float scaleY, int codepoint) {
        TrueTypeEngine.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, codepoint);
    }

    public void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                          float scaleX, float scaleY, int codepoint, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeCodepointBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, codepoint,
                workspace);
    }

    public void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                          float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, codepoint);
    }

    public void stbtt_MakeCodepointBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                          float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                          StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY,
                shiftX, shiftY, codepoint, workspace);
    }

    public void stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                  float scaleX, float scaleY, float shiftX, float shiftY, int codepoint) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, codepoint);
    }

    public void stbtt_MakeCodepointBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                                  float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                                  StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY,
                shiftX, shiftY, codepoint, workspace);
    }

    public void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                      float scaleX, float scaleY, int glyph) {
        TrueTypeEngine.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, glyph);
    }

    public void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                      float scaleX, float scaleY, int glyph, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeGlyphBitmap(info, output, outWidth, outHeight, outStride, scaleX, scaleY, glyph,
                workspace);
    }

    public void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                      float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, glyph);
    }

    public void stbtt_MakeGlyphBitmap(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                      float scaleX, float scaleY, float shiftX, float shiftY, int glyph,
                                      StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY,
                shiftX, shiftY, glyph, workspace);
    }

    public void stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY, int glyph) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY, shiftX, shiftY, glyph);
    }

    public void stbtt_MakeGlyphBitmapSubpixel(StbttFontInfo info, ByteBuffer output, int outWidth, int outHeight, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY, int glyph,
                                              StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixel(info, output, outWidth, outHeight, outStride, scaleX, scaleY,
                shiftX, shiftY, glyph, workspace);
    }

    public int stbtt_MakeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY,
                                              GlyphVertex[] vertices, int numVertices, int xoff, int yoff) {
        checkBitmapRequest(outWidth, outHeight);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphBitmapWithShape(output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, xoff, yoff);
    }

    public int stbtt_MakeGlyphBitmapWithShape(ByteBuffer output, int outWidth, int outHeight, int outStride,
                                              float scaleX, float scaleY, float shiftX, float shiftY,
                                              GlyphVertex[] vertices, int numVertices, int xoff, int yoff,
                                              StbttRasterWorkspace workspace) {
        checkBitmapRequest(outWidth, outHeight);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphBitmapWithShape(output, outWidth, outHeight, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, xoff, yoff, workspace);
    }

    public int stbtt_GetRasterWorkspaceEdgeCapacity(GlyphVertex[] vertices, int numVertices,
                                                    float scaleX, float scaleY, float flatnessInPixels) {
        return TrueTypeEngine.stbtt_GetRasterWorkspaceEdgeCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
    }

    public int stbtt_GetRasterWorkspaceScanCapacity(GlyphVertex[] vertices, int numVertices,
                                                    float scaleX, float scaleY, float flatnessInPixels) {
        return TrueTypeEngine.stbtt_GetRasterWorkspaceScanCapacity(vertices, numVertices, scaleX, scaleY, flatnessInPixels);
    }

    public int stbtt_GetRasterWorkspaceRowCoverageCapacity(int outWidth) {
        return TrueTypeEngine.stbtt_GetRasterWorkspaceRowCoverageCapacity(outWidth);
    }

    public int stbtt_GetRasterWorkspaceCapacities(GlyphVertex[] vertices, int numVertices,
                                                  float scaleX, float scaleY, float flatnessInPixels, int outWidth,
                                                  AtomicInteger edgeCapacity, AtomicInteger scanCapacity, AtomicInteger rowCoverageCapacity) {
        return TrueTypeEngine.stbtt_GetRasterWorkspaceCapacities(vertices, numVertices, scaleX, scaleY, flatnessInPixels,
                outWidth, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int stbtt_GetRasterWorkspaceCapacitiesForBox(GlyphVertex[] vertices, int numVertices,
                                                        float scaleX, float scaleY, float flatnessInPixels,
                                                        int boxX0, int boxX1,
                                                        AtomicInteger edgeCapacity, AtomicInteger scanCapacity,
                                                        AtomicInteger rowCoverageCapacity) {
        return TrueTypeEngine.stbtt_GetRasterWorkspaceCapacitiesForBox(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int stbtt_RasterWorkspaceCapacitiesValid(GlyphVertex[] vertices, int numVertices,
                                                    float scaleX, float scaleY, float flatnessInPixels,
                                                    int outWidth) {
        return TrueTypeEngine.stbtt_RasterWorkspaceCapacitiesValid(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, outWidth);
    }

    public int stbtt_RasterWorkspaceCapacitiesValidForBox(GlyphVertex[] vertices, int numVertices,
                                                          float scaleX, float scaleY, float flatnessInPixels,
                                                          int boxX0, int boxX1) {
        return TrueTypeEngine.stbtt_RasterWorkspaceCapacitiesValidForBox(vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1);
    }

    public int stbtt_RasterWorkspaceFits(StbttRasterWorkspace workspace, int edgeCapacity,
                                         int scanCapacity, int rowCoverageCapacity) {
        return TrueTypeEngine.stbtt_RasterWorkspaceFits(workspace, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int stbtt_RasterWorkspaceFits(StbttRasterWorkspace workspace, GlyphVertex[] vertices, int numVertices,
                                         float scaleX, float scaleY, float flatnessInPixels, int outWidth) {
        return TrueTypeEngine.stbtt_RasterWorkspaceFits(workspace, vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, outWidth);
    }

    public int stbtt_RasterWorkspaceFitsForBox(StbttRasterWorkspace workspace,
                                               GlyphVertex[] vertices, int numVertices,
                                               float scaleX, float scaleY, float flatnessInPixels,
                                               int boxX0, int boxX1) {
        return TrueTypeEngine.stbtt_RasterWorkspaceFitsForBox(workspace, vertices, numVertices, scaleX, scaleY,
                flatnessInPixels, boxX0, boxX1);
    }

    public int stbtt_InitRasterWorkspace(StbttRasterWorkspace workspace,
                                         float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1, int[] edgeDir,
                                         float[] scanX, int[] scanDir, float[] rowCoverage) {
        return TrueTypeEngine.stbtt_InitRasterWorkspace(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir,
                scanX, scanDir, rowCoverage);
    }

    public int stbtt_InitRasterWorkspaceChecked(StbttRasterWorkspace workspace,
                                                float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                int edgeCapacity, int scanCapacity, int rowCoverageCapacity) {
        return TrueTypeEngine.stbtt_InitRasterWorkspaceChecked(workspace, edgeX0, edgeY0, edgeX1, edgeY1, edgeDir,
                scanX, scanDir, rowCoverage, edgeCapacity, scanCapacity, rowCoverageCapacity);
    }

    public int stbtt_InitRasterWorkspaceCheckedForBox(StbttRasterWorkspace workspace,
                                                      float[] edgeX0, float[] edgeY0, float[] edgeX1, float[] edgeY1,
                                                      int[] edgeDir, float[] scanX, int[] scanDir, float[] rowCoverage,
                                                      GlyphVertex[] vertices, int numVertices,
                                                      float scaleX, float scaleY, float flatnessInPixels,
                                                      int boxX0, int boxX1) {
        return TrueTypeEngine.stbtt_InitRasterWorkspaceCheckedForBox(workspace, edgeX0, edgeY0, edgeX1, edgeY1,
                edgeDir, scanX, scanDir, rowCoverage, vertices, numVertices, scaleX, scaleY, flatnessInPixels,
                boxX0, boxX1);
    }

    public void stbtt_ResetRasterWorkspace(StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_ResetRasterWorkspace(workspace);
    }

    public int stbtt_GetPrefilterWorkspaceSize() {
        return TrueTypeEngine.stbtt_GetPrefilterWorkspaceSize();
    }

    public int stbtt_PrefilterWorkspaceFits(int[] prefilterWorkspace) {
        return TrueTypeEngine.stbtt_PrefilterWorkspaceFits(prefilterWorkspace);
    }

    public int stbtt_ResetPrefilterWorkspace(int[] prefilterWorkspace) {
        return TrueTypeEngine.stbtt_ResetPrefilterWorkspace(prefilterWorkspace);
    }

    public int stbtt_MakeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY,
                                                    GlyphVertex[] vertices, int numVertices,
                                                    int boxX0, int boxY0, int boxX1, int boxY1) {
        checkBoxRequest(boxX0, boxY0, boxX1, boxY1);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphBitmapWithShapeAndBox(output, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, boxX0, boxY0, boxX1, boxY1);
    }

    public int stbtt_MakeGlyphBitmapWithShapeAndBox(ByteBuffer output, int outStride,
                                                    float scaleX, float scaleY, float shiftX, float shiftY,
                                                    GlyphVertex[] vertices, int numVertices,
                                                    int boxX0, int boxY0, int boxX1, int boxY1,
                                                    StbttRasterWorkspace workspace) {
        checkBoxRequest(boxX0, boxY0, boxX1, boxY1);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphBitmapWithShapeAndBox(output, outStride,
                scaleX, scaleY, shiftX, shiftY, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, workspace);
    }

    public GlyphBitmap stbtt_GetGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                      GlyphVertex[] vertices, int numVertices,
                                                      int boxX0, int boxY0, int boxX1, int boxY1) {
        checkBoxRequest(boxX0, boxY0, boxX1, boxY1);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, operationAllocator());
    }

    public GlyphBitmap stbtt_GetGlyphBitmapWithShapeAndBox(float scaleX, float scaleY, float shiftX, float shiftY,
                                                      GlyphVertex[] vertices, int numVertices,
                                                      int boxX0, int boxY0, int boxX1, int boxY1, int strideInBytes) {
        checkBoxRequest(boxX0, boxY0, boxX1, boxY1);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_GetGlyphBitmapWithShapeAndBox(scaleX, scaleY, shiftX, shiftY, vertices, numVertices,
                boxX0, boxY0, boxX1, boxY1, strideInBytes, operationAllocator());
    }

    public void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                          float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                          AtomicReference<Float> subX, AtomicReference<Float> subY, int codepoint) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, codepoint);
    }

    public void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                          float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                          AtomicReference<Float> subX, AtomicReference<Float> subY, int codepoint, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, codepoint, workspace);
    }

    public void stbtt_MakeCodepointBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                          float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                          AtomicReference<Float> subX, AtomicReference<Float> subY, int codepoint, StbttRasterWorkspace workspace,
                                                          int[] prefilterWorkspace) {
        TrueTypeEngine.stbtt_MakeCodepointBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, codepoint, workspace, prefilterWorkspace);
    }

    public void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                      float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                      AtomicReference<Float> subX, AtomicReference<Float> subY, int glyph) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph);
    }

    public void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                      float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                      AtomicReference<Float> subX, AtomicReference<Float> subY, int glyph, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph, workspace);
    }

    public void stbtt_MakeGlyphBitmapSubpixelPrefilter(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                                      float scaleX, float scaleY, float shiftX, float shiftY, int oversampleX, int oversampleY,
                                                      AtomicReference<Float> subX, AtomicReference<Float> subY, int glyph, StbttRasterWorkspace workspace,
                                                      int[] prefilterWorkspace) {
        TrueTypeEngine.stbtt_MakeGlyphBitmapSubpixelPrefilter(info, output, outW, outH, outStride, scaleX, scaleY, shiftX, shiftY,
                oversampleX, oversampleY, subX, subY, glyph, workspace, prefilterWorkspace);
    }

    public ByteBuffer stbtt_GetGlyphSDF(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphSDF(info, scale, glyph, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff, operationAllocator());
    }

    public ByteBuffer stbtt_GetGlyphSDF(StbttFontInfo info, float scale, int glyph, int padding,
                                       int onedgeValue, float pixelDistScale,
                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                       GlyphVertex[] vertices,
                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                       float[] sdfRoots, float[] sdfPrecompute) {
        return TrueTypeEngine.stbtt_GetGlyphSDF(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, operationAllocator(), vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots,
                sdfPrecompute);
    }

    public ByteBuffer stbtt_GetCodepointSDF(StbttFontInfo info, float scale, int codepoint, int padding,
                                           int onedgeValue, float pixelDistScale,
                                           AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                           GlyphVertex[] vertices,
                                           AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                           float[] sdfRoots, float[] sdfPrecompute) {
        return TrueTypeEngine.stbtt_GetCodepointSDF(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, operationAllocator(), vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots,
                sdfPrecompute);
    }

    public int stbtt_GetGlyphSDFPrecomputeSize(StbttFontInfo info, int glyph) {
        return TrueTypeEngine.stbtt_GetGlyphSDFPrecomputeSize(info, glyph);
    }

    public int stbtt_GetBitmapByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1) {
        return TrueTypeEngine.stbtt_GetBitmapByteSizeFromBox(boxX0, boxY0, boxX1, boxY1);
    }

    public int stbtt_GetBitmapByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1,
                                                        int strideInBytes) {
        return TrueTypeEngine.stbtt_GetBitmapByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes);
    }

    public int stbtt_GetBitmapSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetBitmapSizeFromBox(boxX0, boxY0, boxX1, boxY1,
                width, height, xoff, yoff);
    }

    public int stbtt_GetBitmapSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1,
                                                    int strideInBytes,
                                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetBitmapSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, strideInBytes,
                width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphSDFByteSize(StbttFontInfo info, float scale, int glyph, int padding,
                                         int onedgeValue, float pixelDistScale) {
        return TrueTypeEngine.stbtt_GetGlyphSDFByteSize(info, scale, glyph, padding, onedgeValue, pixelDistScale);
    }

    public int stbtt_GetGlyphSDFByteSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding,
                                                   int onedgeValue, float pixelDistScale, int strideInBytes) {
        return TrueTypeEngine.stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue,
                pixelDistScale, strideInBytes);
    }

    public int stbtt_GetGlyphSDFByteSize(StbttFontInfo info, float scale, int glyph, int padding,
                                         int onedgeValue, float pixelDistScale,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphSDFByteSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphSDFByteSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding,
                                                   int onedgeValue, float pixelDistScale, int strideInBytes,
                                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphSDFByteSizeWithStride(info, scale, glyph, padding, onedgeValue,
                pixelDistScale, strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_PrecomputeGlyphSDFEdges(GlyphVertex[] vertices, int numVertices, float scale, float[] sdfPrecompute) {
        return TrueTypeEngine.stbtt_PrecomputeGlyphSDFEdges(vertices, numVertices, scale, sdfPrecompute);
    }

    public int stbtt_GetSDFByteSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding) {
        return TrueTypeEngine.stbtt_GetSDFByteSizeFromBox(boxX0, boxY0, boxX1, boxY1, padding);
    }

    public int stbtt_GetSDFByteSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                                     int strideInBytes) {
        return TrueTypeEngine.stbtt_GetSDFByteSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, strideInBytes);
    }

    public int stbtt_GetSDFSizeFromBox(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetSDFSizeFromBox(boxX0, boxY0, boxX1, boxY1, padding,
                width, height, xoff, yoff);
    }

    public int stbtt_GetSDFSizeFromBoxWithStride(int boxX0, int boxY0, int boxX1, int boxY1, int padding,
                                                 int strideInBytes,
                                                 AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetSDFSizeFromBoxWithStride(boxX0, boxY0, boxX1, boxY1, padding, strideInBytes,
                width, height, xoff, yoff);
    }

    public int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                  float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                  AtomicInteger xoff, AtomicInteger yoff) {
        checkBitmapRequest(outW, outH);
        return TrueTypeEngine.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff);
    }

    public int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                  float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                  float[] sdfRoots) {
        checkBitmapRequest(outW, outH);
        return TrueTypeEngine.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots);
    }

    public int stbtt_MakeGlyphSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                  float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                  AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                  AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                  float[] sdfRoots, float[] sdfPrecompute) {
        checkBitmapRequest(outW, outH);
        return TrueTypeEngine.stbtt_MakeGlyphSDF(info, output, outW, outH, outStride, scale, glyph, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                           float[] sdfRoots) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           int boxX0, int boxY0, int boxX1, int boxY1,
                                           float[] sdfRoots) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                           float[] sdfRoots, float[] sdfPrecompute) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           int boxX0, int boxY0, int boxX1, int boxY1,
                                           float[] sdfRoots, float[] sdfPrecompute) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots, sdfPrecompute);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                           float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots,
                sdfPrecompute, sdfPrecomputeReady);
    }

    public int stbtt_MakeGlyphSDFWithShape(ByteBuffer output, int outW, int outH, int outStride,
                                           float scale, int padding, int onedgeValue, float pixelDistScale,
                                           AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices, int numVertices,
                                           int boxX0, int boxY0, int boxX1, int boxY1,
                                           float[] sdfRoots, float[] sdfPrecompute, boolean sdfPrecomputeReady) {
        checkBitmapRequest(outW, outH);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_MakeGlyphSDFWithShape(output, outW, outH, outStride, scale, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, numVertices, boxX0, boxY0, boxX1, boxY1, sdfRoots,
                sdfPrecompute, sdfPrecomputeReady);
    }

    public ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                       GlyphVertex[] vertices, int numVertices,
                                                       int boxX0, int boxY0, int boxX1, int boxY1,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        checkPaddedBoxRequest(boxX0, boxY0, boxX1, boxY1, padding);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, width, height, xoff, yoff, operationAllocator());
    }

    public ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                       GlyphVertex[] vertices, int numVertices,
                                                       int boxX0, int boxY0, int boxX1, int boxY1,
                                                       int strideInBytes,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        checkPaddedBoxRequest(boxX0, boxY0, boxX1, boxY1, padding);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, strideInBytes, width, height, xoff, yoff, operationAllocator());
    }

    public ByteBuffer stbtt_GetGlyphSDFWithShapeAndBox(float scale, int padding, int onedgeValue, float pixelDistScale,
                                                       GlyphVertex[] vertices, int numVertices,
                                                       int boxX0, int boxY0, int boxX1, int boxY1,
                                                       int strideInBytes,
                                                       AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                       float[] sdfRoots, float[] sdfPrecompute,
                                                       boolean sdfPrecomputeReady) {
        checkPaddedBoxRequest(boxX0, boxY0, boxX1, boxY1, padding);
        checkVertices(vertices, numVertices);
        return TrueTypeEngine.stbtt_GetGlyphSDFWithShapeAndBox(scale, padding, onedgeValue, pixelDistScale,
                vertices, numVertices, boxX0, boxY0, boxX1, boxY1, strideInBytes, width, height, xoff, yoff,
                operationAllocator(), sdfRoots, sdfPrecompute, sdfPrecomputeReady);
    }

    public int stbtt_GetGlyphSDFSize(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphSDFSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue,
                                               float pixelDistScale, int strideInBytes,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphSDFSize(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue, float pixelDistScale,
                                     AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                     AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphSDFSize(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphSDFSizeWithStride(StbttFontInfo info, float scale, int glyph, int padding, int onedgeValue,
                                               float pixelDistScale, int strideInBytes,
                                               AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                               AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphSDFSizeWithStride(info, scale, glyph, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public ByteBuffer stbtt_GetCodepointSDF(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                          AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointSDF(info, scale, codepoint, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff, operationAllocator());
    }

    public int stbtt_GetCodepointSDFPrecomputeSize(StbttFontInfo info, int codepoint) {
        return TrueTypeEngine.stbtt_GetCodepointSDFPrecomputeSize(info, codepoint);
    }

    public int stbtt_GetCodepointSDFByteSize(StbttFontInfo info, float scale, int codepoint, int padding,
                                             int onedgeValue, float pixelDistScale) {
        return TrueTypeEngine.stbtt_GetCodepointSDFByteSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale);
    }

    public int stbtt_GetCodepointSDFByteSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding,
                                                       int onedgeValue, float pixelDistScale, int strideInBytes) {
        return TrueTypeEngine.stbtt_GetCodepointSDFByteSizeWithStride(info, scale, codepoint, padding, onedgeValue,
                pixelDistScale, strideInBytes);
    }

    public int stbtt_GetCodepointSDFByteSize(StbttFontInfo info, float scale, int codepoint, int padding,
                                             int onedgeValue, float pixelDistScale,
                                             AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointSDFByteSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointSDFByteSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding,
                                                       int onedgeValue, float pixelDistScale, int strideInBytes,
                                                       AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointSDFByteSizeWithStride(info, scale, codepoint, padding, onedgeValue,
                pixelDistScale, strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                      float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                      AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff);
    }

    public int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                      float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                      AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                      float[] sdfRoots) {
        return TrueTypeEngine.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots);
    }

    public int stbtt_MakeCodepointSDF(StbttFontInfo info, ByteBuffer output, int outW, int outH, int outStride,
                                      float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                      AtomicInteger xoff, AtomicInteger yoff, GlyphVertex[] vertices,
                                      AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1,
                                      float[] sdfRoots, float[] sdfPrecompute) {
        return TrueTypeEngine.stbtt_MakeCodepointSDF(info, output, outW, outH, outStride, scale, codepoint, padding, onedgeValue,
                pixelDistScale, xoff, yoff, vertices, tempX0, tempY0, tempX1, tempY1, sdfRoots, sdfPrecompute);
    }

    public int stbtt_GetCodepointSDFSize(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointSDFSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale, width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointSDFSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                   float pixelDistScale, int strideInBytes,
                                                   AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointSDFSizeWithStride(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointSDFSize(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue, float pixelDistScale,
                                         AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                         AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointSDFSize(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointSDFSizeWithStride(StbttFontInfo info, float scale, int codepoint, int padding, int onedgeValue,
                                                   float pixelDistScale, int strideInBytes,
                                                   AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                   AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointSDFSizeWithStride(info, scale, codepoint, padding, onedgeValue, pixelDistScale,
                strideInBytes, width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public void stbtt_InitFontVerticalOrigin(StbttFontInfo info) {
        TrueTypeEngine.stbtt_InitFontVerticalOrigin(info);
    }

    public int stbtt_FindGlyphIndex(StbttFontInfo info, int codepoint) {
        return TrueTypeEngine.stbtt_FindGlyphIndex(info, codepoint);
    }

    public float stbtt_ScaleForPixelHeight(StbttFontInfo info, float pixels) {
        return TrueTypeEngine.stbtt_ScaleForPixelHeight(info, pixels);
    }

    public void stbtt_ScaleForPixelHeight(StbttFontInfo info, float pixels, AtomicReference<Float> out) {
        if (out != null) {
            out.set(TrueTypeEngine.stbtt_ScaleForPixelHeight(info, pixels));
        }
    }

    public float stbtt_ScaleForMappingEmToPixels(StbttFontInfo info, float pixels) {
        return TrueTypeEngine.stbtt_ScaleForMappingEmToPixels(info, pixels);
    }

    public void stbtt_ScaleForMappingEmToPixels(StbttFontInfo info, float pixels, AtomicReference<Float> out) {
        if (out != null) {
            out.set(TrueTypeEngine.stbtt_ScaleForMappingEmToPixels(info, pixels));
        }
    }

    public void stbtt_GetFontVMetrics(StbttFontInfo info, AtomicInteger ascent, AtomicInteger descent, AtomicInteger lineGap) {
        TrueTypeEngine.stbtt_GetFontVMetrics(info, ascent, descent, lineGap);
    }

    public int stbtt_GetFontVMetricsOS2(StbttFontInfo info, AtomicInteger ascender, AtomicInteger descender, AtomicInteger lineGap) {
        return TrueTypeEngine.stbtt_GetFontVMetricsOS2(info, ascender, descender, lineGap);
    }

    public void stbtt_GetFontBoundingBox(StbttFontInfo info, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetFontBoundingBox(info, x0, y0, x1, y1);
    }

    public int stbtt_GetCodepointHMetrics(StbttFontInfo info, int codepoint, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        return TrueTypeEngine.stbtt_GetCodepointHMetrics(info, codepoint, advanceWidth, leftSideBearing);
    }

    public int stbtt_GetGlyphHMetrics(StbttFontInfo info, int glyphIndex, AtomicInteger advanceWidth, AtomicInteger leftSideBearing) {
        return TrueTypeEngine.stbtt_GetGlyphHMetrics(info, glyphIndex, advanceWidth, leftSideBearing);
    }

    public int stbtt_GetCodepointKernAdvance(StbttFontInfo info, int codepoint1, int codepoint2) {
        return TrueTypeEngine.stbtt_GetCodepointKernAdvance(info, codepoint1, codepoint2);
    }

    public int stbtt_GetGlyphKernAdvance(StbttFontInfo info, int glyph1, int glyph2) {
        return TrueTypeEngine.stbtt_GetGlyphKernAdvance(info, glyph1, glyph2);
    }

    public int stbtt_GetCodepointBox(StbttFontInfo info, int codepoint, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetCodepointBox(info, codepoint, x0, y0, x1, y1);
    }

    public int stbtt_GetGlyphBox(StbttFontInfo info, int glyphIndex, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_GetGlyphBox(info, glyphIndex, x0, y0, x1, y1);
    }

    public void stbtt_GetCodepointBitmapBox(StbttFontInfo info, int codepoint, float scaleX, float scaleY, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetCodepointBitmapBox(info, codepoint, scaleX, scaleY, x0, y0, x1, y1);
    }

    public void stbtt_GetCodepointBitmapBoxSubpixel(StbttFontInfo info, float scaleX, float scaleY, float shiftX, float shiftY, int codepoint,
                                                  AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetCodepointBitmapBoxSubpixel(info, scaleX, scaleY, shiftX, shiftY, codepoint, x0, y0, x1, y1);
    }

    public void stbtt_GetGlyphBitmapBox(StbttFontInfo info, int glyphIndex, float scaleX, float scaleY, AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetGlyphBitmapBox(info, glyphIndex, scaleX, scaleY, x0, y0, x1, y1);
    }

    public void stbtt_GetGlyphBitmapBoxSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY, float shiftX, float shiftY,
                                              AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeEngine.stbtt_GetGlyphBitmapBoxSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, x0, y0, x1, y1);
    }

    public int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                        AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSize(info, glyph, scaleX, scaleY, width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                        AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSize(info, glyph, scaleX, scaleY, strideInBytes, width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                        AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                        AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSize(info, glyph, scaleX, scaleY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                        AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                        AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSize(info, glyph, scaleX, scaleY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                float shiftX, float shiftY,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                float shiftX, float shiftY, int strideInBytes,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff);
    }

    public int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                float shiftX, float shiftY,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                float shiftX, float shiftY, int strideInBytes,
                                                AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                    float shiftX, float shiftY) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY);
    }

    public int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                    float shiftX, float shiftY, int strideInBytes) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                strideInBytes);
    }

    public int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                    float shiftX, float shiftY,
                                                    AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapByteSizeSubpixel(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                                    float shiftX, float shiftY, int strideInBytes,
                                                    AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSizeSubpixel(info, glyph, scaleX, scaleY, shiftX, shiftY,
                strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY, int strideInBytes,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, strideInBytes, width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY, int strideInBytes,
                                            AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSize(info, codepoint, scaleX, scaleY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                    float shiftX, float shiftY,
                                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                    float shiftX, float shiftY, int strideInBytes,
                                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                strideInBytes, width, height, xoff, yoff);
    }

    public int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                    float shiftX, float shiftY,
                                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                    AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                    float shiftX, float shiftY, int strideInBytes,
                                                    AtomicInteger width, AtomicInteger height, AtomicInteger xoff, AtomicInteger yoff,
                                                    AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY, strideInBytes,
                width, height, xoff, yoff, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSize(info, glyph, scaleX, scaleY);
    }

    public int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSize(info, glyph, scaleX, scaleY, strideInBytes);
    }

    public int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY,
                                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSize(info, glyph, scaleX, scaleY, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetGlyphBitmapByteSize(StbttFontInfo info, int glyph, float scaleX, float scaleY, int strideInBytes,
                                            AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetGlyphBitmapByteSize(info, glyph, scaleX, scaleY, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY);
    }

    public int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                int strideInBytes) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY, strideInBytes);
    }

    public int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapByteSize(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                int strideInBytes, AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSize(info, codepoint, scaleX, scaleY, strideInBytes,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                        float shiftX, float shiftY) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY);
    }

    public int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                        float shiftX, float shiftY, int strideInBytes) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                strideInBytes);
    }

    public int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                        float shiftX, float shiftY,
                                                        AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetCodepointBitmapByteSizeSubpixel(StbttFontInfo info, int codepoint, float scaleX, float scaleY,
                                                        float shiftX, float shiftY, int strideInBytes,
                                                        AtomicInteger tempX0, AtomicInteger tempY0, AtomicInteger tempX1, AtomicInteger tempY1) {
        return TrueTypeEngine.stbtt_GetCodepointBitmapByteSizeSubpixel(info, codepoint, scaleX, scaleY, shiftX, shiftY,
                strideInBytes, tempX0, tempY0, tempX1, tempY1);
    }

    public int stbtt_GetKerningTableLength(StbttFontInfo info) {
        return TrueTypeEngine.stbtt_GetKerningTableLength(info);
    }

    public int stbtt_GetKerningTable(StbttFontInfo info, StbttKerningEntry[] table, int tableLength) {
        return TrueTypeEngine.stbtt_GetKerningTable(info, table, tableLength);
    }

    public int stbtt_GetCodepointShape(StbttFontInfo info, int codepoint, GlyphVertex[] output) {
        int count = TrueTypeEngine.stbtt_GetCodepointShapeCount(info, codepoint);
        TrueTypeLimits.checkVertexCount(count);
        if (output != null && output.length < count) {
            return count;
        }
        return TrueTypeEngine.stbtt_GetCodepointShape(info, codepoint, output);
    }

    public int stbtt_GetCodepointShapeCount(StbttFontInfo info, int codepoint) {
        int count = TrueTypeEngine.stbtt_GetCodepointShapeCount(info, codepoint);
        TrueTypeLimits.checkVertexCount(count);
        return count;
    }

    public GlyphVertex[] stbtt_GetCodepointShape(StbttFontInfo info, int codepoint) {
        int count = stbtt_GetCodepointShapeCount(info, codepoint);
        if (count <= 0) {
            return null;
        }
        GlyphVertex[] vertices = new GlyphVertex[count];
        int written = TrueTypeEngine.stbtt_GetCodepointShape(info, codepoint, vertices);
        return written == count ? vertices : null;
    }

    public int stbtt_GetGlyphShape(StbttFontInfo info, int glyphIndex, GlyphVertex[] output) {
        int count = TrueTypeEngine.stbtt_GetGlyphShapeCount(info, glyphIndex);
        TrueTypeLimits.checkVertexCount(count);
        if (output != null && output.length < count) {
            return count;
        }
        return TrueTypeEngine.stbtt_GetGlyphShape(info, glyphIndex, output);
    }

    public int stbtt_GetGlyphShapeCount(StbttFontInfo info, int glyphIndex) {
        int count = TrueTypeEngine.stbtt_GetGlyphShapeCount(info, glyphIndex);
        TrueTypeLimits.checkVertexCount(count);
        return count;
    }

    public GlyphVertex[] stbtt_GetGlyphShape(StbttFontInfo info, int glyphIndex) {
        int count = stbtt_GetGlyphShapeCount(info, glyphIndex);
        if (count <= 0) {
            return null;
        }
        GlyphVertex[] vertices = new GlyphVertex[count];
        int written = TrueTypeEngine.stbtt_GetGlyphShape(info, glyphIndex, vertices);
        return written == count ? vertices : null;
    }

    public void stbtt_FreeBitmap(ByteBuffer pixels, Object userdata) {
        TrueTypeEngine.stbtt_FreeBitmap(pixels, userdata);
    }

    public void stbtt_FreeShape(StbttFontInfo info, GlyphVertex[] vertices) {
        TrueTypeEngine.stbtt_FreeShape(info, vertices);
    }

    public int stbtt_ResetShape(GlyphVertex[] vertices, int numVertices) {
        return TrueTypeEngine.stbtt_ResetShape(vertices, numVertices);
    }

    public int stbtt_ResetVertex(GlyphVertex vertex) {
        return TrueTypeEngine.stbtt_ResetVertex(vertex);
    }

    public int stbtt_ResetAlignedQuad(StbttAlignedQuad quad) {
        return TrueTypeEngine.stbtt_ResetAlignedQuad(quad);
    }

    public int stbtt_ResetAtomicInteger(AtomicInteger ref) {
        return TrueTypeEngine.stbtt_ResetAtomicInteger(ref);
    }

    public int stbtt_ResetAtomicFloatReference(AtomicReference<Float> ref) {
        return TrueTypeEngine.stbtt_ResetAtomicFloatReference(ref);
    }

    public int stbtt_ResetAtomicIntegers(AtomicInteger[] refs, int numRefs) {
        return TrueTypeEngine.stbtt_ResetAtomicIntegers(refs, numRefs);
    }

    public int stbtt_ResetAtomicFloatReferences(AtomicReference<Float>[] refs, int numRefs) {
        return TrueTypeEngine.stbtt_ResetAtomicFloatReferences(refs, numRefs);
    }

    public int stbtt_ClearPixels(ByteBuffer pixels, int width, int height, int strideInBytes) {
        return TrueTypeEngine.stbtt_ClearPixels(pixels, width, height, strideInBytes);
    }

    public int stbtt_PixelsFit(ByteBuffer pixels, int width, int height, int strideInBytes) {
        return TrueTypeEngine.stbtt_PixelsFit(pixels, width, height, strideInBytes);
    }

    public int stbtt_PixelsRectFit(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                                   int x, int y, int width, int height) {
        return TrueTypeEngine.stbtt_PixelsRectFit(pixels, bufferWidth, bufferHeight, strideInBytes, x, y, width, height);
    }

    public int stbtt_ClearPixelsRect(ByteBuffer pixels, int bufferWidth, int bufferHeight, int strideInBytes,
                                     int x, int y, int width, int height) {
        return TrueTypeEngine.stbtt_ClearPixelsRect(pixels, bufferWidth, bufferHeight, strideInBytes, x, y, width, height);
    }

    public int stbtt_ClearBitmap(GlyphBitmap bitmap) {
        return TrueTypeEngine.stbtt_ClearBitmap(bitmap);
    }

    public int stbtt_BitmapFits(GlyphBitmap bitmap) {
        return TrueTypeEngine.stbtt_BitmapFits(bitmap);
    }

    public int stbtt_BitmapRectFits(GlyphBitmap bitmap, int x, int y, int width, int height) {
        return TrueTypeEngine.stbtt_BitmapRectFits(bitmap, x, y, width, height);
    }

    public int stbtt_ClearBitmapRect(GlyphBitmap bitmap, int x, int y, int width, int height) {
        return TrueTypeEngine.stbtt_ClearBitmapRect(bitmap, x, y, width, height);
    }

    public void stbtt_FreeSDF(ByteBuffer bitmap, Object userdata) {
        TrueTypeEngine.stbtt_FreeSDF(bitmap, userdata);
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindSVGDocBuffer(StbttFontInfo, int)} to avoid copying SVG bytes.
     */
    @Deprecated
    public byte[] stbtt_FindSVGDoc(StbttFontInfo info, int glyph) {
        return TrueTypeEngine.stbtt_FindSVGDoc(info, glyph);
    }

    public ByteBuffer stbtt_FindSVGDocBuffer(StbttFontInfo info, int glyph) {
        return TrueTypeEngine.stbtt_FindSVGDocBuffer(info, glyph);
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetCodepointSVGBuffer(StbttFontInfo, int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public int stbtt_GetCodepointSVG(StbttFontInfo info, int codepoint, String[] svg) {
        return TrueTypeEngine.stbtt_GetCodepointSVG(info, codepoint, svg);
    }

    public ByteBuffer stbtt_GetCodepointSVGBuffer(StbttFontInfo info, int codepoint) {
        return TrueTypeEngine.stbtt_GetCodepointSVGBuffer(info, codepoint);
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetGlyphSVGBuffer(StbttFontInfo, int)} to avoid decoding/copying SVG bytes.
     */
    @Deprecated
    public int stbtt_GetGlyphSVG(StbttFontInfo info, int glyph, String[] svg) {
        return TrueTypeEngine.stbtt_GetGlyphSVG(info, glyph, svg);
    }

    public ByteBuffer stbtt_GetGlyphSVGBuffer(StbttFontInfo info, int glyph) {
        return TrueTypeEngine.stbtt_GetGlyphSVGBuffer(info, glyph);
    }

    public int stbtt_IsGlyphEmpty(StbttFontInfo info, int glyphIndex) {
        return TrueTypeEngine.stbtt_IsGlyphEmpty(info, glyphIndex);
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindMatchingFont(ByteBuffer, ByteBuffer, int, int)}
     * to pass UTF-8 bytes directly without constructing a Java String.
     */
    @Deprecated
    public int stbtt_FindMatchingFont(ByteBuffer fontdata, String name, int flags) {
        return TrueTypeEngine.stbtt_FindMatchingFont(fontdata, name, flags);
    }

    public int stbtt_FindMatchingFont(ByteBuffer fontdata, ByteBuffer nameUtf8, int nameLen, int flags) {
        return TrueTypeEngine.stbtt_FindMatchingFont(fontdata, nameUtf8, nameLen, flags);
    }

    /**
     * @deprecated Prefer {@link #stbtt_FindMatchingFont(ByteBuffer, ByteBuffer, int, int)}.
     */
    @Deprecated
    public int stbtt_FindMatchingFont(byte[] fontdata, byte[] nameUtf8, int nameLen, int flags) {
        return TrueTypeEngine.stbtt_FindMatchingFont(fontdata, nameUtf8, nameLen, flags);
    }

    public int stbtt_GetFontOffsetForIndex(ByteBuffer data, int index) {
        return TrueTypeEngine.stbtt_GetFontOffsetForIndex(data, index);
    }

    public int stbtt_GetNumberOfFonts(ByteBuffer data) {
        return TrueTypeEngine.stbtt_GetNumberOfFonts(data);
    }

    /**
     * @deprecated Prefer {@link #stbtt_GetFontNameStringBuffer(StbttFontInfo, AtomicInteger, int, int, int, int)}
     * for raw STB-like pointer/length semantics without decoding or copying.
     */
    @Deprecated
    public String stbtt_GetFontNameString(StbttFontInfo info, AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        return TrueTypeEngine.stbtt_GetFontNameString(info, length, platformID, encodingID, languageID, nameID);
    }

    public ByteBuffer stbtt_GetFontNameStringBuffer(StbttFontInfo info, AtomicInteger length, int platformID, int encodingID, int languageID, int nameID) {
        return TrueTypeEngine.stbtt_GetFontNameStringBuffer(info, length, platformID, encodingID, languageID, nameID);
    }

    public int stbtt_CompareUTF8toUTF16_bigendian(ByteBuffer s1, int len1, ByteBuffer s2, int len2) {
        return TrueTypeEngine.stbtt_CompareUTF8toUTF16_bigendian(s1, len1, s2, len2);
    }

    public int stbtt_BakeFontBitmap(ByteBuffer data, int offset, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                   int numChars, StbttBakedChar[] chardata) {
        TrueTypeLimits.checkFontData(data);
        checkBitmapRequest(pw, ph);
        return TrueTypeEngine.stbtt_BakeFontBitmap(data, offset, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata);
    }

    public int stbtt_BakeFontBitmap(StbttFontInfo info, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                   int numChars, StbttBakedChar[] chardata,
                                   AtomicInteger advanceWidth, AtomicInteger boxX0, AtomicInteger boxY0, AtomicInteger boxX1, AtomicInteger boxY1,
                                   StbttRasterWorkspace workspace) {
        checkBitmapRequest(pw, ph);
        return TrueTypeEngine.stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata,
                advanceWidth, boxX0, boxY0, boxX1, boxY1, workspace);
    }

    public int stbtt_BakeFontBitmap(StbttFontInfo info, float pixelHeight, ByteBuffer pixels, int pw, int ph, int firstChar,
                                   int numChars, StbttBakedChar[] chardata, StbttRasterWorkspace workspace) {
        checkBitmapRequest(pw, ph);
        return TrueTypeEngine.stbtt_BakeFontBitmap(info, pixelHeight, pixels, pw, ph, firstChar, numChars, chardata, workspace);
    }

    public void stbtt_GetBakedQuad(StbttBakedChar[] chardata, int pw, int ph, int charIndex, AtomicReference<Float> xpos, AtomicReference<Float> ypos,
                                  StbttAlignedQuad q, int openglFillRule) {
        TrueTypeEngine.stbtt_GetBakedQuad(chardata, pw, ph, charIndex, xpos, ypos, q, openglFillRule);
    }

    public int stbtt_PackBegin(StbttPackContext spc, ByteBuffer pixels, int width, int height, int strideInBytes, int padding) {
        return TrueTypeEngine.stbtt_PackBegin(spc, pixels, width, height, strideInBytes, padding, this);
    }

    public void stbtt_PackEnd(StbttPackContext spc) {
        TrueTypeEngine.stbtt_PackEnd(spc);
    }

    public int stbtt_PackFontRange(StbttPackContext spc, ByteBuffer fontdata, int fontIndex, float fontSize,
                                   int firstUnicodeCodepointInRange, int numCharsInRange, StbttPackedChar[] chardataForRange) {
        TrueTypeLimits.checkFontData(fontdata);
        return TrueTypeEngine.stbtt_PackFontRange(spc, fontdata, fontIndex, fontSize, firstUnicodeCodepointInRange, numCharsInRange, chardataForRange);
    }

    public int stbtt_PackFontRanges(StbttPackContext spc, ByteBuffer fontdata, int fontIndex, StbttPackRange[] ranges, int numRanges) {
        TrueTypeLimits.checkFontData(fontdata);
        return TrueTypeEngine.stbtt_PackFontRanges(spc, fontdata, fontIndex, ranges, numRanges);
    }

    public int stbtt_PackFontRangesRequiredRects(StbttPackRange[] ranges, int numRanges) {
        return TrueTypeEngine.stbtt_PackFontRangesRequiredRects(ranges, numRanges);
    }

    public int stbtt_ResetPackRects(StbrpRect[] rects, int numRects) {
        return TrueTypeEngine.stbtt_ResetPackRects(rects, numRects);
    }

    public int stbtt_ResetPackRect(StbrpRect rect, int id) {
        return TrueTypeEngine.stbtt_ResetPackRect(rect, id);
    }

    public int stbtt_ResetPackedChars(StbttPackedChar[] chars, int numChars) {
        return TrueTypeEngine.stbtt_ResetPackedChars(chars, numChars);
    }

    public int stbtt_ResetPackedChar(StbttPackedChar ch) {
        return TrueTypeEngine.stbtt_ResetPackedChar(ch);
    }

    public int stbtt_ResetPackedCharRanges(StbttPackRange[] ranges, int numRanges) {
        return TrueTypeEngine.stbtt_ResetPackedCharRanges(ranges, numRanges);
    }

    public int stbtt_ResetBakedChars(StbttBakedChar[] chars, int numChars) {
        return TrueTypeEngine.stbtt_ResetBakedChars(chars, numChars);
    }

    public int stbtt_ResetBakedChar(StbttBakedChar ch) {
        return TrueTypeEngine.stbtt_ResetBakedChar(ch);
    }

    public int stbtt_ResetKerningEntries(StbttKerningEntry[] entries, int numEntries) {
        return TrueTypeEngine.stbtt_ResetKerningEntries(entries, numEntries);
    }

    public int stbtt_ResetKerningEntry(StbttKerningEntry entry) {
        return TrueTypeEngine.stbtt_ResetKerningEntry(entry);
    }

    public int stbtt_ResetPackRange(StbttPackRange range) {
        return TrueTypeEngine.stbtt_ResetPackRange(range);
    }

    public int stbtt_ResetPackRanges(StbttPackRange[] ranges, int numRanges) {
        return TrueTypeEngine.stbtt_ResetPackRanges(ranges, numRanges);
    }

    public int stbtt_InitPackRange(StbttPackRange range, float fontSize, int firstUnicodeCodepointInRange,
                                   int numCharsInRange, StbttPackedChar[] chardataForRange) {
        return TrueTypeEngine.stbtt_InitPackRange(range, fontSize, firstUnicodeCodepointInRange, numCharsInRange, chardataForRange);
    }

    public int stbtt_InitPackRange(StbttPackRange range, float fontSize, int[] arrayOfUnicodeCodepoints,
                                   int numCharsInRange, StbttPackedChar[] chardataForRange) {
        return TrueTypeEngine.stbtt_InitPackRange(range, fontSize, arrayOfUnicodeCodepoints, numCharsInRange, chardataForRange);
    }

    public int stbtt_PackFontRangesWithRects(StbttPackContext spc, ByteBuffer fontdata, int fontIndex,
                                             StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        TrueTypeLimits.checkFontData(fontdata);
        return TrueTypeEngine.stbtt_PackFontRangesWithRects(spc, fontdata, fontIndex, ranges, numRanges, rects);
    }

    public int stbtt_PackFontRangesWithRects(StbttPackContext spc, ByteBuffer fontdata, int fontIndex,
                                             StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                             AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                             AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        TrueTypeLimits.checkFontData(fontdata);
        return TrueTypeEngine.stbtt_PackFontRangesWithRects(spc, fontdata, fontIndex, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public int stbtt_PackFontRangesWithRects(StbttPackContext spc, StbttFontInfo info,
                                             StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return TrueTypeEngine.stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects);
    }

    public int stbtt_PackFontRangesWithRects(StbttPackContext spc, StbttFontInfo info,
                                             StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                             AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                             AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_PackFontRangesWithRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public int stbtt_PackFontRangesGatherRects(StbttPackContext spc, StbttFontInfo info, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return TrueTypeEngine.stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects);
    }

    public int stbtt_PackFontRangesGatherRects(StbttPackContext spc, StbttFontInfo info,
                                               StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                               AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_PackFontRangesGatherRects(spc, info, ranges, numRanges, rects, x0, y0, x1, y1);
    }

    public void stbtt_PackFontRangesPackRects(StbttPackContext spc, StbrpRect[] rects, int numRects) {
        TrueTypeEngine.stbtt_PackFontRangesPackRects(spc, rects, numRects);
    }

    public int stbtt_PackFontRangesRenderIntoRects(StbttPackContext spc, StbttFontInfo info, StbttPackRange[] ranges, int numRanges, StbrpRect[] rects) {
        return TrueTypeEngine.stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects);
    }

    public int stbtt_PackFontRangesRenderIntoRects(StbttPackContext spc, StbttFontInfo info,
                                                   StbttPackRange[] ranges, int numRanges, StbrpRect[] rects,
                                                   AtomicInteger advanceWidth, AtomicInteger leftSideBearing,
                                                   AtomicInteger x0, AtomicInteger y0, AtomicInteger x1, AtomicInteger y1) {
        return TrueTypeEngine.stbtt_PackFontRangesRenderIntoRects(spc, info, ranges, numRanges, rects,
                advanceWidth, leftSideBearing, x0, y0, x1, y1);
    }

    public void stbtt_PackSetOversampling(StbttPackContext spc, int hOversample, int vOversample) {
        TrueTypeEngine.stbtt_PackSetOversampling(spc, hOversample, vOversample);
    }

    public void stbtt_PackSetSkipMissingCodepoints(StbttPackContext spc, int skip) {
        TrueTypeEngine.stbtt_PackSetSkipMissingCodepoints(spc, skip);
    }

    public void stbtt_PackSetRasterWorkspace(StbttPackContext spc, StbttRasterWorkspace workspace) {
        TrueTypeEngine.stbtt_PackSetRasterWorkspace(spc, workspace);
    }

    public void stbtt_PackSetPrefilterWorkspace(StbttPackContext spc, int[] prefilterWorkspace) {
        TrueTypeEngine.stbtt_PackSetPrefilterWorkspace(spc, prefilterWorkspace);
    }

    public void stbtt_GetPackedQuad(StbttPackedChar[] chardata, int pw, int ph, int charIndex, AtomicReference<Float> xpos, AtomicReference<Float> ypos,
                                   StbttAlignedQuad q, int alignToInteger) {
        TrueTypeEngine.stbtt_GetPackedQuad(chardata, pw, ph, charIndex, xpos, ypos, q, alignToInteger);
    }

    public void stbtt_GetScaledFontVMetrics(ByteBuffer fontdata, int index, float size, AtomicReference<Float> ascent, AtomicReference<Float> descent, AtomicReference<Float> lineGap) {
        TrueTypeEngine.stbtt_GetScaledFontVMetrics(fontdata, index, size, ascent, descent, lineGap);
    }

    public void stbtt_Rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                                float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff, int invert) {
        if (result != null) {
            checkBitmapRequest(result.width, result.height);
        }
        checkVertices(vertices, numVerts);
        TrueTypeEngine.stbtt_Rasterize(result, flatnessInPixels, vertices, numVerts, scaleX, scaleY, shiftX, shiftY, xOff, yOff, invert);
    }

    public void stbtt_Rasterize(GlyphBitmap result, float flatnessInPixels, GlyphVertex[] vertices, int numVerts,
                                float scaleX, float scaleY, float shiftX, float shiftY, int xOff, int yOff,
                                int invert, StbttRasterWorkspace workspace) {
        if (result != null) {
            checkBitmapRequest(result.width, result.height);
        }
        checkVertices(vertices, numVerts);
        TrueTypeEngine.stbtt_Rasterize(result, flatnessInPixels, vertices, numVerts, scaleX, scaleY, shiftX, shiftY,
                xOff, yOff, invert, workspace);
    }

}
