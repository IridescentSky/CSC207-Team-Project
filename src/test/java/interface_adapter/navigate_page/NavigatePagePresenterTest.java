package interface_adapter.navigate_page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import use_case.navigate_page.NavigatePageOutputData;
import use_case.navigate_page.RenderedPage;

class NavigatePagePresenterTest {
  private final NavigatePageViewModel viewModel = new NavigatePageViewModel();
  private final NavigatePagePresenter presenter = new NavigatePagePresenter(viewModel);
  private final int[] pixels = {1, 2, 3, 4, 5, 6};

  private NavigatePageOutputData shown(final boolean fit, final String notice) {
    return new NavigatePageOutputData(
        "/a.pdf", 2, 7, 1.25, fit, 765, 990, new RenderedPage(3, 2, pixels), fit ? 765 : -1,
        notice);
  }

  @Test
  void successCopiesPageIntoStateAndDescribesIt() {
    final int[] fired = new int[1];
    viewModel.addPropertyChangeListener(event -> fired[0]++);

    presenter.prepareSuccessView(shown(false, null));

    final NavigatePageViewModelState state = viewModel.getState();
    assertTrue(state.isSuccess());
    assertEquals("/a.pdf", state.getFilePath());
    assertEquals(2, state.getPage());
    assertEquals(7, state.getPageCount());
    assertEquals(765, state.getDisplayWidth());
    assertEquals(990, state.getDisplayHeight());
    assertEquals(3, state.getImageWidth());
    assertEquals(2, state.getImageHeight());
    assertSame(pixels, state.getPixels());
    assertFalse(state.isFitWidth());
    assertEquals("Page 2 of 7, zoom 125%", state.getMessage());
    assertEquals(1, fired[0]);
  }

  @Test
  void fitWidthAndNoticesChangeTheMessage() {
    presenter.prepareSuccessView(shown(true, null));
    assertEquals("Page 2 of 7, zoom fit width (125%)", viewModel.getState().getMessage());
    assertEquals(765, viewModel.getState().getFittedWidth());

    presenter.prepareSuccessView(shown(false, "There is no page 9; this document has pages 1-7."));
    assertEquals("There is no page 9; this document has pages 1-7.",
        viewModel.getState().getMessage());
  }

  @Test
  void failureHasNoPage() {
    presenter.prepareFailView("Could not show page 2: damaged page");

    assertFalse(viewModel.getState().isSuccess());
    assertEquals("Could not show page 2: damaged page", viewModel.getState().getMessage());
    assertNull(viewModel.getState().getPixels());
  }
}
