package data_access;

import entity.TextGlyph;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import use_case.import_pdf.ImportPdfFileDataAccessInterface;
import use_case.navigate_page.NavigatePageDataAccessInterface;
import use_case.navigate_page.PageSize;
import use_case.navigate_page.RenderedPage;
import use_case.select_text.SelectTextDataAccessInterface;

/**
 * PDFBox adapter that keeps the most recently used PDF open, so paging through a
 * document does not re-parse the file. It counts pages for import, renders pages for
 * navigation (keeping the last few in memory), and extracts positioned text for
 * selection.
 *
 * <p>A {@link PDDocument} must not be used by two threads at once, so every public
 * method is synchronized.
 */
public final class PdfBoxDocumentSource
    implements ImportPdfFileDataAccessInterface,
        NavigatePageDataAccessInterface,
        SelectTextDataAccessInterface,
        AutoCloseable {
  /** Rotation, in degrees, at which a page's width and height swap. */
  private static final int QUARTER_TURN = 90;
  /** Number of degrees in a half turn. */
  private static final int HALF_TURN = 180;

  /** Path of the open PDF, or null. */
  private String openPath;
  /** The open PDF, or null. */
  private PDDocument document;
  /** Renderer for the open PDF, or null. */
  private PDFRenderer renderer;
  /** Bits of a packed pixel that hold red, green and blue. */
  private static final int RGB_MASK = 0xFFFFFF;
  /** Rendered pages kept in memory: the current page and its neighbours. */
  private static final int RENDER_CACHE_SIZE = 4;

  /** Extracted glyphs of the open PDF, by one-based page number. */
  private final Map<Integer, List<TextGlyph>> glyphCache = new HashMap<>();
  /** Rendered pages of the open PDF, by page and scale, least recently used first. */
  private final Map<String, RenderedPage> renderCache =
      new LinkedHashMap<String, RenderedPage>(RENDER_CACHE_SIZE, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(final Map.Entry<String, RenderedPage> eldest) {
          return size() > RENDER_CACHE_SIZE;
        }
      };

  /**
   * Opens the PDF afresh, so a file that changed on disk since it was last opened is
   * read again, and counts its pages.
   */
  @Override
  public synchronized int getPageCount(final String filePath) throws IOException {
    closeDocument();
    return open(filePath).getNumberOfPages();
  }

  @Override
  public synchronized PageSize getPageSize(final String filePath, final int page)
      throws IOException {
    final PDPage pdPage = page(filePath, page);
    final PDRectangle cropBox = pdPage.getCropBox();
    if (isSideways(pdPage)) {
      return new PageSize(cropBox.getHeight(), cropBox.getWidth());
    }
    return new PageSize(cropBox.getWidth(), cropBox.getHeight());
  }

  @Override
  public synchronized RenderedPage renderPage(
      final String filePath, final int page, final float scale) throws IOException {
    page(filePath, page);
    final String key = page + "@" + scale;
    RenderedPage rendered = renderCache.get(key);
    if (rendered == null) {
      rendered = toRenderedPage(renderer.renderImage(page - 1, scale, ImageType.RGB));
      renderCache.put(key, rendered);
    }
    return rendered;
  }

  @Override
  public synchronized void preparePage(
      final String filePath, final int page, final float scale) {
    try {
      renderPage(filePath, page, scale);
    } catch (IOException ignored) {
      // Preparing is only a hint; the error will be reported if the page is requested.
    }
  }

  @Override
  public synchronized List<TextGlyph> getGlyphs(final String filePath, final int page)
      throws IOException {
    final PDPage pdPage = page(filePath, page);
    List<TextGlyph> glyphs = glyphCache.get(page);
    if (glyphs == null) {
      glyphs = GlyphCollector.collect(document, pdPage, page);
      glyphCache.put(page, glyphs);
    }
    return glyphs;
  }

  /** Closes the open PDF, if any. */
  @Override
  public synchronized void close() {
    closeDocument();
  }

  /**
   * Takes a rendered RGB image's pixels, without copying them when possible. Java2D may
   * leave the unused top byte set, so it is cleared to honour the 0xRRGGBB format.
   */
  private static RenderedPage toRenderedPage(final BufferedImage image) {
    final int width = image.getWidth();
    final int height = image.getHeight();
    final int[] pixels;
    if (image.getType() == BufferedImage.TYPE_INT_RGB
        && image.getRaster().getDataBuffer() instanceof DataBufferInt) {
      pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    } else {
      pixels = image.getRGB(0, 0, width, height, null, 0, width);
    }
    for (int i = 0; i < pixels.length; i++) {
      pixels[i] &= RGB_MASK;
    }
    return new RenderedPage(width, height, pixels);
  }

  /**
   * Whether a page is displayed rotated by a quarter turn, so its width and height swap.
   *
   * @param pdPage the page
   * @return true for pages rotated 90 or 270 degrees
   */
  static boolean isSideways(final PDPage pdPage) {
    return Math.floorMod(pdPage.getRotation(), HALF_TURN) == QUARTER_TURN;
  }

  private PDPage page(final String filePath, final int page) throws IOException {
    final PDDocument pdf = open(filePath);
    if (page < 1 || page > pdf.getNumberOfPages()) {
      throw new IOException(
          "Page " + page + " is out of range (1-" + pdf.getNumberOfPages() + ")");
    }
    return pdf.getPage(page - 1);
  }

  private PDDocument open(final String filePath) throws IOException {
    if (filePath == null) {
      throw new IOException("No file path given");
    }
    if (document != null && filePath.equals(openPath)) {
      return document;
    }
    closeDocument();
    final File file = new File(filePath);
    if (!file.isFile()) {
      throw new IOException("File not found");
    }
    document = Loader.loadPDF(file);
    renderer = new PDFRenderer(document);
    // Scanned notes are large images; let PDFBox downsample them when zoomed out.
    renderer.setSubsamplingAllowed(true);
    openPath = filePath;
    return document;
  }

  private void closeDocument() {
    glyphCache.clear();
    renderCache.clear();
    renderer = null;
    openPath = null;
    if (document != null) {
      try {
        document.close();
      } catch (IOException ignored) {
        // Nothing useful can be done if closing a read-only document fails.
      }
      document = null;
    }
  }
}
