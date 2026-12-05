package use_case.import_pdf;

/** Input boundary for importing a PDF. */
public interface ImportPdfInputBoundary {
  /**
   * Imports the PDF described by the input data.
   *
   * @param inputData the file to import
   */
  void importPdf(ImportPdfInputData inputData);
}
