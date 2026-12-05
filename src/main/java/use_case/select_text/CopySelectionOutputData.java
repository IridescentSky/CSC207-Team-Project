package use_case.select_text;

/** Output data holding cleaned text for the clipboard. */
public final class CopySelectionOutputData {
  /** Cleaned plain text. */
  private final String text;

  /**
   * Creates the output data.
   *
   * @param cleanedText cleaned plain text
   */
  public CopySelectionOutputData(final String cleanedText) {
    this.text = cleanedText;
  }

  /** Returns the cleaned plain text. */
  public String getText() {
    return text;
  }
}
