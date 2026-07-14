package org.ngengine.stbttf;

import java.nio.ByteBuffer;

public class StbttPackContext {
    public ByteBuffer pixels;
    public int width;
    public int height;
    public int strideInBytes;
    public int padding;
    public int h_oversample = 1;
    public int v_oversample = 1;
    public int skip_missing;
    public StbttRasterWorkspace rasterWorkspace;
    public int[] prefilterWorkspace;

    private int packX;
    private int packY;
    private int lineMaxY;
    private int packWidth = -1;
    private int packHeight = -1;

    public void resetPacking() {
        this.packX = 0;
        this.packY = 0;
        this.lineMaxY = 0;
    }

    public void setPackingBounds(int width, int height) {
        this.packWidth = Math.max(0, width);
        this.packHeight = Math.max(0, height);
        if (this.width <= 0) {
            this.width = this.packWidth;
        }
        if (this.height <= 0) {
            this.height = this.packHeight;
        }
        resetPacking();
    }

    public void clearPackingBounds() {
        this.packWidth = -1;
        this.packHeight = -1;
        this.width = 0;
        this.height = 0;
        resetPacking();
    }

    /**
     * Extremely simple single-line shelf packer used for parity-facing Java port.
     */
    public void packRectangles(StbrpRect[] rects) {
        packRectangles(rects, rects == null ? 0 : rects.length);
    }

    public void packRectangles(StbrpRect[] rects, int numRects) {
        if (rects == null || numRects <= 0) {
            return;
        }
        int count = Math.min(numRects, rects.length);
        if (count <= 0) {
            return;
        }
        if (packWidth < 0 || packHeight < 0) {
            markUnpacked(rects, 0, count);
            return;
        }
        int limitWidth = packWidth;
        int limitHeight = packHeight;
        for (int i = 0; i < count; i++) {
            StbrpRect r = rects[i];
            if (r == null) {
                continue;
            }
            if (r.w <= 0 || r.h <= 0) {
                if (r.w < 0) {
                    r.w = 0;
                }
                if (r.h < 0) {
                    r.h = 0;
                }
                r.was_packed = 1;
                r.x = r.y = 0;
                continue;
            }

            if (r.w > limitWidth || r.h > limitHeight) {
                r.was_packed = 0;
                r.x = 0;
                r.y = 0;
                markUnpacked(rects, i + 1, count);
                break;
            }

            if ((long) packX + r.w > limitWidth) {
                packX = 0;
                packY = lineMaxY;
            }

            if ((long) packY + r.h > limitHeight) {
                r.was_packed = 0;
                r.x = 0;
                r.y = 0;
                markUnpacked(rects, i + 1, count);
                break;
            }

            r.x = packX;
            r.y = packY;
            r.was_packed = 1;

            long nextPackX = (long) packX + r.w;
            if (nextPackX > Integer.MAX_VALUE) {
                r.was_packed = 0;
                r.x = 0;
                r.y = 0;
                continue;
            }
            packX = (int) nextPackX;
            long nextLineMaxY = (long) packY + r.h;
            if (nextLineMaxY > lineMaxY) {
                lineMaxY = nextLineMaxY > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) nextLineMaxY;
            }
        }
    }

    private static void markUnpacked(StbrpRect[] rects, int start, int end) {
        for (int i = Math.max(0, start); i < end; i++) {
            StbrpRect r = rects[i];
            if (r != null) {
                r.was_packed = 0;
                r.x = 0;
                r.y = 0;
            }
        }
    }
}
