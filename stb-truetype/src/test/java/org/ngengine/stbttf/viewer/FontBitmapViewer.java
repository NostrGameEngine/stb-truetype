package org.ngengine.stbttf.viewer;

import org.ngengine.stbttf.GlyphBitmap;
import org.ngengine.stbttf.FontMetrics;
import org.ngengine.stbttf.GlyphMetrics;
import org.ngengine.stbttf.StbFont;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class FontBitmapViewer {
    private final JFrame frame = new JFrame("STB TrueType bitmap viewer");
    private final AtlasPanel atlasPanel = new AtlasPanel();
    private final JLabel status = new JLabel("Drop a .ttf, .otf, or .ttc file here");
    private final JSpinner sizeSpinner = new JSpinner(new SpinnerNumberModel(32, 6, 256, 1));
    private final JComboBox<RangePreset> rangeCombo = new JComboBox<>(RangePreset.values());

    private File currentFile;
    private StbFont currentFont;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FontBitmapViewer viewer = new FontBitmapViewer();
            viewer.show();
            if (args.length > 0) {
                viewer.loadFont(new File(args[0]));
            }
        });
    }

    private FontBitmapViewer() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.setMinimumSize(new Dimension(900, 650));

        JButton open = new JButton("Open font");
        open.addActionListener(this::chooseFont);
        sizeSpinner.addChangeListener(e -> rerender());
        rangeCombo.addActionListener(e -> rerender());

        JPanel controls = new JPanel();
        controls.add(open);
        controls.add(new JLabel("Size"));
        controls.add(sizeSpinner);
        controls.add(new JLabel("Range"));
        controls.add(rangeCombo);

        atlasPanel.setTransferHandler(new FontDropHandler());
        JScrollPane scroll = new JScrollPane(atlasPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        frame.add(controls, BorderLayout.NORTH);
        frame.add(scroll, BorderLayout.CENTER);
        frame.add(status, BorderLayout.SOUTH);
    }

    private void show() {
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void chooseFont(ActionEvent event) {
        JFileChooser chooser = new JFileChooser(currentFile == null ? new File(".") : currentFile.getParentFile());
        chooser.setFileFilter(new FileNameExtensionFilter("Font files (.ttf, .otf, .ttc)", "ttf", "otf", "ttc"));
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            loadFont(chooser.getSelectedFile());
        }
    }

    private void loadFont(File file) {
        try {
            ByteBuffer bytes = ByteBuffer.wrap(Files.readAllBytes(file.toPath()));
            StbFont font = new StbFont(ByteBuffer::allocate);
            int offset = font.getFontOffsetForIndex(bytes.duplicate(), 0);
            if (offset < 0) {
                throw new IOException("No font at index 0");
            }
            if (font.init(bytes.duplicate(), offset) == 0) {
                throw new IOException("Font initialization failed");
            }
            currentFile = file;
            currentFont = font;
            rerender();
        } catch (Exception ex) {
            currentFile = null;
            currentFont = null;
            atlasPanel.setAtlas(null, "Drop a .ttf, .otf, or .ttc file here");
            status.setText("Failed to load font: " + ex.getMessage());
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Font load failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rerender() {
        if (currentFont == null) {
            return;
        }
        int pixelSize = ((Number) sizeSpinner.getValue()).intValue();
        RangePreset preset = (RangePreset) rangeCombo.getSelectedItem();
        if (preset == null) {
            preset = RangePreset.ASCII;
        }
        try {
            Atlas atlas = renderAtlas(currentFont, preset.codepoints(), pixelSize);
            atlasPanel.setAtlas(atlas.image, "Drop another font here");
            status.setText(currentFile.getName() + " | " + pixelSize + " px | " + preset.label + " | " + atlas.rendered + "/" + atlas.requested + " glyphs rendered");
        } catch (Exception ex) {
            status.setText("Render failed: " + ex.getMessage());
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Render failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static Atlas renderAtlas(StbFont font, int[] codepoints, int pixelSize) {
        float scale = font.scaleForPixelHeight(pixelSize);
        FontMetrics metrics = font.getFontVMetrics();
        int baseline = Math.max(8, (int) Math.ceil(metrics.ascent() * scale));
        int lineHeight = Math.max(pixelSize + 10, (int) Math.ceil((metrics.ascent() - metrics.descent() + metrics.lineGap()) * scale) + 10);

        List<GlyphImage> glyphs = new ArrayList<>(codepoints.length);
        int maxAdvance = 1;
        int maxLeft = 0;
        int maxRight = 0;
        int maxTop = 0;
        int maxBottom = 0;
        int rendered = 0;

        for (int codepoint : codepoints) {
            GlyphBitmap bitmap = font.getCodepointBitmap(codepoint, scale, scale);
            GlyphMetrics horizontal = font.getCodepointHMetrics(codepoint);

            int advancePx = Math.max(1, (int) Math.ceil(horizontal.advanceWidth() * scale));
            maxAdvance = Math.max(maxAdvance, advancePx);
            maxLeft = Math.max(maxLeft, Math.max(0, -bitmap.getXOffset()));
            maxRight = Math.max(maxRight, Math.max(0, bitmap.getXOffset() + Math.max(0, bitmap.getWidth())));
            maxTop = Math.max(maxTop, Math.max(0, -bitmap.getYOffset()));
            maxBottom = Math.max(maxBottom, Math.max(0, bitmap.getYOffset() + Math.max(0, bitmap.getHeight())));
            if (!bitmap.isEmpty()) {
                rendered++;
            }
            glyphs.add(new GlyphImage(codepoint, bitmap, bitmap.getXOffset(), bitmap.getYOffset(), advancePx));
        }

        int columns = chooseColumns(codepoints.length);
        int labelHeight = 16;
        int cellWidth = Math.max(maxAdvance, maxLeft + maxRight) + 24;
        int cellHeight = Math.max(lineHeight, maxTop + maxBottom) + labelHeight + 18;
        int rows = (glyphs.size() + columns - 1) / columns;
        int width = Math.max(640, columns * cellWidth + 1);
        int height = Math.max(360, rows * cellHeight + 1);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(247, 244, 236));
        g.fillRect(0, 0, width, height);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));

        Stroke thin = new BasicStroke(1f);
        Stroke baselineStroke = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0f, new float[]{3f, 3f}, 0f);
        for (int i = 0; i < glyphs.size(); i++) {
            int col = i % columns;
            int row = i / columns;
            int cellX = col * cellWidth;
            int cellY = row * cellHeight;
            int originX = cellX + 12 + maxLeft;
            int originY = cellY + 9 + baseline;
            GlyphImage glyph = glyphs.get(i);

            g.setStroke(thin);
            g.setColor(new Color(210, 203, 190));
            g.drawRect(cellX, cellY, cellWidth, cellHeight);
            g.setStroke(baselineStroke);
            g.setColor(new Color(212, 94, 74, 170));
            g.drawLine(cellX + 5, originY, cellX + cellWidth - 6, originY);
            g.setStroke(thin);
            g.setColor(new Color(76, 89, 102, 130));
            g.drawLine(originX, cellY + 5, originX, cellY + cellHeight - labelHeight - 5);

            drawGlyph(g, glyph, originX + glyph.xoff, originY + glyph.yoff);

            g.setColor(new Color(42, 44, 48));
            g.drawString(labelFor(glyph.codepoint), cellX + 7, cellY + cellHeight - 6);
            g.setColor(new Color(80, 92, 102));
            g.drawString("adv " + glyph.advancePx, cellX + cellWidth - 50, cellY + cellHeight - 6);
        }
        g.dispose();
        return new Atlas(image, codepoints.length, rendered);
    }

    private static void drawGlyph(Graphics2D g, GlyphImage glyph, int x, int y) {
        GlyphBitmap bitmap = glyph.bitmap;
        if (bitmap == null || bitmap.isEmpty()) {
            return;
        }
        ByteBuffer data = bitmap.getData();
        int stride = Math.max(bitmap.getWidth(), bitmap.getStride());
        BufferedImage img = new BufferedImage(bitmap.getWidth(), bitmap.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < bitmap.getHeight(); py++) {
            int row = py * stride;
            for (int px = 0; px < bitmap.getWidth(); px++) {
                int alpha = data.get(row + px) & 0xff;
                img.setRGB(px, py, (alpha << 24) | 0x111111);
            }
        }
        g.drawImage(img, x, y, null);
    }

    private static int chooseColumns(int count) {
        if (count <= 16) {
            return 4;
        }
        if (count <= 64) {
            return 8;
        }
        return 12;
    }

    private static String labelFor(int codepoint) {
        if (codepoint == ' ') {
            return "U+0020 space";
        }
        String hex = String.format("U+%04X", codepoint);
        if (!Character.isISOControl(codepoint) && Character.isValidCodePoint(codepoint)) {
            return hex + " " + new String(Character.toChars(codepoint));
        }
        return hex;
    }

    private enum RangePreset {
        ASCII("ASCII 32-126", range(32, 126)),
        DIGITS_UPPER_LOWER("0-9 A-Z a-z", concat(range('0', '9'), range('A', 'Z'), range('a', 'z'))),
        LATIN_1("Latin-1 32-255", range(32, 255));

        private final String label;
        private final int[] codepoints;

        RangePreset(String label, int[] codepoints) {
            this.label = label;
            this.codepoints = codepoints;
        }

        int[] codepoints() {
            return codepoints;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static int[] range(int first, int last) {
        int[] result = new int[last - first + 1];
        for (int i = 0; i < result.length; i++) {
            result[i] = first + i;
        }
        return result;
    }

    private static int[] concat(int[]... arrays) {
        int total = 0;
        for (int[] array : arrays) {
            total += array.length;
        }
        int[] result = new int[total];
        int at = 0;
        for (int[] array : arrays) {
            System.arraycopy(array, 0, result, at, array.length);
            at += array.length;
        }
        return result;
    }

    private final class FontDropHandler extends TransferHandler {
        @Override
        public boolean canImport(TransferSupport support) {
            return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
        }

        @Override
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) {
                return false;
            }
            try {
                Transferable transferable = support.getTransferable();
                Object data = transferable.getTransferData(DataFlavor.javaFileListFlavor);
                if (data instanceof List<?>) {
                    List<?> files = (List<?>) data;
                    if (!files.isEmpty() && files.get(0) instanceof File) {
                        loadFont((File) files.get(0));
                        return true;
                    }
                }
            } catch (Exception ex) {
                status.setText("Drop failed: " + ex.getMessage());
            }
            return false;
        }
    }

    private static final class AtlasPanel extends JPanel {
        private BufferedImage atlas;
        private String emptyText = "Drop a .ttf, .otf, or .ttc file here";

        AtlasPanel() {
            setBackground(new Color(247, 244, 236));
            setPreferredSize(new Dimension(900, 620));
        }

        void setAtlas(BufferedImage atlas, String emptyText) {
            this.atlas = atlas;
            this.emptyText = emptyText;
            if (atlas != null) {
                setPreferredSize(new Dimension(atlas.getWidth(), atlas.getHeight()));
            } else {
                setPreferredSize(new Dimension(900, 620));
            }
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            if (atlas != null) {
                g.drawImage(atlas, 0, 0, null);
            } else {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(230, 224, 211));
                g.fillRoundRect(48, 48, Math.max(100, getWidth() - 96), Math.max(100, getHeight() - 96), 28, 28);
                g.setColor(new Color(44, 48, 54));
                g.setFont(new Font(Font.SERIF, Font.BOLD, 30));
                g.drawString(emptyText, 86, 118);
                g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
                g.drawString("The preview is rendered by the Java stb_truetype port, not by java.awt.Font.", 88, 150);
            }
            g.dispose();
        }
    }

    private static final class GlyphImage {
        private final int codepoint;
        private final GlyphBitmap bitmap;
        private final int xoff;
        private final int yoff;
        private final int advancePx;

        GlyphImage(int codepoint, GlyphBitmap bitmap, int xoff, int yoff, int advancePx) {
            this.codepoint = codepoint;
            this.bitmap = bitmap;
            this.xoff = xoff;
            this.yoff = yoff;
            this.advancePx = advancePx;
        }
    }

    private static final class Atlas {
        private final BufferedImage image;
        private final int requested;
        private final int rendered;

        Atlas(BufferedImage image, int requested, int rendered) {
            this.image = image;
            this.requested = requested;
            this.rendered = rendered;
        }
    }
}
