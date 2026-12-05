package use_case.select_text;

import entity.TextGlyph;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Loads page text layers and turns a selected glyph range into clean plain text. */
public final class SelectTextInteractor implements SelectTextInputBoundary {
  /** Source of positioned page text. */
  private final SelectTextDataAccessInterface textDataAccess;
  /** Output boundary used to present results. */
  private final SelectTextOutputBoundary output;
  /** Rules that turn raw glyphs into clean text. */
  private final SelectedTextFormatter formatter = new SelectedTextFormatter();

  /**
   * Creates the interactor.
   *
   * @param dataAccess source of positioned page text
   * @param outputBoundary output boundary
   */
  public SelectTextInteractor(
      final SelectTextDataAccessInterface dataAccess,
      final SelectTextOutputBoundary outputBoundary) {
    this.textDataAccess = dataAccess;
    this.output = outputBoundary;
  }

  @Override
  public void loadTextLayer(final LoadTextLayerInputData inputData) {
    final List<TextGlyph> glyphs = readGlyphs(inputData.getFilePath(), inputData.getPage());
    if (glyphs == null) {
      return;
    }
    final List<TextLayerOutputData.GlyphBox> boxes = new ArrayList<>(glyphs.size());
    for (TextGlyph glyph : glyphs) {
      boxes.add(
          new TextLayerOutputData.GlyphBox(
              glyph.getX(),
              glyph.getY(),
              glyph.getWidth(),
              glyph.getHeight(),
              glyph.hasBox(),
              glyph.isBreak()));
    }
    output.prepareTextLayerView(
        new TextLayerOutputData(inputData.getFilePath(), inputData.getPage(), boxes));
  }

  @Override
  public void copySelection(final CopySelectionInputData inputData) {
    final List<TextGlyph> glyphs = readGlyphs(inputData.getFilePath(), inputData.getPage());
    if (glyphs == null) {
      return;
    }
    if (glyphs.isEmpty()) {
      output.prepareFailView("This page has no selectable text. It may be a scanned image.");
      return;
    }
    final int last = glyphs.size() - 1;
    final int from = clamp(Math.min(inputData.getAnchorIndex(), inputData.getFocusIndex()), last);
    final int to = clamp(Math.max(inputData.getAnchorIndex(), inputData.getFocusIndex()), last);
    final String text = formatter.format(glyphs.subList(from, to + 1));
    if (text.isEmpty()) {
      output.prepareFailView("Nothing to copy: the selection contains no text.");
      return;
    }
    output.prepareCopyView(new CopySelectionOutputData(text));
  }

  /** Reads a page's glyphs, presenting a failure and returning null if that is impossible. */
  private List<TextGlyph> readGlyphs(final String filePath, final int page) {
    if (filePath == null || filePath.trim().isEmpty()) {
      output.prepareFailView("No document is open.");
      return null;
    }
    if (page < 1) {
      output.prepareFailView("page must be positive");
      return null;
    }
    try {
      return textDataAccess.getGlyphs(filePath, page);
    } catch (IOException | RuntimeException exception) {
      output.prepareFailView("Could not read the text on page " + page + ": "
          + exception.getMessage());
      return null;
    }
  }

  private static int clamp(final int index, final int last) {
    return Math.max(0, Math.min(index, last));
  }
}
