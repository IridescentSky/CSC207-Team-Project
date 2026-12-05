package interface_adapter.import_pdf;

import use_case.import_pdf.ImportPdfOutputBoundary;
import use_case.import_pdf.ImportPdfOutputData;

/** Writes import results into the view model. */
public final class ImportPdfPresenter implements ImportPdfOutputBoundary {
  /** View model updated by this presenter. */
  private final ImportPdfViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param importViewModel the view model to update
   */
  public ImportPdfPresenter(final ImportPdfViewModel importViewModel) {
    this.viewModel = importViewModel;
  }

  @Override
  public void prepareSuccessView(final ImportPdfOutputData outputData) {
    final String verb = outputData.isPreviouslyImported() ? "Reopened" : "Imported";
    final int pages = outputData.getPageCount();
    final String message =
        verb + " \"" + outputData.getTitle() + "\" (" + pages + (pages == 1 ? " page)" : " pages)");
    viewModel.setState(
        new ImportPdfViewModelState(
            true,
            message,
            outputData.getDocumentId(),
            outputData.getTitle(),
            outputData.getFilePath(),
            pages));
  }

  @Override
  public void prepareFailView(final String error) {
    viewModel.setState(
        ImportPdfViewModelState.failure(error == null ? "Could not import the PDF." : error));
  }
}
