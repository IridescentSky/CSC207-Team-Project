package use_case.import_pdf;

import java.io.IOException;

/** Reads facts about a PDF file. Keeps the PDF library out of the use case. */
public interface ImportPdfFileDataAccessInterface {
  /**
   * Opens the PDF and counts its pages.
   *
   * @param filePath the PDF file path
   * @return the number of pages
   * @throws IOException if the file is missing, unreadable, encrypted or not a valid PDF
   */
  int getPageCount(String filePath) throws IOException;
}
