package use_case.navigate_page;

/** Input boundary for showing a page. */
public interface NavigatePageInputBoundary {
  /**
   * Shows the requested page at the requested zoom.
   *
   * @param inputData the page, zoom request and viewer size
   */
  void navigate(NavigatePageInputData inputData);
}
