package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.TextGlyph;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.navigate_page.PageSize;
import use_case.navigate_page.RenderedPage;
import use_case.select_text.CopySelectionInputData;
import use_case.select_text.CopySelectionOutputData;
import use_case.select_text.SelectTextInteractor;
import use_case.select_text.SelectTextOutputBoundary;
import use_case.select_text.TextLayerOutputData;

class PdfBoxDocumentSourceTest {
  /** Allowed difference between glyph boxes and rendered ink, as a page fraction. */
  private static final double INK_TOLERANCE = 0.01;

  @TempDir Path tempDir;

  private final PdfBoxDocumentSource source = new PdfBoxDocumentSource();

  @AfterEach
  void closeSource() {
    source.close();
  }

  @Test
  void countsPagesAndReportsDisplayedSize() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("two.pdf"), 0,
            new String[] {"first"}, new String[] {"second"}).toString();

    assertEquals(2, source.getPageCount(path));
    final PageSize size = source.getPageSize(path, 2);
    assertEquals(612, size.getWidth(), 0.01);
    assertEquals(792, size.getHeight(), 0.01);
  }

  @Test
  void rotatedPageSwapsWidthAndHeight() throws IOException {
    final String path = PdfTestFiles.writeLandscape(tempDir.resolve("land.pdf"), "x").toString();

    final PageSize size = source.getPageSize(path, 1);
    assertEquals(792, size.getWidth(), 0.01);
    assertEquals(612, size.getHeight(), 0.01);
  }

  @Test
  void rendersAtRequestedScale() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("one.pdf"), 0, new String[] {"hi"}).toString();

    final RenderedPage image = source.renderPage(path, 1, 2f);
    assertEquals(1224, image.getWidth());
    assertEquals(1584, image.getHeight());
    assertEquals(0xFFFFFF, image.getPixels()[0], "the corner of the page is white");
  }

  @Test
  void keepsRecentlyRenderedPagesAndPreparesNextPage() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("cache.pdf"), 0,
            new String[] {"one"}, new String[] {"two"}).toString();

    final RenderedPage first = source.renderPage(path, 1, 1f);
    source.preparePage(path, 2, 1f);
    source.preparePage(path, 99, 1f); // Out of range: ignored, not thrown.

    assertSame(first, source.renderPage(path, 1, 1f));
    assertSame(source.renderPage(path, 2, 1f), source.renderPage(path, 2, 1f));
  }

  @Test
  void extractsTextInReadingOrderWithBreaks() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("text.pdf"), 0,
            new String[] {"Hello world", "second line"}).toString();

    assertEquals("Hello world|second line", spell(source.getGlyphs(path, 1)));
  }

  @Test
  void glyphBoxesCoverTheRenderedInk() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("ink.pdf"), 0,
            new String[] {"Hello world", "second line"}).toString();
    assertGlyphsMatchInk(path);
  }

  @Test
  void glyphBoxesCoverTheRenderedInkOnLandscapePage() throws IOException {
    final String path =
        PdfTestFiles.writeLandscape(tempDir.resolve("land.pdf"), "Hello world", "second line")
            .toString();

    assertEquals("Hello world|second line", spell(source.getGlyphs(path, 1)));
    assertGlyphsMatchInk(path);
  }

  @Test
  void infersSpacesBetweenTexStyleWordsAndSpansTheGap() throws IOException {
    final String path =
        PdfTestFiles.writeTexStyleLine(tempDir.resolve("gap.pdf"), 4f, "ab", "cd").toString();

    final List<TextGlyph> glyphs = source.getGlyphs(path, 1);
    final TextGlyph b = glyphs.get(1);
    final TextGlyph space = glyphs.get(2);
    final TextGlyph c = glyphs.get(3);
    assertEquals("ab cd", spell(glyphs));
    assertEquals(TextGlyph.Kind.SPACE, space.getKind());
    assertTrue(space.hasBox());
    assertEquals(b.getX() + b.getWidth(), space.getX(), 1e-6);
    assertEquals(c.getX(), space.getX() + space.getWidth(), 1e-6);
  }

  @Test
  void copiesSelectedTextEndToEnd() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("copy.pdf"), 0,
            new String[] {"An algo-", "rithm halts."}).toString();
    final String[] copied = new String[1];
    final SelectTextInteractor interactor =
        new SelectTextInteractor(source, new SelectTextOutputBoundary() {
          @Override
          public void prepareTextLayerView(final TextLayerOutputData outputData) { }

          @Override
          public void prepareCopyView(final CopySelectionOutputData outputData) {
            copied[0] = outputData.getText();
          }

          @Override
          public void prepareFailView(final String error) {
            throw new AssertionError(error);
          }
        });

    interactor.copySelection(
        new CopySelectionInputData(path, 1, 0, source.getGlyphs(path, 1).size() - 1));

    assertEquals("An algorithm halts.", copied[0]);
  }

  @Test
  void pageWithoutTextHasNoGlyphs() throws IOException {
    final String path =
        PdfTestFiles.write(tempDir.resolve("blank.pdf"), 0, new String[0]).toString();

    assertTrue(source.getGlyphs(path, 1).isEmpty());
  }

  @Test
  void rejectsMissingCorruptAndOutOfRangeInput() throws IOException {
    final Path corrupt = Files.write(tempDir.resolve("bad.pdf"), "not a pdf".getBytes());
    final String good =
        PdfTestFiles.write(tempDir.resolve("good.pdf"), 0, new String[] {"x"}).toString();

    assertThrows(IOException.class,
        () -> source.getPageCount(tempDir.resolve("missing.pdf").toString()));
    assertThrows(IOException.class, () -> source.getPageCount(corrupt.toString()));
    assertThrows(IOException.class, () -> source.renderPage(good, 2, 1f));
  }

  /** Spells glyphs as text, writing '|' for line breaks and '#' for paragraph breaks. */
  private static String spell(final List<TextGlyph> glyphs) {
    final StringBuilder out = new StringBuilder();
    for (TextGlyph glyph : glyphs) {
      switch (glyph.getKind()) {
        case LINE_BREAK:
          out.append('|');
          break;
        case PARAGRAPH_BREAK:
          out.append('#');
          break;
        default:
          out.append(glyph.getText());
          break;
      }
    }
    return out.toString();
  }

  /** The union of all glyph boxes must enclose the dark pixels of the rendered page. */
  private void assertGlyphsMatchInk(final String path) throws IOException {
    final RenderedPage image = source.renderPage(path, 1, 1f);
    int minX = Integer.MAX_VALUE;
    int minY = Integer.MAX_VALUE;
    int maxX = -1;
    int maxY = -1;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        if ((image.getPixels()[y * image.getWidth() + x] & 0xFF) < 128) {
          minX = Math.min(minX, x);
          maxX = Math.max(maxX, x);
          minY = Math.min(minY, y);
          maxY = Math.max(maxY, y);
        }
      }
    }
    Rectangle2D boxes = null;
    for (TextGlyph glyph : source.getGlyphs(path, 1)) {
      if (glyph.getKind() == TextGlyph.Kind.CHAR) {
        final Rectangle2D box = new Rectangle2D.Double(
            glyph.getX(), glyph.getY(), glyph.getWidth(), glyph.getHeight());
        if (boxes == null) {
          boxes = box;
        } else {
          boxes.add(box);
        }
      }
    }
    final double inkLeft = minX / (double) image.getWidth();
    final double inkRight = (maxX + 1) / (double) image.getWidth();
    final double inkTop = minY / (double) image.getHeight();
    final double inkBottom = (maxY + 1) / (double) image.getHeight();
    assertTrue(boxes.getMinX() <= inkLeft + INK_TOLERANCE, "left " + boxes + " vs " + inkLeft);
    assertTrue(boxes.getMaxX() >= inkRight - INK_TOLERANCE, "right " + boxes + " vs " + inkRight);
    assertTrue(boxes.getMinY() <= inkTop + INK_TOLERANCE, "top " + boxes + " vs " + inkTop);
    assertTrue(boxes.getMaxY() >= inkBottom - INK_TOLERANCE,
        "bottom " + boxes + " vs " + inkBottom);
    assertTrue(Math.abs(boxes.getMinX() - inkLeft) < 2 * INK_TOLERANCE, "boxes too wide");
    assertTrue(Math.abs(boxes.getMinY() - inkTop) < 2 * INK_TOLERANCE, "boxes too tall");
  }
}
