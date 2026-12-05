package use_case.navigate_page;

import java.io.IOException;

/** Reads page sizes and renders pages. Keeps the PDF library out of the use case. */
public interface NavigatePageDataAccessInterface {
  /**
   * Returns the displayed size of a page in PDF points (1/72 inch), after applying the
   * page's crop box and rotation.
   *
   * @param filePath the PDF file path
   * @param page one-based page number
   * @return the page size
   * @throws IOException if the PDF cannot be read
   */
  PageSize getPageSize(String filePath, int page) throws IOException;

  /**
   * Renders a page.
   *
   * @param filePath the PDF file path
   * @param page one-based page number
   * @param scale image pixels per PDF point
   * @return the rendered page
   * @throws IOException if the PDF cannot be read or rendered
   */
  RenderedPage renderPage(String filePath, int page, float scale) throws IOException;

  /**
   * Hints that a page is likely to be requested next, so an implementation may render
   * it ahead of time. Implementations may ignore this.
   *
   * @param filePath the PDF file path
   * @param page one-based page number
   * @param scale image pixels per PDF point
   */
  void preparePage(String filePath, int page, float scale);
}
