package data_access;

import java.io.IOException;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.util.Matrix;

/** Builds small PDFs for tests. */
final class PdfTestFiles {
  /** Font size used for generated text. */
  static final float FONT_SIZE = 12f;
  /** Left margin of generated text in points. */
  static final float LEFT = 72f;
  /** Baseline of the first generated line, measured up from the bottom, in points. */
  static final float FIRST_BASELINE = 720f;
  /** Distance between generated lines in points. */
  static final float LEADING = 14f;

  private PdfTestFiles() {}

  /**
   * Writes a PDF with one Letter-sized page per entry, each page showing its lines.
   *
   * @param file where to write the PDF
   * @param rotation the /Rotate value for every page
   * @param pages the lines of each page
   * @return the file
   * @throws IOException if writing fails
   */
  static Path write(final Path file, final int rotation, final String[]... pages)
      throws IOException {
    try (PDDocument document = new PDDocument()) {
      final PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
      for (String[] lines : pages) {
        final PDPage page = new PDPage(PDRectangle.LETTER);
        page.setRotation(rotation);
        document.addPage(page);
        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
          content.beginText();
          content.setFont(font, FONT_SIZE);
          content.setLeading(LEADING);
          content.newLineAtOffset(LEFT, FIRST_BASELINE);
          for (String line : lines) {
            content.showText(line);
            content.newLine();
          }
          content.endText();
        }
      }
      document.save(file.toFile());
    }
    return file;
  }

  /**
   * Writes a one-page PDF whose words are positioned separately with a gap between
   * them and no space characters, the way pdflatex typesets a line.
   *
   * @param file where to write the PDF
   * @param gap horizontal gap between words in points
   * @param words the words of the line
   * @return the file
   * @throws IOException if writing fails
   */
  static Path writeTexStyleLine(final Path file, final float gap, final String... words)
      throws IOException {
    try (PDDocument document = new PDDocument()) {
      final PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
      final PDPage page = new PDPage(PDRectangle.LETTER);
      document.addPage(page);
      try (PDPageContentStream content = new PDPageContentStream(document, page)) {
        content.beginText();
        content.setFont(font, FONT_SIZE);
        float x = LEFT;
        for (String word : words) {
          content.setTextMatrix(Matrix.getTranslateInstance(x, FIRST_BASELINE));
          content.showText(word);
          x += font.getStringWidth(word) / 1000f * FONT_SIZE + gap;
        }
        content.endText();
      }
      document.save(file.toFile());
    }
    return file;
  }

  /**
   * Writes a one-page PDF like a LaTeX landscape page: the page has /Rotate 90 and its
   * text is drawn turned a quarter turn, so it reads upright on screen. The first
   * baseline starts {@link #LEFT} points from the left and {@link #LEFT} plus the font
   * size from the top of the displayed page.
   *
   * @param file where to write the PDF
   * @param lines the lines to show
   * @return the file
   * @throws IOException if writing fails
   */
  static Path writeLandscape(final Path file, final String... lines) throws IOException {
    try (PDDocument document = new PDDocument()) {
      final PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
      final PDPage page = new PDPage(PDRectangle.LETTER);
      page.setRotation(90);
      document.addPage(page);
      try (PDPageContentStream content = new PDPageContentStream(document, page)) {
        content.beginText();
        content.setFont(font, FONT_SIZE);
        content.setLeading(LEADING);
        // Displayed x runs along user-space y; displayed y runs along user-space x.
        content.setTextMatrix(
            Matrix.getRotateInstance(Math.PI / 2, LEFT + FONT_SIZE, LEFT));
        for (String line : lines) {
          content.showText(line);
          content.newLine();
        }
        content.endText();
      }
      document.save(file.toFile());
    }
    return file;
  }
}
