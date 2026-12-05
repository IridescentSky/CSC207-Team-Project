package use_case.import_pdf;

import entity.PdfDocument;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

/** Validates a selected PDF, registers it as a document and presents the result. */
public final class ImportPdfInteractor implements ImportPdfInputBoundary {
  /** File extension accepted by the importer. */
  private static final String PDF_EXTENSION = ".pdf";

  /** Persistence for documents. */
  private final ImportPdfDataAccessInterface documentDataAccess;
  /** Reader that opens PDF files. */
  private final ImportPdfFileDataAccessInterface pdfFileAccess;
  /** Output boundary used to present results. */
  private final ImportPdfOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param dataAccess document persistence
   * @param reader access to PDF files
   * @param outputBoundary output boundary
   */
  public ImportPdfInteractor(
      final ImportPdfDataAccessInterface dataAccess,
      final ImportPdfFileDataAccessInterface reader,
      final ImportPdfOutputBoundary outputBoundary) {
    this.documentDataAccess = dataAccess;
    this.pdfFileAccess = reader;
    this.output = outputBoundary;
  }

  @Override
  public void importPdf(final ImportPdfInputData inputData) {
    final String path = inputData.getFilePath();
    if (path == null || path.trim().isEmpty()) {
      output.prepareFailView("No file was selected.");
      return;
    }
    final String fileName = fileName(path);
    if (!fileName.toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION)) {
      output.prepareFailView("\"" + fileName + "\" is not a PDF file.");
      return;
    }

    final int pageCount;
    try {
      pageCount = pdfFileAccess.getPageCount(path);
    } catch (IOException | RuntimeException exception) {
      output.prepareFailView("Could not open \"" + fileName + "\": " + describe(exception));
      return;
    }
    if (pageCount < 1) {
      output.prepareFailView("\"" + fileName + "\" has no pages.");
      return;
    }

    try {
      final PdfDocument existing = documentDataAccess.findByPath(path);
      final boolean reopened = existing != null;
      final String id = reopened ? existing.getId() : UUID.randomUUID().toString();
      final String title = reopened ? existing.getTitle() : titleOf(fileName);
      final PdfDocument document = new PdfDocument(id, title, path, pageCount);
      documentDataAccess.save(document);
      output.prepareSuccessView(
          new ImportPdfOutputData(id, title, path, pageCount, reopened));
    } catch (RuntimeException exception) {
      output.prepareFailView("Could not save \"" + fileName + "\": " + describe(exception));
    }
  }

  private static String fileName(final String path) {
    final int separator = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
    return path.substring(separator + 1);
  }

  private static String titleOf(final String fileName) {
    final String title = fileName.substring(0, fileName.length() - PDF_EXTENSION.length());
    return title.trim().isEmpty() ? fileName : title;
  }

  private static String describe(final Exception exception) {
    final String message = exception.getMessage();
    return message == null || message.isEmpty()
        ? exception.getClass().getSimpleName()
        : message;
  }
}
