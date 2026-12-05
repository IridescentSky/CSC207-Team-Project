package use_case.select_text;

import java.util.Collections;
import java.util.List;

/**
 * Output data describing where the text of one page is, as plain boxes in reading
 * order. The list index of a box is the glyph index used when copying a selection.
 */
public final class TextLayerOutputData {
  /** Position of one glyph, in page fractions, and how it behaves in a selection. */
  public static final class GlyphBox {
    /** Left edge as a page fraction. */
    private final double left;
    /** Top edge as a page fraction. */
    private final double top;
    /** Width as a page fraction. */
    private final double width;
    /** Height as a page fraction. */
    private final double height;
    /** Whether the glyph occupies an area that can be hit and highlighted. */
    private final boolean selectable;
    /** Whether the glyph is a line or paragraph break. */
    private final boolean lineBreak;

    /**
     * Creates a glyph box.
     *
     * @param left left edge
     * @param top top edge
     * @param boxWidth width
     * @param boxHeight height
     * @param canSelect whether the glyph can be hit and highlighted
     * @param isLineBreak whether the glyph is a line or paragraph break
     */
    public GlyphBox(
        final double left,
        final double top,
        final double boxWidth,
        final double boxHeight,
        final boolean canSelect,
        final boolean isLineBreak) {
      this.left = left;
      this.top = top;
      this.width = boxWidth;
      this.height = boxHeight;
      this.selectable = canSelect;
      this.lineBreak = isLineBreak;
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

    /** Returns whether the glyph can be hit and highlighted. */
    public boolean isSelectable() {
      return selectable;
    }

    /** Returns whether the glyph is a line or paragraph break. */
    public boolean isLineBreak() {
      return lineBreak;
    }
  }

  /** Path of the PDF the glyphs belong to. */
  private final String filePath;
  /** One-based page number. */
  private final int page;
  /** Glyph boxes in reading order. */
  private final List<GlyphBox> glyphs;

  /**
   * Creates the output data.
   *
   * @param path path of the PDF
   * @param pageNumber one-based page number
   * @param pageGlyphs glyph boxes in reading order
   */
  public TextLayerOutputData(
      final String path, final int pageNumber, final List<GlyphBox> pageGlyphs) {
    this.filePath = path;
    this.page = pageNumber;
    this.glyphs = Collections.unmodifiableList(pageGlyphs);
  }

  /** Returns the path of the PDF. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the one-based page number. */
  public int getPage() {
    return page;
  }

  /** Returns the glyph boxes in reading order. */
  public List<GlyphBox> getGlyphs() {
    return glyphs;
  }
}
