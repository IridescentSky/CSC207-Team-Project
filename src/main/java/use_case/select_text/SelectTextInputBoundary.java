package use_case.select_text;

/** Input boundary for selecting and copying page text. */
public interface SelectTextInputBoundary {
  /**
   * Loads the selectable text of a page so the view can highlight a selection.
   *
   * @param inputData the page to load
   */
  void loadTextLayer(LoadTextLayerInputData inputData);

  /**
   * Builds clean plain text from a range of glyphs on a page.
   *
   * @param inputData the page and glyph range
   */
  void copySelection(CopySelectionInputData inputData);
}
