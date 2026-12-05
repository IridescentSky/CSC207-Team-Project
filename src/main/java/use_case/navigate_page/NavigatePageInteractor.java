package use_case.navigate_page;

import java.io.IOException;

/**
 * Decides which page to show and at what zoom, then renders it.
 *
 * <ul>
 *   <li>A page outside the document is clamped to the nearest page (extension 2a).</li>
 *   <li>Zooming steps by a fixed factor between a minimum and maximum zoom.</li>
 *   <li>Fit-to-width chooses the zoom that makes the page as wide as the viewer.</li>
 *   <li>The page is rendered at screen resolution, so it stays sharp on scaled displays.</li>
 * </ul>
 */
public final class NavigatePageInteractor implements NavigatePageInputBoundary {
  /** Smallest zoom, in logical pixels per PDF point. */
  static final double MIN_ZOOM = 0.25;
  /** Largest zoom, in logical pixels per PDF point. */
  static final double MAX_ZOOM = 6.0;
  /** Factor applied by one zoom step. */
  static final double ZOOM_STEP = 1.25;

  /** Page sizes and rendering. */
  private final NavigatePageDataAccessInterface pageDataAccess;
  /** Output boundary used to present results. */
  private final NavigatePageOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param dataAccess page sizes and rendering
   * @param outputBoundary output boundary
   */
  public NavigatePageInteractor(
      final NavigatePageDataAccessInterface dataAccess,
      final NavigatePageOutputBoundary outputBoundary) {
    this.pageDataAccess = dataAccess;
    this.output = outputBoundary;
  }

  @Override
  public void navigate(final NavigatePageInputData inputData) {
    final String path = inputData.getFilePath();
    if (path == null || path.trim().isEmpty()) {
      output.prepareFailView("No document is open.");
      return;
    }
    final int pageCount = inputData.getPageCount();
    if (pageCount < 1) {
      output.prepareFailView("The document has no pages.");
      return;
    }
    final int target = inputData.getTargetPage();
    final int page = Math.max(1, Math.min(target, pageCount));
    final String notice =
        page == target
            ? null
            : "There is no page " + target + "; this document has pages 1-" + pageCount + ".";

    final boolean fitWidth = fitsWidth(inputData);
    try {
      final PageSize size = pageDataAccess.getPageSize(path, page);
      final double zoom =
          fitWidth ? fitZoom(size, inputData.getAvailableWidth()) : steppedZoom(inputData);
      final int width = (int) Math.round(size.getWidth() * zoom);
      final int height = (int) Math.round(size.getHeight() * zoom);
      final float scale = (float) (zoom * Math.max(1.0, inputData.getDeviceScale()));
      final RenderedPage image = pageDataAccess.renderPage(path, page, scale);
      output.prepareSuccessView(
          new NavigatePageOutputData(
              path,
              page,
              pageCount,
              zoom,
              fitWidth,
              width,
              height,
              image,
              fitWidth ? inputData.getAvailableWidth() : -1,
              notice));
      if (page < pageCount) {
        prepareQuietly(path, page + 1, scale);
      }
    } catch (IOException | RuntimeException exception) {
      output.prepareFailView("Could not show page " + page + ": " + exception.getMessage());
    }
  }

  /** Asks for the next page ahead of time; a failure there must not affect this page. */
  private void prepareQuietly(final String path, final int page, final float scale) {
    try {
      pageDataAccess.preparePage(path, page, scale);
    } catch (RuntimeException ignored) {
      // Preparing is only an optimisation; the page will be rendered when requested.
    }
  }

  private static boolean fitsWidth(final NavigatePageInputData inputData) {
    switch (inputData.getZoomChange()) {
      case FIT_WIDTH:
        return true;
      case KEEP:
        return inputData.isFitWidth();
      default:
        return false;
    }
  }

  private static double steppedZoom(final NavigatePageInputData inputData) {
    final double current = inputData.getCurrentZoom() > 0 ? inputData.getCurrentZoom() : 1.0;
    switch (inputData.getZoomChange()) {
      case IN:
        return clamp(current * ZOOM_STEP);
      case OUT:
        return clamp(current / ZOOM_STEP);
      default:
        return clamp(current);
    }
  }

  private static double fitZoom(final PageSize size, final int availableWidth) {
    return availableWidth > 0 ? clamp(availableWidth / size.getWidth()) : 1.0;
  }

  private static double clamp(final double zoom) {
    return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
  }
}
