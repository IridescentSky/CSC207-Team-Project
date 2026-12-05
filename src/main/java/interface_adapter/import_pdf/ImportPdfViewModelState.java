package interface_adapter.import_pdf;

/** Immutable snapshot of the result of the latest import. */
public final class ImportPdfViewModelState {
  /** Whether the import succeeded. */
  private final boolean success;
  /** Status or error message. */
  private final String message;
  /** Imported document id, or null on failure. */
  private final String documentId;
  /** Imported document title, or null on failure. */
  private final String title;
  /** Imported file path, or null on failure. */
  private final String filePath;
  /** Imported page count, or zero on failure. */
  private final int pageCount;

  /**
   * Creates a state snapshot.
   *
   * @param succeeded whether the import succeeded
   * @param statusMessage status or error message
   * @param id document id, or null on failure
   * @param documentTitle document title, or null on failure
   * @param path file path, or null on failure
   * @param pages page count, or zero on failure
   */
  public ImportPdfViewModelState(
      final boolean succeeded,
      final String statusMessage,
      final String id,
      final String documentTitle,
      final String path,
      final int pages) {
    this.success = succeeded;
    this.message = statusMessage;
    this.documentId = id;
    this.title = documentTitle;
    this.filePath = path;
    this.pageCount = pages;
  }

  /**
   * Creates a failure snapshot.
   *
   * @param error the error message
   * @return the state
   */
  public static ImportPdfViewModelState failure(final String error) {
    return new ImportPdfViewModelState(false, error, null, null, null, 0);
  }

  /** Returns whether the import succeeded. */
  public boolean isSuccess() {
    return success;
  }

  /** Returns the status or error message. */
  public String getMessage() {
    return message;
  }

  /** Returns the document id, or null on failure. */
  public String getDocumentId() {
    return documentId;
  }

  /** Returns the document title, or null on failure. */
  public String getTitle() {
    return title;
  }

  /** Returns the file path, or null on failure. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the page count, or zero on failure. */
  public int getPageCount() {
    return pageCount;
  }
}
