package use_case.select_text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.TextGlyph;
import entity.TextGlyph.Kind;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class SelectTextInteractorTest {
  /** Glyphs for "ab cd": indexes 0 a, 1 b, 2 space, 3 c, 4 d. */
  private static final List<TextGlyph> PAGE =
      Arrays.asList(
          TextGlyph.character("a", 0.1, 0.1, 0.01, 0.02),
          TextGlyph.character("b", 0.11, 0.1, 0.01, 0.02),
          TextGlyph.separator(Kind.SPACE),
          TextGlyph.character("c", 0.13, 0.1, 0.01, 0.02),
          TextGlyph.character("d", 0.14, 0.1, 0.01, 0.02));

  private final RecordingOutput output = new RecordingOutput();

  @Test
  void loadsTextLayerOfRequestedPage() {
    final int[] requestedPage = new int[1];
    final SelectTextDataAccessInterface gateway = (path, page) -> {
      requestedPage[0] = page;
      return PAGE;
    };

    new SelectTextInteractor(gateway, output)
        .loadTextLayer(new LoadTextLayerInputData("/a.pdf", 3));

    assertEquals(3, requestedPage[0]);
    assertEquals("/a.pdf", output.layer.getFilePath());
    assertEquals(3, output.layer.getPage());
    assertEquals(PAGE.size(), output.layer.getGlyphs().size());
    final TextLayerOutputData.GlyphBox first = output.layer.getGlyphs().get(0);
    assertEquals(0.1, first.getX());
    assertEquals(0.02, first.getHeight());
    assertTrue(first.isSelectable());
    assertFalse(output.layer.getGlyphs().get(2).isSelectable());
    assertNull(output.failure);
  }

  @Test
  void copiesInclusiveRangeInEitherDirection() {
    final SelectTextInteractor interactor = new SelectTextInteractor((path, page) -> PAGE, output);

    interactor.copySelection(new CopySelectionInputData("/a.pdf", 1, 4, 1));

    assertEquals("b cd", output.copied);
  }

  @Test
  void clampsIndexesToPage() {
    new SelectTextInteractor((path, page) -> PAGE, output)
        .copySelection(new CopySelectionInputData("/a.pdf", 1, -5, 99));

    assertEquals("ab cd", output.copied);
  }

  @Test
  void pageWithoutTextReportsScan() {
    new SelectTextInteractor((path, page) -> Collections.emptyList(), output)
        .copySelection(new CopySelectionInputData("/a.pdf", 1, 0, 3));

    assertNull(output.copied);
    assertEquals("This page has no selectable text. It may be a scanned image.", output.failure);
  }

  @Test
  void selectionOfOnlySeparatorsReportsNothingToCopy() {
    new SelectTextInteractor((path, page) -> PAGE, output)
        .copySelection(new CopySelectionInputData("/a.pdf", 1, 2, 2));

    assertNull(output.copied);
    assertEquals("Nothing to copy: the selection contains no text.", output.failure);
  }

  @Test
  void reportsUnreadablePage() {
    final SelectTextDataAccessInterface broken = (path, page) -> {
      throw new IOException("Page 9 is out of range (1-4)");
    };

    new SelectTextInteractor(broken, output).loadTextLayer(new LoadTextLayerInputData("/a.pdf", 9));

    assertNull(output.layer);
    assertEquals("Could not read the text on page 9: Page 9 is out of range (1-4)", output.failure);
  }

  @Test
  void rejectsMissingDocumentAndBadPage() {
    final SelectTextInteractor interactor = new SelectTextInteractor((path, page) -> PAGE, output);

    interactor.loadTextLayer(new LoadTextLayerInputData(null, 1));
    assertEquals("No document is open.", output.failure);

    interactor.copySelection(new CopySelectionInputData("/a.pdf", 0, 0, 1));
    assertEquals("page must be positive", output.failure);
    assertNull(output.copied);
  }

  private static final class RecordingOutput implements SelectTextOutputBoundary {
    private TextLayerOutputData layer;
    private String copied;
    private String failure;

    @Override
    public void prepareTextLayerView(final TextLayerOutputData outputData) {
      layer = outputData;
    }

    @Override
    public void prepareCopyView(final CopySelectionOutputData outputData) {
      copied = outputData.getText();
    }

    @Override
    public void prepareFailView(final String error) {
      failure = error;
    }
  }
}
