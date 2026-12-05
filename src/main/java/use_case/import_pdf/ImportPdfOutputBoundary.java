package use_case.import_pdf;

/** Output boundary for the import PDF use case. */
public interface ImportPdfOutputBoundary {
  /**
   * Presents a successfully imported document.
   *
   * @param outputData the imported document
   */
  void prepareSuccessView(ImportPdfOutputData outputData);

  /**
   * Presents an import failure.
   *
   * @param error a message describing the failure
   */
  void prepareFailView(String error);
}
