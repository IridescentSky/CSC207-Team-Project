package use_case.navigate_page;

/** Output data describing the page to display. */
public final class NavigatePageOutputData {
  /** Path of the PDF. */
  private final String filePath;
  /** One-based page shown. */
  private final int page;
  /** Number of pages. */
  private final int pageCount;
  /** Zoom shown, in logical pixels per PDF point. */
  private final double zoom;
  /** Whether the page is fitted to the available width. */
  private final boolean fitWidth;
  /** Width to display the page at, in logical pixels. */
  private final int displayWidth;
  /** Height to display the page at, in logical pixels. */
  private final int displayHeight;
  /** Rendered page at screen resolution. */
  private final RenderedPage image;
  /** Available width the fit was computed for, in logical pixels. */
  private final int fittedWidth;
  /** Why the requested page was not shown exactly, or null. */
  private final String notice;

  /**
   * Creates the output data.
   *
   * @param path path of the PDF
   * @param shownPage one-based page shown
   * @param pages number of pages
   * @param shownZoom zoom shown
   * @param fittingWidth whether the page is fitted to the width
   * @param width display width in logical pixels
   * @param height display height in logical pixels
   * @param renderedPage rendered page at screen resolution
   * @param widthFitted available width the fit was computed for
   * @param pageNotice why the requested page was not shown exactly, or null
   */
  public NavigatePageOutputData(
      final String path,
      final int shownPage,
      final int pages,
      final double shownZoom,
      final boolean fittingWidth,
      final int width,
      final int height,
      final RenderedPage renderedPage,
      final int widthFitted,
      final String pageNotice) {
    this.filePath = path;
    this.page = shownPage;
    this.pageCount = pages;
    this.zoom = shownZoom;
    this.fitWidth = fittingWidth;
    this.displayWidth = width;
    this.displayHeight = height;
    this.image = renderedPage;
    this.fittedWidth = widthFitted;
    this.notice = pageNotice;
  }

  /** Returns the path of the PDF. */
  public String getFilePath() {
    return filePath;
  }

  /** Returns the one-based page shown. */
  public int getPage() {
    return page;
  }

  /** Returns the number of pages. */
  public int getPageCount() {
    return pageCount;
  }

  /** Returns the zoom shown. */
  public double getZoom() {
    return zoom;
  }

  /** Returns whether the page is fitted to the width. */
  public boolean isFitWidth() {
    return fitWidth;
  }

  /** Returns the display width in logical pixels. */
  public int getDisplayWidth() {
    return displayWidth;
  }

  /** Returns the display height in logical pixels. */
  public int getDisplayHeight() {
    return displayHeight;
  }

  /** Returns the rendered page at screen resolution. */
  public RenderedPage getImage() {
    return image;
  }

  /** Returns the available width the fit was computed for. */
  public int getFittedWidth() {
    return fittedWidth;
  }

  /** Returns why the requested page was not shown exactly, or null. */
  public String getNotice() {
    return notice;
  }
}
