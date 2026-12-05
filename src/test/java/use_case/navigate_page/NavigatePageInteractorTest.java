package use_case.navigate_page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.navigate_page.NavigatePageInputData.ZoomChange;

class NavigatePageInteractorTest {
  /** A US Letter page in points. */
  private static final PageSize LETTER = new PageSize(612, 792);

  private final FakePages pages = new FakePages();
  private final RecordingOutput output = new RecordingOutput();
  private final NavigatePageInteractor interactor = new NavigatePageInteractor(pages, output);

  private static NavigatePageInputData request(
      final int page, final ZoomChange change, final double zoom, final boolean fit) {
    return new NavigatePageInputData("/a.pdf", 10, page, change, zoom, fit, 918, 1.0);
  }

  @Test
  void fitWidthChoosesZoomThatFillsTheViewer() {
    interactor.navigate(request(1, ZoomChange.FIT_WIDTH, 1.0, false));

    final NavigatePageOutputData shown = output.success;
    assertEquals(1.5, shown.getZoom(), 1e-9);
    assertTrue(shown.isFitWidth());
    assertEquals(918, shown.getDisplayWidth());
    assertEquals(1188, shown.getDisplayHeight());
    assertEquals(918, shown.getFittedWidth());
    assertEquals(1.5f, pages.renderedScales.get(0), 1e-6);
    assertSame(pages.image, shown.getImage());
    assertNull(shown.getNotice());
  }

  @Test
  void keepRefitsWhenFittingAndKeepsZoomOtherwise() {
    interactor.navigate(request(2, ZoomChange.KEEP, 0.7, true));
    assertEquals(1.5, output.success.getZoom(), 1e-9);

    interactor.navigate(request(2, ZoomChange.KEEP, 0.7, false));
    assertEquals(0.7, output.success.getZoom(), 1e-9);
    assertFalse(output.success.isFitWidth());
    assertEquals(-1, output.success.getFittedWidth());
  }

  @Test
  void zoomStepsFromCurrentZoomAndStaysWithinLimits() {
    interactor.navigate(request(1, ZoomChange.IN, 1.0, true));
    assertEquals(1.25, output.success.getZoom(), 1e-9);
    assertFalse(output.success.isFitWidth());

    interactor.navigate(request(1, ZoomChange.OUT, 1.0, false));
    assertEquals(0.8, output.success.getZoom(), 1e-9);

    interactor.navigate(request(1, ZoomChange.IN, 5.9, false));
    assertEquals(NavigatePageInteractor.MAX_ZOOM, output.success.getZoom(), 1e-9);

    interactor.navigate(request(1, ZoomChange.OUT, 0.26, false));
    assertEquals(NavigatePageInteractor.MIN_ZOOM, output.success.getZoom(), 1e-9);
  }

  @Test
  void rendersAtScreenResolutionOnScaledDisplays() {
    interactor.navigate(new NavigatePageInputData("/a.pdf", 10, 1, ZoomChange.KEEP, 1.0, false, 900, 1.5));

    assertEquals(612, output.success.getDisplayWidth());
    assertEquals(1.5f, pages.renderedScales.get(0), 1e-6);
  }

  @Test
  void clampsOutOfRangePagesAndSaysSo() {
    interactor.navigate(request(42, ZoomChange.KEEP, 1.0, false));
    assertEquals(10, output.success.getPage());
    assertEquals("There is no page 42; this document has pages 1-10.", output.success.getNotice());

    interactor.navigate(request(0, ZoomChange.KEEP, 1.0, false));
    assertEquals(1, output.success.getPage());
  }

  @Test
  void preparesTheNextPageButNotPastTheEnd() {
    interactor.navigate(request(3, ZoomChange.KEEP, 1.0, false));
    assertEquals(List.of(4), pages.prepared);

    pages.prepared.clear();
    interactor.navigate(request(10, ZoomChange.KEEP, 1.0, false));
    assertTrue(pages.prepared.isEmpty());
  }

  @Test
  void failedPreparationDoesNotHideThePage() {
    pages.failPreparing = true;

    interactor.navigate(request(3, ZoomChange.KEEP, 1.0, false));

    assertEquals(3, output.success.getPage());
    assertNull(output.failure);
  }

  @Test
  void reportsUnreadablePageAndMissingDocument() {
    pages.failRendering = true;
    interactor.navigate(request(2, ZoomChange.KEEP, 1.0, false));
    assertNull(output.success);
    assertEquals("Could not show page 2: damaged page", output.failure);

    interactor.navigate(new NavigatePageInputData(null, 10, 1, ZoomChange.KEEP, 1, true, 900, 1));
    assertEquals("No document is open.", output.failure);
  }

  private static final class FakePages implements NavigatePageDataAccessInterface {
    private final RenderedPage image = new RenderedPage(1, 1, new int[] {0xFFFFFF});
    private final List<Float> renderedScales = new ArrayList<>();
    private final List<Integer> prepared = new ArrayList<>();
    private boolean failRendering;
    private boolean failPreparing;

    @Override
    public PageSize getPageSize(final String filePath, final int page) {
      return LETTER;
    }

    @Override
    public RenderedPage renderPage(final String filePath, final int page, final float scale)
        throws IOException {
      if (failRendering) {
        throw new IOException("damaged page");
      }
      renderedScales.add(scale);
      return image;
    }

    @Override
    public void preparePage(final String filePath, final int page, final float scale) {
      if (failPreparing) {
        throw new IllegalStateException("out of memory");
      }
      prepared.add(page);
    }
  }

  private static final class RecordingOutput implements NavigatePageOutputBoundary {
    private NavigatePageOutputData success;
    private String failure;

    @Override
    public void prepareSuccessView(final NavigatePageOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(final String error) {
      failure = error;
    }
  }
}
