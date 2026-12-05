package use_case.select_text;

/** Output boundary for the select text use case. */
public interface SelectTextOutputBoundary {
  /**
   * Presents the selectable text of a page.
   *
   * @param outputData the page's glyphs in reading order
   */
  void prepareTextLayerView(TextLayerOutputData outputData);

  /**
   * Presents text that is ready to be placed on the clipboard.
   *
   * @param outputData the cleaned text
   */
  void prepareCopyView(CopySelectionOutputData outputData);

  /**
   * Presents a failure.
   *
   * @param error a message describing the failure
   */
  void prepareFailView(String error);
}
