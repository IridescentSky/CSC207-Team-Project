package use_case.select_text;

/** Input data naming the page whose text layer should be loaded. */
public final class LoadTextLayerInputData {
  /** Path of the open PDF. */
  private final String filePath;
  /** One-based page number. */
  private final int page;

  /**
   * Creates the input data.
   *
   * @param path path of the open PDF
   * @param pageNumber one-based page number
   */
  public LoadTextLayerInputData(final String path, final int pageNumber) {
    this.filePath = path;
    this.page = pageNumber;
  }

  /** Returns the path of the open PDF. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the one-based page number. */
  public int getPage() {
    return page;
  }
}
