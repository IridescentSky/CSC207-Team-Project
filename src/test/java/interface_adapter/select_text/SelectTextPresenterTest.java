package interface_adapter.select_text;

import interface_adapter.select_text.TextLayerViewModelState.TextBox;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.select_text.CopySelectionOutputData;
import use_case.select_text.TextLayerOutputData;

class SelectTextPresenterTest {
  private final SelectTextViewModel viewModel = new SelectTextViewModel();
  private final SelectTextPresenter presenter = new SelectTextPresenter(viewModel);
  private final List<String> firedProperties = new ArrayList<>();
  private final List<Object> firedValues = new ArrayList<>();

  SelectTextPresenterTest() {
    viewModel.addPropertyChangeListener(event -> {
      firedProperties.add(event.getPropertyName());
      firedValues.add(event.getNewValue());
    });
  }

  @Test
  void textLayerKeepsGlyphOrderAndMarksSelectableBoxes() {
    presenter.prepareTextLayerView(
        new TextLayerOutputData(
            "/a.pdf",
            2,
            Arrays.asList(
                new TextLayerOutputData.GlyphBox(0.1, 0.2, 0.03, 0.04, true, false),
                new TextLayerOutputData.GlyphBox(0, 0, 0, 0, false, false),
                new TextLayerOutputData.GlyphBox(0, 0, 0, 0, false, true))));

    assertEquals(Arrays.asList(SelectTextViewModel.TEXT_LAYER_PROPERTY), firedProperties);
    final TextLayerViewModelState state = viewModel.getTextLayer();
    assertEquals("/a.pdf", state.getFilePath());
    assertEquals(2, state.getPage());
    assertEquals(3, state.getBoxes().size());
    final TextBox first = state.getBoxes().get(0);
    assertEquals(0.1, first.getX());
    assertEquals(0.2, first.getY());
    assertEquals(0.03, first.getWidth());
    assertEquals(0.04, first.getHeight());
    assertTrue(first.isSelectable());
    assertFalse(state.getBoxes().get(1).isSelectable());
    assertTrue(state.getBoxes().get(2).isLineBreak());
    assertTrue(state.hasSelectableText());
  }

  @Test
  void copiedTextAndErrorsArePublishedAsSeparateProperties() {
    presenter.prepareCopyView(new CopySelectionOutputData("hello"));
    presenter.prepareFailView("No document is open.");

    assertEquals(
        Arrays.asList(SelectTextViewModel.COPIED_TEXT_PROPERTY, SelectTextViewModel.ERROR_PROPERTY),
        firedProperties);
    assertEquals(Arrays.asList("hello", "No document is open."), firedValues);
  }
}
