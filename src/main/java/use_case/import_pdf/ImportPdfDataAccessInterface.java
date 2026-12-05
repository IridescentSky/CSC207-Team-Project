package use_case.import_pdf;

import entity.PdfDocument;

/** Persistence needed by the import PDF use case. */
public interface ImportPdfDataAccessInterface {
  /**
   * Saves a document, replacing any stored document with the same id.
   *
   * @param document the document to save
   */
  void save(PdfDocument document);

  /**
   * Finds a previously imported document by its file path.
   *
   * @param filePath the PDF file path
   * @return the stored document, or null if this path was never imported
   */
  PdfDocument findByPath(String filePath);
}
