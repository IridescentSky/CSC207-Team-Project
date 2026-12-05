package use_case.navigate_page;

/** Output boundary for the navigate page use case. */
public interface NavigatePageOutputBoundary {
  /**
   * Presents a rendered page.
   *
   * @param outputData the page and how to display it
   */
  void prepareSuccessView(NavigatePageOutputData outputData);

  /**
   * Presents a failure.
   *
   * @param error a message describing the failure
   */
  void prepareFailView(String error);
}
