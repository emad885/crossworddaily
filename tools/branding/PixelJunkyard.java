// Regenerates the PixelJunkyard studio mark shown at the bottom of the launch splash.
//   cd tools/branding && java -Djava.awt.headless=true PixelJunkyard.java <Silkscreen-Bold.ttf> ../../app/src/main/res/drawable/splash_branding.xml
// Silkscreen Bold (SIL Open Font License) is from https://github.com/google/fonts/tree/main/ofl/silkscreen;
// it is only needed to run this script, not by the app. Writes pj-light.png / pj-dark.png
// previews here (not committed).
//
// The artwork follows the designer's "Primary logo" (claw grabbing a block above a scrap pile,
// PIXEL with an orange drop shadow, spaced JUNKYARD, four colour bars). Positions are in the
// design's own 1200x720 pixel space, then scaled into the 200x80 dp branding image.
import java.awt.*;
import java.awt.font.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

public class PixelJunkyard {
    record Part(Shape shape, String color) {}

    // Colours that differ between light and dark mode are resources (values / values-night).
    static final Map<String, String[]> MODE = new LinkedHashMap<>();
    static {
        MODE.put("@color/pj_arm", new String[]{"#6B6A73", "#D9D4C7"});
        MODE.put("@color/pj_gold", new String[]{"#E0A021", "#F2B33D"});
        MODE.put("@color/pj_gold_light", new String[]{"#F2B33D", "#F7CB6B"});
        MODE.put("@color/pj_gold_dark", new String[]{"#B57F12", "#C98A1E"});
        MODE.put("@color/pj_ink", new String[]{"#17161B", "#F3E9D2"});
        MODE.put("@color/pj_sub", new String[]{"#B8461A", "#F2B33D"});
    }

    // The 16x16 claw: x, y, w, h, colour (from the designer's SVG).
    static final Object[][] CLAW = {
        {7, 0, 2, 3, "#6B6A73"}, {5, 3, 6, 2, "#E8622C"}, {6, 3, 3, 1, "#F7915A"}, {10, 3, 1, 2, "#A8401C"},
        {7, 5, 2, 2, "#A8401C"},
        {4, 5, 2, 1, "@color/pj_arm"}, {3, 6, 2, 1, "@color/pj_arm"}, {3, 7, 1, 3, "@color/pj_arm"}, {4, 10, 1, 1, "@color/pj_arm"},
        {10, 5, 2, 1, "@color/pj_arm"}, {11, 6, 2, 1, "@color/pj_arm"}, {12, 7, 1, 3, "@color/pj_arm"}, {11, 10, 1, 1, "@color/pj_arm"},
        {5, 7, 6, 3, "@color/pj_gold"}, {5, 7, 6, 1, "@color/pj_gold_light"}, {10, 8, 1, 2, "@color/pj_gold_dark"},
        {4, 13, 2, 1, "#2B8C83"}, {6, 13, 3, 1, "@color/pj_ink"}, {9, 13, 2, 1, "#A8401C"},
        {2, 14, 2, 1, "@color/pj_gold"}, {4, 14, 3, 1, "#A8401C"}, {7, 14, 2, 1, "#2B8C83"}, {9, 14, 3, 1, "@color/pj_gold"}, {12, 14, 2, 1, "@color/pj_ink"},
        {1, 15, 3, 1, "#2B8C83"}, {4, 15, 2, 1, "@color/pj_gold"}, {6, 15, 4, 1, "@color/pj_ink"}, {10, 15, 2, 1, "#A8401C"}, {12, 15, 3, 1, "#2B8C83"},
    };

    public static void main(String[] a) throws Exception {
        Font base = Font.createFont(Font.TRUETYPE_FONT, new File(a[0]));
        java.util.List<Part> parts = new ArrayList<>();

        // Layout in the design's pixels: text column 459..1005 wide, claw box 195..415 (220 px),
        // everything centred on y = 360.
        double colLeft = 459, colRight = 1005, clawLeft = colLeft - 44 - 220, clawTop = 250, unit = 220 / 16.0;
        for (Object[] r : CLAW) {
            parts.add(new Part(new Rectangle2D.Double(clawLeft + (int) r[0] * unit, clawTop + (int) r[1] * unit,
                (int) r[2] * unit, (int) r[3] * unit), (String) r[4]));
        }

        // PIXEL: 150 px, letter-spacing -0.04em, with an 8 px orange drop shadow.
        Font big = base.deriveFont(150f).deriveFont(Map.of(TextAttribute.TRACKING, -0.04f));
        Shape pixel = place(outline(big, "PIXEL"), colLeft, 282.5);
        parts.add(new Part(AffineTransform.getTranslateInstance(0, 8).createTransformedShape(pixel), "#E8622C"));
        parts.add(new Part(pixel, "@color/pj_ink"));

        // JUNKYARD: 42 px letters spread across the column.
        Font small = base.deriveFont(42f);
        String word = "JUNKYARD";
        double[] adv = new double[word.length()];
        double total = 0;
        for (int i = 0; i < word.length(); i++) total += adv[i] = advance(small, word.substring(i, i + 1));
        double gap = (colRight - colLeft - total) / (word.length() - 1), x = colLeft;
        double capTop = 416.5;
        double capOffset = outline(small, "U").getBounds2D().getMinY();
        for (int i = 0; i < word.length(); i++) {
            Shape g = outline(small, word.substring(i, i + 1));
            parts.add(new Part(AffineTransform.getTranslateInstance(x, capTop - capOffset).createTransformedShape(g), "@color/pj_sub"));
            x += adv[i] + gap;
        }

        // Four colour bars, 8 px high with 6 px gaps.
        String[] bars = {"@color/pj_gold", "#E8622C", "#A8401C", "#2B8C83"};
        double barW = (colRight - colLeft - 3 * 6) / 4;
        for (int i = 0; i < 4; i++) parts.add(new Part(new Rectangle2D.Double(colLeft + i * (barW + 6), 468.5, barW, 8), bars[i]));

        // Fit the artwork (about 209..1005 x 250..477) into 200 x 80 dp, centred.
        Rectangle2D bounds = null;
        for (Part p : parts) bounds = bounds == null ? p.shape.getBounds2D() : bounds.createUnion(p.shape.getBounds2D());
        double scale = Math.min(196 / bounds.getWidth(), 76 / bounds.getHeight());
        AffineTransform fit = new AffineTransform();
        fit.translate(100 - bounds.getCenterX() * scale, 40 - bounds.getCenterY() * scale);
        fit.scale(scale, scale);

        // Squares are merged into one path per colour, in the order each colour first appears
        // (so highlights still sit on top of their base); text follows, one path per letter,
        // shadow first. That keeps every path short and the layering as designed.
        Map<String, Path2D> byColour = new LinkedHashMap<>();
        java.util.List<Part> text = new ArrayList<>();
        for (Part p : parts) {
            Shape s = fit.createTransformedShape(p.shape);
            if (p.shape instanceof Rectangle2D) byColour.computeIfAbsent(p.color, k -> new Path2D.Double()).append(s, false);
            else text.addAll(split(s, p.color));
        }
        java.util.List<Part> out = new ArrayList<>();
        byColour.forEach((c, path) -> out.add(new Part(path, c)));
        out.addAll(text);

        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<!-- PixelJunkyard studio mark, shown at the bottom of the launch splash. Generated by\n"
            + "     tools/branding/PixelJunkyard.java from the designer's primary logo; colours follow\n"
            + "     light/dark mode (pj_* in values / values-night). -->\n"
            + "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    android:width=\"200dp\" android:height=\"80dp\"\n"
            + "    android:viewportWidth=\"200\" android:viewportHeight=\"80\">\n");
        for (Part p : out) {
            xml.append("    <path android:fillColor=\"").append(p.color).append("\" android:pathData=\"").append(svg(p.shape)).append("\" />\n");
        }
        xml.append("</vector>\n");
        Files.writeString(Path.of(a[1]), xml);

        preview(out, "#F3E9D2", 0, "pj-light.png");
        preview(out, "#17161B", 1, "pj-dark.png");
    }

    /** Splits a word outline into one shape per letter (by x gaps), so no path gets too long. */
    static java.util.List<Part> split(Shape s, String colour) {
        java.util.List<Part> res = new ArrayList<>();
        Path2D cur = null;
        double[] c = new double[6];
        java.util.List<Path2D> subs = new ArrayList<>();
        for (PathIterator it = s.getPathIterator(null); !it.isDone(); it.next()) {
            int t = it.currentSegment(c);
            if (t == PathIterator.SEG_MOVETO) { cur = new Path2D.Double(); subs.add(cur); cur.moveTo(c[0], c[1]); }
            else if (t == PathIterator.SEG_LINETO) cur.lineTo(c[0], c[1]);
            else if (t == PathIterator.SEG_QUADTO) cur.quadTo(c[0], c[1], c[2], c[3]);
            else if (t == PathIterator.SEG_CUBICTO) cur.curveTo(c[0], c[1], c[2], c[3], c[4], c[5]);
            else cur.closePath();
        }
        // Group contours whose x ranges overlap (a letter and its holes).
        subs.sort(Comparator.comparingDouble(p -> p.getBounds2D().getMinX()));
        Path2D group = null; double groupRight = -1e9;
        for (Path2D p : subs) {
            Rectangle2D b = p.getBounds2D();
            if (group == null || b.getMinX() > groupRight + 0.01) {
                group = new Path2D.Double(); res.add(new Part(group, colour)); groupRight = b.getMaxX();
            } else groupRight = Math.max(groupRight, b.getMaxX());
            group.append(p, false);
        }
        return res;
    }

    static Shape outline(Font f, String s) { return new TextLayout(s, f, new FontRenderContext(null, true, true)).getOutline(null); }
    static double advance(Font f, String s) { return new TextLayout(s, f, new FontRenderContext(null, true, true)).getAdvance(); }
    static Shape place(Shape s, double left, double top) {
        return AffineTransform.getTranslateInstance(left, top - s.getBounds2D().getMinY()).createTransformedShape(s);
    }

    static void preview(java.util.List<Part> parts, String bg, int mode, String file) throws Exception {
        int k = 6;
        BufferedImage img = new BufferedImage(200 * k, 80 * k, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.decode(bg)); g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.scale(k, k);
        for (Part p : parts) {
            String c = MODE.containsKey(p.color) ? MODE.get(p.color)[mode] : p.color;
            g.setColor(Color.decode(c)); g.fill(p.shape);
        }
        ImageIO.write(img, "png", new File(file));
    }

    static String svg(Shape s) {
        StringBuilder b = new StringBuilder();
        double[] c = new double[6];
        for (PathIterator it = s.getPathIterator(null); !it.isDone(); it.next()) {
            switch (it.currentSegment(c)) {
                case PathIterator.SEG_MOVETO -> b.append('M').append(n(c[0])).append(',').append(n(c[1]));
                case PathIterator.SEG_LINETO -> b.append('L').append(n(c[0])).append(',').append(n(c[1]));
                case PathIterator.SEG_QUADTO -> b.append('Q').append(n(c[0])).append(',').append(n(c[1])).append(' ').append(n(c[2])).append(',').append(n(c[3]));
                case PathIterator.SEG_CUBICTO -> b.append('C').append(n(c[0])).append(',').append(n(c[1])).append(' ').append(n(c[2])).append(',').append(n(c[3])).append(' ').append(n(c[4])).append(',').append(n(c[5]));
                case PathIterator.SEG_CLOSE -> b.append('Z');
            }
        }
        return b.toString();
    }
    static String n(double v) { String s = String.format(Locale.ROOT, "%.2f", v); return s.replaceAll("\\.?0+$", ""); }
}
