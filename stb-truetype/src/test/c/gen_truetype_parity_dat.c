#include <errno.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define STB_TRUETYPE_IMPLEMENTATION
#include "stb_truetype.h"

static int load_file(const char *path, unsigned char **out_data, int *out_size) {
    FILE *fp = fopen(path, "rb");
    long size;
    unsigned char *data;
    if (!fp) return 0;
    if (fseek(fp, 0, SEEK_END) != 0) {
        fclose(fp);
        return 0;
    }
    size = ftell(fp);
    if (size < 0 || size > INT32_MAX) {
        fclose(fp);
        return 0;
    }
    if (fseek(fp, 0, SEEK_SET) != 0) {
        fclose(fp);
        return 0;
    }
    data = (unsigned char *) malloc((size_t) size);
    if (!data) {
        fclose(fp);
        return 0;
    }
    if (fread(data, 1, (size_t) size, fp) != (size_t) size) {
        free(data);
        fclose(fp);
        return 0;
    }
    fclose(fp);
    *out_data = data;
    *out_size = (int) size;
    return 1;
}

static void write_u8(FILE *fp, uint8_t v) {
    fputc((int) v, fp);
}

static void write_i32(FILE *fp, int32_t v) {
    uint32_t u = (uint32_t) v;
    fputc((int) ((u >> 24) & 255), fp);
    fputc((int) ((u >> 16) & 255), fp);
    fputc((int) ((u >> 8) & 255), fp);
    fputc((int) (u & 255), fp);
}

static void write_u32(FILE *fp, uint32_t v) {
    fputc((int) ((v >> 24) & 255), fp);
    fputc((int) ((v >> 16) & 255), fp);
    fputc((int) ((v >> 8) & 255), fp);
    fputc((int) (v & 255), fp);
}

static void write_f32(FILE *fp, float v) {
    uint32_t bits;
    memcpy(&bits, &v, sizeof(bits));
    write_u32(fp, bits);
}

static void write_bytes(FILE *fp, const unsigned char *data, int len) {
    write_i32(fp, len);
    if (len > 0) {
        fwrite(data, 1, (size_t) len, fp);
    }
}

static void write_bitmap(FILE *fp, unsigned char *pixels, int w, int h, int xoff, int yoff) {
    int len = (w <= 0 || h <= 0) ? 0 : w * h;
    write_i32(fp, w);
    write_i32(fp, h);
    write_i32(fp, xoff);
    write_i32(fp, yoff);
    write_bytes(fp, pixels, len);
}

static void write_bitmap_zero_pixels(FILE *fp, int w, int h, int xoff, int yoff) {
    int len = (w <= 0 || h <= 0) ? 0 : w * h;
    write_i32(fp, w);
    write_i32(fp, h);
    write_i32(fp, xoff);
    write_i32(fp, yoff);
    write_i32(fp, len);
    for (int i = 0; i < len; i++) {
        write_u8(fp, 0);
    }
}

static void write_vertex(FILE *fp, const stbtt_vertex *v) {
    write_i32(fp, (int32_t) v->type);
    write_i32(fp, (int32_t) v->x);
    write_i32(fp, (int32_t) v->y);
    write_i32(fp, (int32_t) v->cx);
    write_i32(fp, (int32_t) v->cy);
    write_i32(fp, (int32_t) v->cx1);
    write_i32(fp, (int32_t) v->cy1);
}

static void write_bakedchar(FILE *fp, const stbtt_bakedchar *c) {
    write_i32(fp, (int32_t) c->x0);
    write_i32(fp, (int32_t) c->y0);
    write_i32(fp, (int32_t) c->x1);
    write_i32(fp, (int32_t) c->y1);
    write_f32(fp, c->xoff);
    write_f32(fp, c->yoff);
    write_f32(fp, c->xadvance);
}

static void write_packedchar(FILE *fp, const stbtt_packedchar *c) {
    write_i32(fp, (int32_t) c->x0);
    write_i32(fp, (int32_t) c->y0);
    write_i32(fp, (int32_t) c->x1);
    write_i32(fp, (int32_t) c->y1);
    write_f32(fp, c->xoff);
    write_f32(fp, c->yoff);
    write_f32(fp, c->xoff2);
    write_f32(fp, c->yoff2);
    write_f32(fp, c->xadvance);
}

static void write_quad(FILE *fp, const stbtt_aligned_quad *q) {
    write_f32(fp, q->x0);
    write_f32(fp, q->y0);
    write_f32(fp, q->x1);
    write_f32(fp, q->y1);
    write_f32(fp, q->s0);
    write_f32(fp, q->t0);
    write_f32(fp, q->s1);
    write_f32(fp, q->t1);
}

int main(int argc, char **argv) {
    unsigned char *data = NULL;
    int len = 0;
    FILE *out;
    stbtt_fontinfo font;
    int ascent = 0, descent = 0, line_gap = 0;
    int os2_ascent = 0, os2_descent = 0, os2_gap = 0;
    int x0 = 0, y0 = 0, x1 = 0, y1 = 0;
    int cps[] = {32, 65, 86, 97, 233, 8364};
    int i;

    if (argc != 3) {
        fprintf(stderr, "Usage: %s <font.ttf> <out.dat>\n", argv[0]);
        return 2;
    }
    if (!load_file(argv[1], &data, &len)) {
        fprintf(stderr, "Failed to read font: %s\n", argv[1]);
        return 3;
    }
    out = fopen(argv[2], "wb");
    if (!out) {
        fprintf(stderr, "Failed to open output: %s (%s)\n", argv[2], strerror(errno));
        free(data);
        return 4;
    }
    if (!stbtt_InitFont(&font, data, stbtt_GetFontOffsetForIndex(data, 0))) {
        fprintf(stderr, "Failed to init font\n");
        fclose(out);
        free(data);
        return 5;
    }

    fwrite("STBTPAR1", 1, 8, out);
    write_i32(out, 2);
    write_i32(out, stbtt_GetNumberOfFonts(data));
    write_i32(out, stbtt_GetFontOffsetForIndex(data, 0));
    write_bytes(out, data, len);

    stbtt_GetFontVMetrics(&font, &ascent, &descent, &line_gap);
    write_i32(out, ascent);
    write_i32(out, descent);
    write_i32(out, line_gap);
    write_i32(out, stbtt_GetFontVMetricsOS2(&font, &os2_ascent, &os2_descent, &os2_gap));
    write_i32(out, os2_ascent);
    write_i32(out, os2_descent);
    write_i32(out, os2_gap);
    stbtt_GetFontBoundingBox(&font, &x0, &y0, &x1, &y1);
    write_i32(out, x0);
    write_i32(out, y0);
    write_i32(out, x1);
    write_i32(out, y1);
    write_f32(out, stbtt_ScaleForPixelHeight(&font, 24.0f));
    write_f32(out, stbtt_ScaleForMappingEmToPixels(&font, 64.0f));
    write_i32(out, stbtt_GetKerningTableLength(&font));
    write_i32(out, stbtt_GetCodepointKernAdvance(&font, 'A', 'V'));
    write_i32(out, stbtt_GetCodepointKernAdvance(&font, 'V', 'A'));

    {
        int name_len = 0;
        const char *name = stbtt_GetFontNameString(&font, &name_len, 3, 1, 0x0409, 1);
        write_bytes(out, (const unsigned char *) name, name ? name_len : 0);
    }

    {
        const char utf8_ok[] = "DejaVu Sans";
        const unsigned char utf16_ok[] = {
            0, 'D', 0, 'e', 0, 'j', 0, 'a', 0, 'V', 0, 'u', 0, ' ', 0, 'S', 0, 'a', 0, 'n', 0, 's'
        };
        const char utf8_no[] = "DejaVu Serif";
        const unsigned char utf16_no[] = {
            0, 'D', 0, 'e', 0, 'j', 0, 'a', 0, 'V', 0, 'u', 0, ' ', 0, 'S', 0, 'a', 0, 'n', 0, 's'
        };
        const char *svg = NULL;
        int svg_len = 0;
        write_i32(out, stbtt_FindMatchingFont(data, "DejaVu Sans", STBTT_MACSTYLE_DONTCARE));
        write_i32(out, stbtt_FindMatchingFont(data, "Definitely Missing Font", STBTT_MACSTYLE_DONTCARE));
        write_i32(out, stbtt_CompareUTF8toUTF16_bigendian(utf8_ok, (int) strlen(utf8_ok), (const char *) utf16_ok, (int) sizeof(utf16_ok)));
        write_i32(out, stbtt_CompareUTF8toUTF16_bigendian(utf8_no, (int) strlen(utf8_no), (const char *) utf16_no, (int) sizeof(utf16_no)));
        if (stbtt__find_table(data, font.fontstart, "SVG ")) {
            svg_len = stbtt_GetCodepointSVG(&font, 'A', &svg);
            write_i32(out, svg_len);
            svg_len = stbtt_GetGlyphSVG(&font, stbtt_FindGlyphIndex(&font, 'A'), &svg);
            write_i32(out, svg_len);
        } else {
            write_i32(out, 0);
            write_i32(out, 0);
        }
    }

    {
        int kern_len = stbtt_GetKerningTableLength(&font);
        stbtt_kerningentry *table = NULL;
        int got = 0;
        write_i32(out, kern_len);
        if (kern_len > 0) {
            table = (stbtt_kerningentry *) calloc((size_t) kern_len, sizeof(*table));
            if (!table) {
                fclose(out);
                free(data);
                return 7;
            }
            got = stbtt_GetKerningTable(&font, table, kern_len);
        }
        write_i32(out, got);
        for (int k = 0; k < got; k++) {
            write_i32(out, table[k].glyph1);
            write_i32(out, table[k].glyph2);
            write_i32(out, table[k].advance);
        }
        free(table);
    }

    {
        const int bake_first = 32;
        const int bake_count = 96;
        const int bake_w = 256;
        const int bake_h = 256;
        unsigned char *pixels = (unsigned char *) calloc((size_t) bake_w * (size_t) bake_h, 1);
        stbtt_bakedchar *chars = (stbtt_bakedchar *) calloc((size_t) bake_count, sizeof(*chars));
        int bake_result;
        float xpos = 10.25f;
        float ypos = 20.75f;
        stbtt_aligned_quad q;
        if (!pixels || !chars) {
            free(pixels);
            free(chars);
            fclose(out);
            free(data);
            return 8;
        }
        bake_result = stbtt_BakeFontBitmap(data, stbtt_GetFontOffsetForIndex(data, 0), 24.0f,
                                           pixels, bake_w, bake_h, bake_first, bake_count, chars);
        write_i32(out, bake_result);
        write_i32(out, bake_w);
        write_i32(out, bake_h);
        write_i32(out, bake_first);
        write_i32(out, bake_count);
        write_bytes(out, pixels, bake_w * bake_h);
        for (int c = 0; c < bake_count; c++) {
            write_bakedchar(out, &chars[c]);
        }
        stbtt_GetBakedQuad(chars, bake_w, bake_h, 'A' - bake_first, &xpos, &ypos, &q, 1);
        write_quad(out, &q);
        write_f32(out, xpos);
        write_f32(out, ypos);
        free(chars);
        free(pixels);
    }

    {
        const int pack_first = 'A';
        const int pack_count = 4;
        const int pack_w = 128;
        const int pack_h = 128;
        unsigned char *pixels = (unsigned char *) calloc((size_t) pack_w * (size_t) pack_h, 1);
        stbtt_packedchar *chars = (stbtt_packedchar *) calloc((size_t) pack_count, sizeof(*chars));
        stbtt_pack_context pc;
        int begin_result;
        int pack_result = 0;
        float xpos = 3.5f;
        float ypos = 7.25f;
        stbtt_aligned_quad q;
        if (!pixels || !chars) {
            free(pixels);
            free(chars);
            fclose(out);
            free(data);
            return 10;
        }
        begin_result = stbtt_PackBegin(&pc, pixels, pack_w, pack_h, pack_w, 1, NULL);
        if (begin_result) {
            pack_result = stbtt_PackFontRange(&pc, data, 0, 24.0f,
                                              pack_first, pack_count, chars);
            stbtt_PackEnd(&pc);
        }
        write_i32(out, begin_result);
        write_i32(out, pack_result);
        write_i32(out, pack_w);
        write_i32(out, pack_h);
        write_i32(out, pack_first);
        write_i32(out, pack_count);
        write_bytes(out, pixels, pack_w * pack_h);
        for (int c = 0; c < pack_count; c++) {
            write_packedchar(out, &chars[c]);
        }
        stbtt_GetPackedQuad(chars, pack_w, pack_h, 0, &xpos, &ypos, &q, 1);
        write_quad(out, &q);
        write_f32(out, xpos);
        write_f32(out, ypos);
        free(chars);
        free(pixels);
    }

    {
        int glyph = stbtt_FindGlyphIndex(&font, 'A');
        int sdf_w = 0, sdf_h = 0, sdf_xo = 0, sdf_yo = 0;
        unsigned char *sdf = stbtt_GetCodepointSDF(&font, 0.05f, 'A', 3, 180, 36.0f, &sdf_w, &sdf_h, &sdf_xo, &sdf_yo);
        write_bitmap(out, sdf, sdf_w, sdf_h, sdf_xo, sdf_yo);
        if (sdf) stbtt_FreeSDF(sdf, NULL);
        sdf_w = sdf_h = sdf_xo = sdf_yo = 0;
        sdf = stbtt_GetGlyphSDF(&font, 0.05f, glyph, 3, 180, 36.0f, &sdf_w, &sdf_h, &sdf_xo, &sdf_yo);
        write_bitmap(out, sdf, sdf_w, sdf_h, sdf_xo, sdf_yo);
        if (sdf) stbtt_FreeSDF(sdf, NULL);
    }

    {
        int cp = 'A';
        int bx0 = 0, by0 = 0, bx1 = 0, by1 = 0;
        int h_over = 3, v_over = 2;
        float sub_x = 0.0f, sub_y = 0.0f;
        unsigned char *pref = NULL;
        stbtt_GetCodepointBitmapBoxSubpixel(&font, cp, 0.015f, 0.015f, 0.35f, 0.2f, &bx0, &by0, &bx1, &by1);
        int pref_w = bx1 - bx0 + h_over - 1;
        int pref_h = by1 - by0 + v_over - 1;
        if (pref_w > 0 && pref_h > 0) {
            pref = (unsigned char *) calloc((size_t) pref_w * (size_t) pref_h, 1);
            if (!pref) {
                fclose(out);
                free(data);
                return 9;
            }
            stbtt_MakeCodepointBitmapSubpixelPrefilter(&font, pref, pref_w, pref_h, pref_w,
                                                       0.015f, 0.015f, 0.35f, 0.2f,
                                                       h_over, v_over, &sub_x, &sub_y, cp);
        }
        write_f32(out, sub_x);
        write_f32(out, sub_y);
        write_bitmap(out, pref, pref_w, pref_h, bx0, by0);
        free(pref);
    }

    write_i32(out, (int32_t) (sizeof(cps) / sizeof(cps[0])));
    for (i = 0; i < (int) (sizeof(cps) / sizeof(cps[0])); i++) {
        int cp = cps[i];
        int glyph = stbtt_FindGlyphIndex(&font, cp);
        int adv = 0, lsb = 0;
        int gx0 = 0, gy0 = 0, gx1 = 0, gy1 = 0;
        int bx0 = 0, by0 = 0, bx1 = 0, by1 = 0;
        int bsx0 = 0, bsy0 = 0, bsx1 = 0, bsy1 = 0;
        int w = 0, h = 0, xo = 0, yo = 0;
        int glyph_empty;
        unsigned char *bmp = NULL;
        unsigned char *make = NULL;
        stbtt_vertex *verts = NULL;
        int num_verts = 0;

        write_i32(out, cp);
        write_i32(out, glyph);
        glyph_empty = stbtt_IsGlyphEmpty(&font, glyph);
        write_i32(out, glyph_empty);
        stbtt_GetCodepointHMetrics(&font, cp, &adv, &lsb);
        write_i32(out, adv);
        write_i32(out, lsb);
        write_i32(out, stbtt_GetCodepointBox(&font, cp, &gx0, &gy0, &gx1, &gy1));
        write_i32(out, gx0);
        write_i32(out, gy0);
        write_i32(out, gx1);
        write_i32(out, gy1);
        stbtt_GetCodepointBitmapBox(&font, cp, 0.015f, 0.015f, &bx0, &by0, &bx1, &by1);
        write_i32(out, bx0);
        write_i32(out, by0);
        write_i32(out, bx1);
        write_i32(out, by1);
        stbtt_GetCodepointBitmapBoxSubpixel(&font, cp, 0.015f, 0.015f, 0.35f, 0.2f, &bsx0, &bsy0, &bsx1, &bsy1);
        write_i32(out, bsx0);
        write_i32(out, bsy0);
        write_i32(out, bsx1);
        write_i32(out, bsy1);

        bmp = stbtt_GetCodepointBitmap(&font, 0.015f, 0.015f, cp, &w, &h, &xo, &yo);
        if (glyph_empty) write_bitmap_zero_pixels(out, w, h, xo, yo);
        else write_bitmap(out, bmp, w, h, xo, yo);
        if (bmp) stbtt_FreeBitmap(bmp, NULL);

        if (w > 0 && h > 0) {
            make = (unsigned char *) calloc((size_t) w * (size_t) h, 1);
            if (!make) {
                fclose(out);
                free(data);
                return 6;
            }
            stbtt_MakeCodepointBitmap(&font, make, w, h, w, 0.015f, 0.015f, cp);
            write_bitmap(out, make, w, h, xo, yo);
            free(make);
        } else {
            write_bitmap(out, NULL, 0, 0, 0, 0);
        }

        w = h = xo = yo = 0;
        bmp = stbtt_GetCodepointBitmapSubpixel(&font, 0.015f, 0.015f, 0.35f, 0.2f, cp, &w, &h, &xo, &yo);
        if (glyph_empty) write_bitmap_zero_pixels(out, w, h, xo, yo);
        else write_bitmap(out, bmp, w, h, xo, yo);
        if (bmp) stbtt_FreeBitmap(bmp, NULL);

        num_verts = stbtt_GetCodepointShape(&font, cp, &verts);
        write_i32(out, num_verts);
        for (int v = 0; v < num_verts; v++) {
            write_vertex(out, &verts[v]);
        }
        if (verts) stbtt_FreeShape(&font, verts);
    }

    fclose(out);
    free(data);
    return 0;
}
