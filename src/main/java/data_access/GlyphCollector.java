package data_access;

import entity.TextGlyph;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDFontDescriptor;
import org.apache.pdfbox.pdmodel.font.PDType3Font;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

/**
 * Collects every character of one page, with its box, in reading order, plus the
 * spaces and line and paragraph breaks that PDFBox infers between them.
 *
 * <p>Text is kept in content-stream order rather than sorted by position: pdflatex
 * writes text in reading order, while sorting by position interleaves the lines of
 * two-column papers.
 */
final class GlyphCollector extends PDFTextStripper {
  /** Ascent used when a font does not describe its own, as a fraction of the font size. */
  private static final float DEFAULT_ASCENT = 0.8f;
  /** Descent used when a font does not describe its own, as a fraction of the font size. */
  private static final float DEFAULT_DESCENT = 0.2f;
  /** Font descriptor metrics are in thousandths of the font size. */
  private static final float GLYPH_SPACE_UNITS = 1000f;
  /** Largest believable ascent. Big math delimiters report nonsense metrics. */
  private static final float MAX_ASCENT = 1.1f;
  /** Smallest believable ascent. */
  private static final float MIN_ASCENT = 0.5f;
  /** Largest believable descent. */
  private static final float MAX_DESCENT = 0.4f;
  /** Two boxes are on the same line if their tops differ by less than this share of height. */
  private static final double SAME_LINE_TOLERANCE = 0.5;
  /** Degrees in a quarter turn. */
  private static final float QUARTER = 90f;
  /** Degrees in a full turn. */
  private static final int FULL_TURN = 360;

  /** Glyphs collected so far. */
  private final List<TextGlyph> glyphs = new ArrayList<>();
  /** Displayed page width in points. */
  private final float pageWidth;
  /** Displayed page height in points. */
  private final float pageHeight;

  private GlyphCollector(final float width, final float height) throws IOException {
    this.pageWidth = width;
    this.pageHeight = height;
  }

  /**
   * Extracts the glyphs of a page.
   *
   * @param document the open PDF
   * @param page the page
   * @param pageNumber the one-based page number
   * @return the glyphs in reading order
   * @throws IOException if the page cannot be read
   */
  static List<TextGlyph> collect(
      final PDDocument document, final PDPage page, final int pageNumber) throws IOException {
    final PDRectangle cropBox = page.getCropBox();
    final boolean sideways = PdfBoxDocumentSource.isSideways(page);
    final GlyphCollector collector =
        new GlyphCollector(
            sideways ? cropBox.getHeight() : cropBox.getWidth(),
            sideways ? cropBox.getWidth() : cropBox.getHeight());
    collector.setSortByPosition(false);
    collector.setStartPage(pageNumber);
    collector.setEndPage(pageNumber);
    collector.getText(document);
    return Collections.unmodifiableList(
        bridgeSpaces(insertMissedLineBreaks(trimBreaks(collector.glyphs))));
  }

  /**
   * PDFBox sometimes misses the start of a new line, notably before display equations,
   * whose tall symbols overlap the previous line. When a character starts further left
   * and lower than the one before it, with nothing in between, insert a line break.
   */
  private static List<TextGlyph> insertMissedLineBreaks(final List<TextGlyph> glyphs) {
    final List<TextGlyph> result = new ArrayList<>(glyphs.size());
    TextGlyph previous = null;
    for (TextGlyph glyph : glyphs) {
      if (previous != null && previous.hasBox() && glyph.hasBox()
          && glyph.getX() < previous.getX() - previous.getWidth() / 2
          && glyph.getY() > previous.getY() + previous.getHeight() / 2) {
        result.add(TextGlyph.separator(TextGlyph.Kind.LINE_BREAK));
      }
      result.add(glyph);
      previous = glyph.getKind() == TextGlyph.Kind.CHAR ? glyph : null;
    }
    return result;
  }

  @Override
  protected void writeString(final String text, final List<TextPosition> positions) {
    for (TextPosition position : positions) {
      glyphs.add(toGlyph(position));
    }
  }

  @Override
  protected void writeWordSeparator() {
    glyphs.add(TextGlyph.separator(TextGlyph.Kind.SPACE));
  }

  @Override
  protected void writeLineSeparator() {
    glyphs.add(TextGlyph.separator(TextGlyph.Kind.LINE_BREAK));
  }

  @Override
  protected void writeParagraphEnd() {
    glyphs.add(TextGlyph.separator(TextGlyph.Kind.PARAGRAPH_BREAK));
  }

  /**
   * Builds the on-screen box of one character.
   *
   * <p>{@code getX()} and {@code getY()} give where the character's baseline starts on
   * the displayed (rotated) page, measured from the top-left. The text may still run
   * in any of four directions on screen: for example a landscape table drawn sideways
   * on a page with /Rotate 90 reads upright, while ordinary text on such a page reads
   * downwards. The box is spanned by the advance and the ascent/descent along that
   * direction.
   */
  private TextGlyph toGlyph(final TextPosition position) {
    final String text = position.getUnicode() == null ? "" : position.getUnicode();
    final float advance = Math.max(0f, position.getWidthDirAdj());
    float ascent;
    float descent;
    final float size = position.getFontSizeInPt();
    if (size > 0 && Float.isFinite(size)) {
      final float[] metrics = verticalMetrics(position.getFont());
      ascent = size * metrics[0];
      descent = size * metrics[1];
    } else {
      ascent = Math.max(0f, position.getHeightDir());
      descent = 0f;
    }

    final int screenDirection =
        Math.floorMod(Math.round((position.getRotation() - position.getDir()) / QUARTER) * 90,
            FULL_TURN);
    // Unit vectors in screen coordinates (y grows downwards).
    final int advanceX;
    final int advanceY;
    switch (screenDirection) {
      case 90:
        advanceX = 0;
        advanceY = 1;
        break;
      case 180:
        advanceX = -1;
        advanceY = 0;
        break;
      case 270:
        advanceX = 0;
        advanceY = -1;
        break;
      default:
        advanceX = 1;
        advanceY = 0;
        break;
    }
    // "Up" for the text is the advance turned a quarter turn anticlockwise on screen.
    final int upX = advanceY;
    final int upY = -advanceX;

    final float originX = position.getX();
    final float originY = position.getY();
    float minX = Float.POSITIVE_INFINITY;
    float minY = Float.POSITIVE_INFINITY;
    float maxX = Float.NEGATIVE_INFINITY;
    float maxY = Float.NEGATIVE_INFINITY;
    for (float along : new float[] {0f, advance}) {
      for (float across : new float[] {-descent, ascent}) {
        final float cornerX = originX + along * advanceX + across * upX;
        final float cornerY = originY + along * advanceY + across * upY;
        minX = Math.min(minX, cornerX);
        maxX = Math.max(maxX, cornerX);
        minY = Math.min(minY, cornerY);
        maxY = Math.max(maxY, cornerY);
      }
    }
    return TextGlyph.character(
        text,
        fraction(minX, pageWidth),
        fraction(minY, pageHeight),
        fraction(maxX - minX, pageWidth),
        fraction(maxY - minY, pageHeight));
  }

  /** Returns {ascent, descent} as positive fractions of the font size. */
  private static float[] verticalMetrics(final PDFont font) {
    float ascent = DEFAULT_ASCENT;
    float descent = DEFAULT_DESCENT;
    final PDFontDescriptor descriptor =
        font == null || font instanceof PDType3Font ? null : font.getFontDescriptor();
    if (descriptor != null) {
      final float described = descriptor.getAscent() / GLYPH_SPACE_UNITS;
      if (described >= MIN_ASCENT && described <= MAX_ASCENT) {
        ascent = described;
      }
      final float describedDescent = -descriptor.getDescent() / GLYPH_SPACE_UNITS;
      if (describedDescent >= 0 && describedDescent <= MAX_DESCENT) {
        descent = describedDescent;
      }
    }
    return new float[] {ascent, descent};
  }

  private static double fraction(final float value, final float total) {
    return total > 0 ? value / total : 0;
  }

  /** Drops breaks before the first character and after the last one. */
  private static List<TextGlyph> trimBreaks(final List<TextGlyph> raw) {
    int start = 0;
    int end = raw.size();
    while (start < end && raw.get(start).getKind() != TextGlyph.Kind.CHAR) {
      start++;
    }
    while (end > start && raw.get(end - 1).getKind() != TextGlyph.Kind.CHAR) {
      end--;
    }
    return new ArrayList<>(raw.subList(start, end));
  }

  /**
   * Gives each space the area between the two words it separates, so a selection
   * highlight runs continuously along a line instead of stopping at every word.
   */
  private static List<TextGlyph> bridgeSpaces(final List<TextGlyph> glyphs) {
    for (int i = 1; i < glyphs.size() - 1; i++) {
      final TextGlyph space = glyphs.get(i);
      final TextGlyph before = glyphs.get(i - 1);
      final TextGlyph after = glyphs.get(i + 1);
      if (space.getKind() != TextGlyph.Kind.SPACE || !before.hasBox() || !after.hasBox()) {
        continue;
      }
      final double left = before.getX() + before.getWidth();
      final double gap = after.getX() - left;
      final double tolerance = SAME_LINE_TOLERANCE * before.getHeight();
      if (gap > 0 && Math.abs(after.getY() - before.getY()) < tolerance) {
        final double top = Math.min(before.getY(), after.getY());
        final double bottom =
            Math.max(before.getY() + before.getHeight(), after.getY() + after.getHeight());
        glyphs.set(i, space.withBox(left, top, gap, bottom - top));
      }
    }
    return glyphs;
  }
}
