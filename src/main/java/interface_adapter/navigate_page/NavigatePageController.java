package interface_adapter.navigate_page;

import use_case.navigate_page.NavigatePageInputBoundary;
import use_case.navigate_page.NavigatePageInputData;
import use_case.navigate_page.NavigatePageInputData.ZoomChange;

/** Turns page and zoom actions from the viewer into navigate page requests. */
public final class NavigatePageController {
  /** Use case input boundary. */
  private final NavigatePageInputBoundary inputBoundary;

  /**
   * Creates the controller.
   *
   * @param boundary the navigate page use case
   */
  public NavigatePageController(final NavigatePageInputBoundary boundary) {
    this.inputBoundary = boundary;
  }

  /**
   * Shows the requested page, keeping the current zoom (or fit-to-width).
   *
   * @param request the viewer's state and requested page
   */
  public void showPage(final NavigatePageControllerRequest request) {
    navigate(request, ZoomChange.KEEP);
  }

  /**
   * Shows the requested page one zoom step larger.
   *
   * @param request the viewer's state and requested page
   */
  public void zoomIn(final NavigatePageControllerRequest request) {
    navigate(request, ZoomChange.IN);
  }

  /**
   * Shows the requested page one zoom step smaller.
   *
   * @param request the viewer's state and requested page
   */
  public void zoomOut(final NavigatePageControllerRequest request) {
    navigate(request, ZoomChange.OUT);
  }

  /**
   * Shows the requested page fitted to the available width.
   *
   * @param request the viewer's state and requested page
   */
  public void fitToWidth(final NavigatePageControllerRequest request) {
    navigate(request, ZoomChange.FIT_WIDTH);
  }

  private void navigate(final NavigatePageControllerRequest request, final ZoomChange change) {
    inputBoundary.navigate(
        new NavigatePageInputData(
            request.getFilePath(),
            request.getPageCount(),
            request.getPage(),
            change,
            request.getCurrentZoom(),
            request.isFitWidth(),
            request.getAvailableWidth(),
            request.getDeviceScale()));
  }
}
