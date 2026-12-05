package use_case.import_pdf;

/** Output data describing an imported document. */
public final class ImportPdfOutputData {
  /** Document identifier. */
  private final String documentId;
  /** Display title. */
  private final String title;
  /** Path of the PDF file. */
  private final String filePath;
  /** Number of pages. */
  private final int pageCount;
  /** Whether this file had been imported before, so its document id was reused. */
  private final boolean previouslyImported;

  /**
   * Creates the output data.
   *
   * @param id document identifier
   * @param documentTitle display title
   * @param path path of the PDF file
   * @param pages number of pages
   * @param reopened whether the file had been imported before
   */
  public ImportPdfOutputData(
      final String id,
      final String documentTitle,
      final String path,
      final int pages,
      final boolean reopened) {
    this.documentId = id;
    this.title = documentTitle;
    this.filePath = path;
    this.pageCount = pages;
    this.previouslyImported = reopened;
  }

  /** Returns the document identifier. */
  public String getDocumentId() {
    return documentId;
  }

  /** Returns the display title. */
  public String getTitle() {
    return title;
  }

  /** Returns the path of the PDF file. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the number of pages. */
  public int getPageCount() {
    return pageCount;
  }

  /** Returns whether this file had been imported before. */
  public boolean isPreviouslyImported() {
    return previouslyImported;
  }
}
