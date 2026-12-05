package entity;

/**
 * One unit of text on a PDF page, in reading order.
 *
 * <p>A glyph is either a printed character ({@link Kind#CHAR}) or a separator that
 * text extraction inferred between characters (a space, a line break or a paragraph
 * break). Positions are fractions (0 to 1) of the page's displayed width and height,
 * measured from the top-left corner, which is the same coordinate system used for
 * annotation positions.
 */
public final class TextGlyph {
  /** The kind of text unit. */
  public enum Kind {
    /** A printed character. */
    CHAR,
    /** A space between two words. */
    SPACE,
    /** The end of a line inside a paragraph. */
    LINE_BREAK,
    /** The end of a paragraph. */
    PARAGRAPH_BREAK
  }

  /** Text of a character glyph; empty for line and paragraph breaks. */
  private final String text;
  /** The kind of text unit. */
  private final Kind kind;
  /** Left edge as a fraction of the page width. */
  private final double left;
  /** Top edge as a fraction of the page height. */
  private final double top;
  /** Width as a fraction of the page width. */
  private final double width;
  /** Height as a fraction of the page height. */
  private final double height;

  /**
   * Creates a glyph.
   *
   * @param glyphText the text of the glyph, never null
   * @param glyphKind the kind of glyph
   * @param left left edge as a page fraction
   * @param top top edge as a page fraction
   * @param glyphWidth width as a page fraction, zero if the glyph has no box
   * @param glyphHeight height as a page fraction, zero if the glyph has no box
   */
  public TextGlyph(
      final String glyphText,
      final Kind glyphKind,
      final double left,
      final double top,
      final double glyphWidth,
      final double glyphHeight) {
    if (glyphText == null) {
      throw new IllegalArgumentException("text must not be null");
    }
    if (glyphKind == null) {
      throw new IllegalArgumentException("kind must not be null");
    }
    if (glyphWidth < 0 || glyphHeight < 0) {
      throw new IllegalArgumentException("size must not be negative");
    }
    this.text = glyphText;
    this.kind = glyphKind;
    this.left = left;
    this.top = top;
    this.width = glyphWidth;
    this.height = glyphHeight;
  }

  /**
   * Creates a printed character glyph.
   *
   * @param glyphText the character text
   * @param left left edge as a page fraction
   * @param top top edge as a page fraction
   * @param glyphWidth width as a page fraction
   * @param glyphHeight height as a page fraction
   * @return the glyph
   */
  public static TextGlyph character(
      final String glyphText,
      final double left,
      final double top,
      final double glyphWidth,
      final double glyphHeight) {
    return new TextGlyph(glyphText, Kind.CHAR, left, top, glyphWidth, glyphHeight);
  }

  /**
   * Creates a separator glyph that has no box on the page.
   *
   * @param glyphKind SPACE, LINE_BREAK or PARAGRAPH_BREAK
   * @return the glyph
   */
  public static TextGlyph separator(final Kind glyphKind) {
    if (glyphKind == Kind.CHAR) {
      throw new IllegalArgumentException("a separator cannot be a character");
    }
    return new TextGlyph(glyphKind == Kind.SPACE ? " " : "", glyphKind, 0, 0, 0, 0);
  }

  /**
   * Returns a copy of this glyph with a different box, used to give spaces the
   * area between the words they separate.
   *
   * @param left left edge as a page fraction
   * @param top top edge as a page fraction
   * @param glyphWidth width as a page fraction
   * @param glyphHeight height as a page fraction
   * @return the repositioned glyph
   */
  public TextGlyph withBox(
      final double left, final double top, final double glyphWidth, final double glyphHeight) {
    return new TextGlyph(text, kind, left, top, glyphWidth, glyphHeight);
  }

  /** Returns the glyph text, empty for line and paragraph breaks. */
  public String getText() {
    return text;
  }

  /** Returns the kind of glyph. */
  public Kind getKind() {
    return kind;
  }

  /** Returns the left edge as a page fraction. */
  public double getX() {
    return left;
  }

  /** Returns the top edge as a page fraction. */
  public double getY() {
    return top;
  }

  /** Returns the width as a page fraction. */
  public double getWidth() {
    return width;
  }

  /** Returns the height as a page fraction. */
  public double getHeight() {
    return height;
  }

  /** Returns whether the glyph occupies an area on the page. */
  public boolean hasBox() {
    return width > 0 && height > 0;
  }

  /** Returns whether the glyph is a line or paragraph break. */
  public boolean isBreak() {
    return kind == Kind.LINE_BREAK || kind == Kind.PARAGRAPH_BREAK;
  }
}
