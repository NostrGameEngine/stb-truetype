#include <stdio.h>
#include <stdlib.h>
#include <stdint.h>
#include <string.h>
#define STB_TRUETYPE_IMPLEMENTATION
#include "../../stb/stb_truetype.h"

static int load_file(const char* path, unsigned char** out_data, int* out_size) {
    FILE* fp = fopen(path, "rb");
    if (!fp) return 0;
    fseek(fp, 0, SEEK_END);
    long size = ftell(fp);
    fseek(fp, 0, SEEK_SET);
    unsigned char* data = (unsigned char*)malloc((size_t)size);
    if (!data) { fclose(fp); return 0; }
    if (fread(data, 1, (size_t)size, fp) != (size_t)size) {
        free(data);
        fclose(fp);
        return 0;
    }
    fclose(fp);
    *out_data = data;
    *out_size = (int)size;
    return 1;
}

int main(int argc, char** argv) {
    if (argc != 2) {
        fprintf(stderr, "Usage: %s <font.ttf>\n", argv[0]);
        return 2;
    }

    unsigned char* data = NULL;
    int len = 0;
    if (!load_file(argv[1], &data, &len)) {
        fprintf(stderr, "Failed to read font: %s\n", argv[1]);
        return 3;
    }

    stbtt_fontinfo font;
    if (!stbtt_InitFont(&font, data, 0)) {
        fprintf(stderr, "Failed to init font\n");
        free(data);
        return 4;
    }

    int ascent, descent, lineGap;
    stbtt_GetFontVMetrics(&font, &ascent, &descent, &lineGap);

    int cps[] = {'A', 'V', 0x20};
    int n = sizeof(cps)/sizeof(cps[0]);

    printf("{\"fontAscent\": %d, \"fontDescent\": %d, \"lineGap\": %d, ", ascent, descent, lineGap);
    printf("\"glyphInfo\": {");
    for (int i = 0; i < n; i++) {
        int cp = cps[i];
        int g = stbtt_FindGlyphIndex(&font, cp);
        int adv = 0, lsb = 0;
        stbtt_GetCodepointHMetrics(&font, cp, &adv, &lsb);
        int x0, y0, x1, y1;
        stbtt_GetCodepointBitmapBox(&font, cp, 0.015f, 0.015f, &x0, &y0, &x1, &y1);
        int w = 0, h = 0, xo = 0, yo = 0;
        unsigned char* bmp = NULL;
        if (x1 > x0 && y1 > y0) {
            bmp = stbtt_GetCodepointBitmap(&font, 0.015f, 0.015f, cp, &w, &h, &xo, &yo);
        }

        printf("\"U+%X\": {", cp);
        printf("\"glyph\": %d, ", g);
        printf("\"adv\": %d, \"lsb\": %d, ", adv, lsb);
        printf("\"box\": {\"x0\": %d, \"y0\": %d, \"x1\": %d, \"y1\": %d}, ", x0, y0, x1, y1);
        printf("\"bitmap\": {\"w\": %d, \"h\": %d, \"xoff\": %d, \"yoff\": %d, ", w, h, xo, yo);
        printf("\"pixels\": [");
        for (int p = 0; p < w * h; p++) {
            if (p) printf(",");
            printf("%u", (unsigned)bmp[p]);
        }
        printf("]}}" );
        if (bmp) {
            stbtt_FreeBitmap(bmp, NULL);
        }

        if (i + 1 < n) {
            printf(", ");
        }
    }
    printf("}}\n");

    free(data);
    return 0;
}
