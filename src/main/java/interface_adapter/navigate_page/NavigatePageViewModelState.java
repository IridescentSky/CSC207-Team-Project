package interface_adapter.navigate_page;

/** Immutable snapshot of the page the viewer should display. */
public final class NavigatePageViewModelState {
  /** Whether a page was produced. */
  private final boolean success;
  /** Status or error message. */
  private final String message;
  /** Path of the PDF, or null on failure. */
  private final String filePath;
  /** One-based page shown, or 0 on failure. */
  private final int page;
  /** Number of pages, or 0 on failure. */
  private final int pageCount;
  /** Zoom shown. */
  private final double zoom;
  /** Whether the page is fitted to the width. */
  private final boolean fitWidth;
  /** Available width the fit was computed for, or -1. */
  private final int fittedWidth;
  /** Display width in logical pixels. */
  private final int displayWidth;
  /** Display height in logical pixels. */
  private final int displayHeight;
  /** Image width in pixels. */
  private final int imageWidth;
  /** Image height in pixels. */
  private final int imageHeight;
  /** Packed 0xRRGGBB pixels, row by row, or null on failure; read-only. */
  private final int[] pixels;

  /**
   * Creates a snapshot.
   *
   * @param succeeded whether a page was produced
   * @param statusMessage status or error message
   * @param path path of the PDF
   * @param shownPage one-based page shown
   * @param pages number of pages
   * @param shownZoom zoom shown
   * @param fittingWidth whether the page is fitted to the width
   * @param widthFitted available width the fit was computed for, or -1
   * @param width display width in logical pixels
   * @param height display height in logical pixels
   * @param pixelWidth image width in pixels
   * @param pixelHeight image height in pixels
   * @param rgbPixels packed 0xRRGGBB pixels, row by row
   */
  public NavigatePageViewModelState(
      final boolean succeeded,
      final String statusMessage,
      final String path,
      final int shownPage,
      final int pages,
      final double shownZoom,
      final boolean fittingWidth,
      final int widthFitted,
      final int width,
      final int height,
      final int pixelWidth,
      final int pixelHeight,
      final int[] rgbPixels) {
    this.success = succeeded;
    this.message = statusMessage;
    this.filePath = path;
    this.page = shownPage;
    this.pageCount = pages;
    this.zoom = shownZoom;
    this.fitWidth = fittingWidth;
    this.fittedWidth = widthFitted;
    this.displayWidth = width;
    this.displayHeight = height;
    this.imageWidth = pixelWidth;
    this.imageHeight = pixelHeight;
    this.pixels = rgbPixels;
  }

  /**
   * Creates a failure snapshot.
   *
   * @param error the error message
   * @return the state
   */
  public static NavigatePageViewModelState failure(final String error) {
    return new NavigatePageViewModelState(
        false, error, null, 0, 0, 1.0, true, -1, 0, 0, 0, 0, null);
  }

  /** Returns whether a page was produced. */
  public boolean isSuccess() {
    return success;
  }

  /** Returns the status or error message. */
  public String getMessage() {
    return message;
  }

  /** Returns the path of the PDF, or null on failure. */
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

  /** Returns the available width the fit was computed for, or -1. */
  public int getFittedWidth() {
    return fittedWidth;
  }

  /** Returns the display width in logical pixels. */
  public int getDisplayWidth() {
    return displayWidth;
  }

  /** Returns the display height in logical pixels. */
  public int getDisplayHeight() {
    return displayHeight;
  }

  /** Returns the image width in pixels. */
  public int getImageWidth() {
    return imageWidth;
  }

  /** Returns the image height in pixels. */
  public int getImageHeight() {
    return imageHeight;
  }

  /** Returns the packed 0xRRGGBB pixels, row by row; do not modify. */
  public int[] getPixels() {
    return pixels;
  }
}
