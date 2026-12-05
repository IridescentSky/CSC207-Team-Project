package interface_adapter.navigate_page;

import use_case.navigate_page.NavigatePageOutputBoundary;
import use_case.navigate_page.NavigatePageOutputData;
import use_case.navigate_page.RenderedPage;

/** Writes the page to display into the view model. */
public final class NavigatePagePresenter implements NavigatePageOutputBoundary {
  /** Percent conversion factor. */
  private static final int PERCENT = 100;

  /** View model updated by this presenter. */
  private final NavigatePageViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param navigateViewModel the view model to update
   */
  public NavigatePagePresenter(final NavigatePageViewModel navigateViewModel) {
    this.viewModel = navigateViewModel;
  }

  @Override
  public void prepareSuccessView(final NavigatePageOutputData outputData) {
    final RenderedPage image = outputData.getImage();
    final String zoomText =
        outputData.isFitWidth()
            ? "fit width (" + Math.round(outputData.getZoom() * PERCENT) + "%)"
            : Math.round(outputData.getZoom() * PERCENT) + "%";
    final String message =
        outputData.getNotice() != null
            ? outputData.getNotice()
            : "Page " + outputData.getPage() + " of " + outputData.getPageCount()
                + ", zoom " + zoomText;
    viewModel.setState(
        new NavigatePageViewModelState(
            true,
            message,
            outputData.getFilePath(),
            outputData.getPage(),
            outputData.getPageCount(),
            outputData.getZoom(),
            outputData.isFitWidth(),
            outputData.getFittedWidth(),
            outputData.getDisplayWidth(),
            outputData.getDisplayHeight(),
            image.getWidth(),
            image.getHeight(),
            image.getPixels()));
  }

  @Override
  public void prepareFailView(final String error) {
    viewModel.setState(
        NavigatePageViewModelState.failure(error == null ? "Could not show the page." : error));
  }
}
