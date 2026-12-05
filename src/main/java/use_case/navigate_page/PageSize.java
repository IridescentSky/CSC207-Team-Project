package use_case.navigate_page;

/** Displayed size of a page in PDF points. */
public final class PageSize {
  /** Width in points. */
  private final double width;
  /** Height in points. */
  private final double height;

  /**
   * Creates a page size.
   *
   * @param widthPoints width in points
   * @param heightPoints height in points
   */
  public PageSize(final double widthPoints, final double heightPoints) {
    if (!(widthPoints > 0) || !(heightPoints > 0)) {
      throw new IllegalArgumentException("page size must be positive");
    }
    this.width = widthPoints;
    this.height = heightPoints;
  }

  /** Returns the width in points. */
  public double getWidth() {
    return width;
  }

  /** Returns the height in points. */
  public double getHeight() {
    return height;
  }
}
