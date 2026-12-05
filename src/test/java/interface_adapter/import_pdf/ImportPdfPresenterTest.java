package interface_adapter.import_pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.import_pdf.ImportPdfOutputData;

class ImportPdfPresenterTest {
  @Test
  void successWritesDocumentIntoViewModelAndNotifies() {
    final ImportPdfViewModel viewModel = new ImportPdfViewModel();
    final List<Object> events = new ArrayList<>();
    viewModel.addPropertyChangeListener(event -> events.add(event.getNewValue()));

    new ImportPdfPresenter(viewModel)
        .prepareSuccessView(new ImportPdfOutputData("doc-1", "Notes", "/n.pdf", 7, false));

    final ImportPdfViewModelState state = viewModel.getState();
    assertTrue(state.isSuccess());
    assertEquals("doc-1", state.getDocumentId());
    assertEquals("Notes", state.getTitle());
    assertEquals("/n.pdf", state.getFilePath());
    assertEquals(7, state.getPageCount());
    assertEquals("Imported \"Notes\" (7 pages)", state.getMessage());
    assertEquals(1, events.size());
    assertSame(state, events.get(0));
  }

  @Test
  void reopenedSinglePageDocumentSaysSo() {
    final ImportPdfViewModel viewModel = new ImportPdfViewModel();

    new ImportPdfPresenter(viewModel)
        .prepareSuccessView(new ImportPdfOutputData("doc-1", "Sheet", "/s.pdf", 1, true));

    assertEquals("Reopened \"Sheet\" (1 page)", viewModel.getState().getMessage());
  }

  @Test
  void failureClearsDocumentAndKeepsMessage() {
    final ImportPdfViewModel viewModel = new ImportPdfViewModel();

    new ImportPdfPresenter(viewModel).prepareFailView("\"a.txt\" is not a PDF file.");

    final ImportPdfViewModelState state = viewModel.getState();
    assertFalse(state.isSuccess());
    assertEquals("\"a.txt\" is not a PDF file.", state.getMessage());
    assertNull(state.getDocumentId());
    assertNull(state.getFilePath());
  }
}
