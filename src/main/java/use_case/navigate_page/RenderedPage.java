package use_case.navigate_page;

/**
 * A rendered page as plain pixels, so no imaging library crosses the layers. Pixels are
 * packed 0xRRGGBB values in rows from the top-left. The array is shared, not copied:
 * treat it as read-only.
 */
public final class RenderedPage {
  /** Width in pixels. */
  private final int width;
  /** Height in pixels. */
  private final int height;
  /** Packed RGB pixels, row by row. */
  private final int[] pixels;

  /**
   * Creates a rendered page.
   *
   * @param pixelWidth width in pixels
   * @param pixelHeight height in pixels
   * @param rgbPixels packed 0xRRGGBB pixels, row by row
   */
  public RenderedPage(final int pixelWidth, final int pixelHeight, final int[] rgbPixels) {
    if (pixelWidth < 1 || pixelHeight < 1) {
      throw new IllegalArgumentException("image size must be positive");
    }
    if (rgbPixels == null || rgbPixels.length < pixelWidth * pixelHeight) {
      throw new IllegalArgumentException("not enough pixels for the image size");
    }
    this.width = pixelWidth;
    this.height = pixelHeight;
    this.pixels = rgbPixels;
  }

  /** Returns the width in pixels. */
  public int getWidth() {
    return width;
  }

  /** Returns the height in pixels. */
  public int getHeight() {
    return height;
  }

  /** Returns the packed 0xRRGGBB pixels, row by row; do not modify. */
  public int[] getPixels() {
    return pixels;
  }
}
