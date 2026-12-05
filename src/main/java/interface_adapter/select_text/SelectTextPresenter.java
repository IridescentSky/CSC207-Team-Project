package interface_adapter.select_text;

import interface_adapter.select_text.TextLayerViewModelState.TextBox;
import java.util.ArrayList;
import java.util.List;
import use_case.select_text.CopySelectionOutputData;
import use_case.select_text.SelectTextOutputBoundary;
import use_case.select_text.TextLayerOutputData;

/** Writes select text results into the view model. */
public final class SelectTextPresenter implements SelectTextOutputBoundary {
  /** View model updated by this presenter. */
  private final SelectTextViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param selectTextViewModel the view model to update
   */
  public SelectTextPresenter(final SelectTextViewModel selectTextViewModel) {
    this.viewModel = selectTextViewModel;
  }

  @Override
  public void prepareTextLayerView(final TextLayerOutputData outputData) {
    final List<TextBox> boxes = new ArrayList<>(outputData.getGlyphs().size());
    for (TextLayerOutputData.GlyphBox glyph : outputData.getGlyphs()) {
      boxes.add(
          new TextBox(
              glyph.getX(),
              glyph.getY(),
              glyph.getWidth(),
              glyph.getHeight(),
              glyph.isSelectable(),
              glyph.isLineBreak()));
    }
    viewModel.setTextLayer(
        new TextLayerViewModelState(outputData.getFilePath(), outputData.getPage(), boxes));
  }

  @Override
  public void prepareCopyView(final CopySelectionOutputData outputData) {
    viewModel.publishCopiedText(outputData.getText());
  }

  @Override
  public void prepareFailView(final String error) {
    viewModel.publishError(error == null ? "Could not select text." : error);
  }
}
