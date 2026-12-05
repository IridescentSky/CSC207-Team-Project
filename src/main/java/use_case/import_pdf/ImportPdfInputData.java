package use_case.import_pdf;

/** Input data for importing a PDF. */
public final class ImportPdfInputData {
  /** Path of the selected file. */
  private final String filePath;

  /**
   * Creates the input data.
   *
   * @param selectedFilePath path of the selected file
   */
  public ImportPdfInputData(final String selectedFilePath) {
    this.filePath = selectedFilePath;
  }

  /** Returns the path of the selected file. */
  public String getFilePath() {
    return filePath;
  }
}
