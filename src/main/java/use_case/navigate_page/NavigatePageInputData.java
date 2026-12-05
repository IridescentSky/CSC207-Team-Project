package use_case.navigate_page;

/** Input data for showing a page. */
public final class NavigatePageInputData {
  /** How the zoom should change. */
  public enum ZoomChange {
    /** Keep the current zoom; when fitting to width, fit again to the current width. */
    KEEP,
    /** Zoom in one step. */
    IN,
    /** Zoom out one step. */
    OUT,
    /** Fit the page to the available width. */
    FIT_WIDTH
  }

  /** Path of the open PDF. */
  private final String filePath;
  /** Number of pages in the open PDF. */
  private final int pageCount;
  /** Requested one-based page, possibly out of range. */
  private final int targetPage;
  /** How the zoom should change. */
  private final ZoomChange zoomChange;
  /** Zoom currently shown, in logical pixels per PDF point. */
  private final double currentZoom;
  /** Whether the page is currently fitted to the available width. */
  private final boolean fitWidth;
  /** Width available for the page, in logical pixels. */
  private final int availableWidth;
  /** Screen pixels per logical pixel, for example 1.5 at 150% display scaling. */
  private final double deviceScale;

  /**
   * Creates the input data.
   *
   * @param path path of the open PDF
   * @param pages number of pages in the open PDF
   * @param page requested one-based page, possibly out of range
   * @param change how the zoom should change
   * @param zoom zoom currently shown
   * @param fittingWidth whether the page is currently fitted to the width
   * @param width width available for the page, in logical pixels
   * @param scale screen pixels per logical pixel
   */
  public NavigatePageInputData(
      final String path,
      final int pages,
      final int page,
      final ZoomChange change,
      final double zoom,
      final boolean fittingWidth,
      final int width,
      final double scale) {
    this.filePath = path;
    this.pageCount = pages;
    this.targetPage = page;
    this.zoomChange = change;
    this.currentZoom = zoom;
    this.fitWidth = fittingWidth;
    this.availableWidth = width;
    this.deviceScale = scale;
  }

  /** Returns the path of the open PDF. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the number of pages in the open PDF. */
  public int getPageCount() {
    return pageCount;
  }

  /** Returns the requested one-based page. */
  public int getTargetPage() {
    return targetPage;
  }

  /** Returns how the zoom should change. */
  public ZoomChange getZoomChange() {
    return zoomChange;
  }

  /** Returns the zoom currently shown. */
  public double getCurrentZoom() {
    return currentZoom;
  }

  /** Returns whether the page is currently fitted to the width. */
  public boolean isFitWidth() {
    return fitWidth;
  }

  /** Returns the width available for the page, in logical pixels. */
  public int getAvailableWidth() {
    return availableWidth;
  }

  /** Returns screen pixels per logical pixel. */
  public double getDeviceScale() {
    return deviceScale;
  }
}
