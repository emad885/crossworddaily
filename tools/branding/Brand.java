// Regenerate the splash branding (run from the repo root, needs JDK 21+):
//   cd tools/branding && java -Djava.awt.headless=true Brand.java ../../core/ui/src/main/res/font/manrope.ttf ../../app/src/main/res/drawable/splash_branding.xml
// It also writes light.png / dark.png previews next to the script (not committed).
import java.awt.*;
import java.awt.font.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Turns the "from EmdByteForge" splash branding into vector paths (200x80 dp viewport). */
public class Brand {
    record Part(Shape shape, String color, double stroke) {
        Part(Shape shape, String color) { this(shape, color, 0); }
    }
    static final double W = 200, H = 80;

    static Font font(String path, float size, float tracking) throws Exception {
        Font f = Font.createFont(Font.TRUETYPE_FONT, new File(path)).deriveFont(size);
        return f.deriveFont(Map.of(TextAttribute.TRACKING, tracking, TextAttribute.KERNING, TextAttribute.KERNING_ON));
    }
    static Shape text(Font f, String s) {
        FontRenderContext frc = new FontRenderContext(null, true, true);
        return new TextLayout(s, f, frc).getOutline(null);
    }
    /** Thickens a glyph outline (the bundled variable font loads at its lightest weight). */
    static Shape bolder(Shape s, double w) {
        Area a = new Area(s);
        a.add(new Area(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s)));
        return a;
    }
    /** One part per letter (keeps each vector path short), positioned by the word's own advances. */
    static void letters(java.util.List<Part> parts, Font f, String word, double x, double y, String color, double stroke) {
        for (int i = 0; i < word.length(); i++) {
            double at = i == 0 ? 0 : adv(f, word.substring(0, i));
            parts.add(new Part(moved(text(f, word.substring(i, i + 1)), x + at, y), color, stroke));
        }
    }
    static Shape moved(Shape s, double dx, double dy) { return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s); }
    static double adv(Font f, String s) {
        return new TextLayout(s, f, new FontRenderContext(null, true, true)).getAdvance();
    }

    public static void main(String[] a) throws Exception {
        String sans = a[0];
        java.util.List<Part> parts = new ArrayList<>();

        // Overline: small spaced caps "FROM" between two short hairlines.
        Font small = font(sans, 7.2f, 0.32f);
        double fw = adv(small, "FROM") - 7.2 * 0.32; // drop trailing tracking
        double fx = (W - fw) / 2, fy = 31;
        letters(parts, small, "FROM", fx, fy, "@color/brand_muted", 0.18);
        double ruleY = fy - 2.6, gap = 6, len = 14;
        parts.add(new Part(new Rectangle2D.Double(fx - gap - len, ruleY, len, 0.6), "@color/brand_rule"));
        parts.add(new Part(new Rectangle2D.Double(fx + fw + gap, ruleY, len, 0.6), "@color/brand_rule"));

        // Wordmark: "EmdByte" in ink, "Forge" in the brand gold.
        Font big = font(sans, 15.5f, 0.01f);
        double w1 = adv(big, "EmdByte"), w2 = adv(big, "Forge");
        double x = (W - (w1 + w2)) / 2, y = 53;
        letters(parts, big, "EmdByte", x, y, "@color/brand_ink", 0.45);
        letters(parts, big, "Forge", x + w1 + 0.4, y, "@color/brand_accent", 0.8);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
           .append("<!-- \"from EmdByteForge\" studio branding shown at the bottom of the launch splash.\n")
           .append("     Text converted to paths (Manrope) by a one-off script; colours follow light/dark mode. -->\n")
           .append("<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
           .append("    android:width=\"200dp\" android:height=\"80dp\"\n")
           .append("    android:viewportWidth=\"200\" android:viewportHeight=\"80\">\n");
        for (Part p : parts) {
            xml.append("    <path android:fillColor=\"").append(p.color).append("\"\n        android:pathData=\"")
               .append(svg(p.shape)).append("\"");
            if (p.stroke > 0) {
                xml.append("\n        android:strokeColor=\"").append(p.color).append("\" android:strokeWidth=\"")
                   .append(n(p.stroke)).append("\" android:strokeLineJoin=\"round\"");
            }
            xml.append(" />\n");
        }
        xml.append("</vector>\n");
        Files.writeString(Path.of(a[1]), xml);

        // Previews (light and dark) at 4x for checking by eye.
        preview(parts, "#F6F0E4", Map.of("@color/brand_ink", "#1E1B16", "@color/brand_accent", "#A8711B",
                "@color/brand_muted", "#8A8172", "@color/brand_rule", "#CFC5B3"), "light.png");
        preview(parts, "#14120F", Map.of("@color/brand_ink", "#F3ECDF", "@color/brand_accent", "#E7B65A",
                "@color/brand_muted", "#A89D8B", "@color/brand_rule", "#4A4339"), "dark.png");
    }

    static void preview(java.util.List<Part> parts, String bg, Map<String, String> c, String out) throws Exception {
        int s = 4;
        BufferedImage img = new BufferedImage((int) W * s, (int) H * s, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.decode(bg)); g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.scale(s, s);
        for (Part p : parts) { g.setColor(Color.decode(c.get(p.color))); g.fill(p.shape);
            if (p.stroke > 0) { g.setStroke(new BasicStroke((float) p.stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p.shape); } }
        ImageIO.write(img, "png", new File(out));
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
    static String n(double v) { String s = String.format(Locale.ROOT, "%.1f", v); return s.replaceAll("\\.?0+$", ""); }
}
