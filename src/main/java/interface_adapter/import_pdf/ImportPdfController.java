package interface_adapter.import_pdf;

import use_case.import_pdf.ImportPdfInputBoundary;
import use_case.import_pdf.ImportPdfInputData;

/** Turns the user's file choice into an import request. */
public final class ImportPdfController {
  /** Use case input boundary. */
  private final ImportPdfInputBoundary inputBoundary;

  /**
   * Creates the controller.
   *
   * @param boundary the import use case
   */
  public ImportPdfController(final ImportPdfInputBoundary boundary) {
    this.inputBoundary = boundary;
  }

  /**
   * Imports the PDF at the given path.
   *
   * @param filePath absolute path of the selected file
   */
  public void importPdf(final String filePath) {
    inputBoundary.importPdf(new ImportPdfInputData(filePath));
  }
}
