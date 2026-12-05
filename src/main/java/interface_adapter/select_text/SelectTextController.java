package interface_adapter.select_text;

import use_case.select_text.CopySelectionInputData;
import use_case.select_text.LoadTextLayerInputData;
import use_case.select_text.SelectTextInputBoundary;

/** Turns page loads and copy requests from the view into use case calls. */
public final class SelectTextController {
  /** Use case input boundary. */
  private final SelectTextInputBoundary inputBoundary;

  /**
   * Creates the controller.
   *
   * @param boundary the select text use case
   */
  public SelectTextController(final SelectTextInputBoundary boundary) {
    this.inputBoundary = boundary;
  }

  /**
   * Loads the selectable text of a page.
   *
   * @param filePath path of the open PDF
   * @param page one-based page number
   */
  public void loadTextLayer(final String filePath, final int page) {
    inputBoundary.loadTextLayer(new LoadTextLayerInputData(filePath, page));
  }

  /**
   * Copies the text between two glyph indexes, inclusive.
   *
   * @param filePath path of the open PDF
   * @param page one-based page number
   * @param anchorIndex index where the selection started
   * @param focusIndex index where the selection ended
   */
  public void copySelection(
      final String filePath, final int page, final int anchorIndex, final int focusIndex) {
    inputBoundary.copySelection(
        new CopySelectionInputData(filePath, page, anchorIndex, focusIndex));
  }
}
