package view;

import interface_adapter.add_annotation.AddAnnotationController;
import interface_adapter.add_annotation.AddAnnotationControllerPosition;
import interface_adapter.add_annotation.AddAnnotationViewModel;
import interface_adapter.add_annotation.AddAnnotationViewModelState;
import interface_adapter.import_pdf.ImportPdfController;
import interface_adapter.import_pdf.ImportPdfViewModel;
import interface_adapter.import_pdf.ImportPdfViewModelState;
import interface_adapter.navigate_page.NavigatePageController;
import interface_adapter.navigate_page.NavigatePageControllerRequest;
import interface_adapter.navigate_page.NavigatePageViewModel;
import interface_adapter.navigate_page.NavigatePageViewModelState;
import interface_adapter.select_text.SelectTextController;
import interface_adapter.select_text.SelectTextViewModel;
import interface_adapter.select_text.TextLayerViewModelState;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Top-level window: a toolbar on top, a card-switched dashboard/viewer in the centre,
 * the annotation and reference-lookup sidebar on the right, and a status bar.
 *
 * <p>PDF work (importing, rendering, extracting text) is slow and PDFBox documents must
 * not be shared between threads, so all of it runs on one background "pdf-worker"
 * thread. Results come back through view models, whose listeners may therefore fire on
 * that thread; every listener here hops to the Swing event thread before touching the
 * UI. Any controller may be null, in which case the window is a standalone preview.
 */
public final class MainFrame extends JFrame
    implements ToolbarPanel.Actions, AnnotationOverlayPanel.SelectionGestures {
  private static final long serialVersionUID = 1L;
  private static final int WINDOW_WIDTH = 1280;
  private static final int WINDOW_HEIGHT = 820;
  private static final int SIDEBAR_WIDTH = 320;
  private static final String DASHBOARD_CARD = "dashboard";
  private static final String VIEWER_CARD = "viewer";
  private static final String APP_TITLE = "Note Annotator";
  /** Entity-allowed kind for notes created by the user. */
  private static final String MANUAL_KIND = "manual";
  /** Delay before re-fitting the page after the window stops resizing, in ms. */
  private static final int REFIT_DELAY_MS = 200;
  /** Viewport width change, in pixels, that triggers a re-fit. */
  private static final int REFIT_THRESHOLD = 4;

  /** The most recent add request, kept so the success callback can place its marker. */
  private static final class PendingRequest {
    private final int page;
    private final double pageX;
    private final double pageY;
    private final String content;
    private final boolean latex;

    PendingRequest(
        final int pageNumber,
        final double normalizedX,
        final double normalizedY,
        final String text,
        final boolean isLatex) {
      this.page = pageNumber;
      this.pageX = normalizedX;
      this.pageY = normalizedY;
      this.content = text;
      this.latex = isLatex;
    }
  }

  private final CardLayout cardLayout = new CardLayout();
  private final JPanel cardPanel = new JPanel(cardLayout);
  private final ViewerPanel viewerPanel = new ViewerPanel();
  private final ToolbarPanel toolbarPanel = new ToolbarPanel(this);
  private final JLabel statusLabel = new JLabel("Ready");
  private final transient AddAnnotationController annotationController;
  private final transient ImportPdfController importController;
  private final transient NavigatePageController navigateController;
  private final transient SelectTextController selectTextController;

  /** Single thread that does all PDF work. */
  private final transient ExecutorService pdfWorker =
      Executors.newSingleThreadExecutor(
          runnable -> {
            final Thread thread = new Thread(runnable, "pdf-worker");
            thread.setDaemon(true);
            return thread;
          });
  /** Number of the latest page request; older requests are skipped or discarded. */
  private final AtomicInteger pageGeneration = new AtomicInteger();
  /**
   * Number of the page request the pdf-worker is running. The presenter answers on the
   * same thread during that call, so its listener can tell which request it answers.
   */
  private volatile int runningGeneration;
  /** Re-fits the page shortly after the window stops resizing. */
  private final Timer refitTimer = new Timer(REFIT_DELAY_MS, event -> refitIfNeeded());

  private AnnotationSidebarPanel sidebarPanel;
  private File lastDirectory;
  private String documentId;
  private String documentTitle;
  private String filePath;
  private int pageCount;
  /** Page on screen. */
  private int currentPage = 1;
  /** Page most recently asked for, which may still be loading. */
  private int requestedPage = 1;
  /** Zoom on screen, in logical pixels per PDF point. */
  private double zoom = 1.0;
  /** Whether the page on screen is fitted to the window width. */
  private boolean fitWidth = true;
  /** Available width the page on screen was fitted to, or -1. */
  private int fittedWidth = -1;
  private boolean annotationsVisible = true;
  private PendingRequest pendingRequest;

  /** Creates a standalone preview window without a backend. */
  public MainFrame() {
    this(null, null, null, null, null, null, null, null);
  }

  /**
   * Creates the window wired to the use cases.
   *
   * @param addAnnotationController annotation controller, or null
   * @param addAnnotationViewModel annotation view model, or null
   * @param importPdfController import controller, or null
   * @param importPdfViewModel import view model, or null
   * @param pageController navigate page controller, or null
   * @param pageViewModel navigate page view model, or null
   * @param textController text selection controller, or null
   * @param textViewModel text selection view model, or null
   */
  public MainFrame(
      final AddAnnotationController addAnnotationController,
      final AddAnnotationViewModel addAnnotationViewModel,
      final ImportPdfController importPdfController,
      final ImportPdfViewModel importPdfViewModel,
      final NavigatePageController pageController,
      final NavigatePageViewModel pageViewModel,
      final SelectTextController textController,
      final SelectTextViewModel textViewModel) {
    super(APP_TITLE);
    this.annotationController = addAnnotationController;
    this.importController = importPdfController;
    this.navigateController = pageController;
    this.selectTextController = textController;
    if (addAnnotationViewModel != null) {
      addAnnotationViewModel.addPropertyChangeListener(
          event ->
              onEdt(() -> onAnnotationState((AddAnnotationViewModelState) event.getNewValue())));
    }
    if (importPdfViewModel != null) {
      importPdfViewModel.addPropertyChangeListener(
          event -> onEdt(() -> onImportState((ImportPdfViewModelState) event.getNewValue())));
    }
    if (pageViewModel != null) {
      pageViewModel.addPropertyChangeListener(
          event -> {
            final int generation = runningGeneration;
            final NavigatePageViewModelState state =
                (NavigatePageViewModelState) event.getNewValue();
            onEdt(() -> onNavigateState(state, generation));
          });
    }
    if (textViewModel != null) {
      textViewModel.addPropertyChangeListener(event -> onEdt(() -> onSelectTextEvent(event)));
    }
    buildUi();
  }

  private void buildUi() {
    setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    setLayout(new BorderLayout());
    add(toolbarPanel, BorderLayout.NORTH);

    cardPanel.add(
        new DashboardPanel(this::onImportPdf, this::openSelectedDocument), DASHBOARD_CARD);
    cardPanel.add(viewerPanel, VIEWER_CARD);
    add(cardPanel, BorderLayout.CENTER);

    sidebarPanel = new AnnotationSidebarPanel(this::setStatus, this::requestAnnotation);
    sidebarPanel.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
    add(sidebarPanel, BorderLayout.EAST);
    add(statusLabel, BorderLayout.SOUTH);

    final AnnotationOverlayPanel overlay = viewerPanel.getOverlay();
    overlay.setSelectionGestures(this);
    overlay.setMode(AnnotationOverlayPanel.Mode.SELECT_TEXT);
    toolbarPanel.setSelectTextMode(true);
    viewerPanel.bindTextShortcuts(this::copySelection, this::selectAllText);
    refitTimer.setRepeats(false);
    viewerPanel.addViewportResizeListener(refitTimer::restart);

    setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
    setLocationByPlatform(true);
    updatePageControls();
  }

  // ---------------------------------------------------------------- import

  @Override
  public void onImportPdf() {
    if (importController == null) {
      setStatus("PDF import is not wired in this preview.");
      return;
    }
    final JFileChooser chooser = new JFileChooser(lastDirectory);
    chooser.setDialogTitle("Import PDF");
    chooser.setFileFilter(new FileNameExtensionFilter("PDF documents (*.pdf)", "pdf"));
    if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
      return;
    }
    final File file = chooser.getSelectedFile();
    lastDirectory = file.getParentFile();
    setStatus("Opening " + file.getName() + "...");
    final String path = file.getAbsolutePath();
    pdfWorker.execute(() -> importController.importPdf(path));
  }

  private void onImportState(final ImportPdfViewModelState state) {
    setStatus(state.getMessage());
    if (!state.isSuccess()) {
      JOptionPane.showMessageDialog(
          this, state.getMessage(), "Could not import PDF", JOptionPane.ERROR_MESSAGE);
      return;
    }
    documentId = state.getDocumentId();
    documentTitle = state.getTitle();
    filePath = state.getFilePath();
    pageCount = state.getPageCount();
    currentPage = 1;
    requestedPage = 1;
    fitWidth = true;
    fittedWidth = -1;
    pendingRequest = null;
    viewerPanel.getOverlay().clearMarkers();
    viewerPanel.getOverlay().clearPendingPosition();
    viewerPanel.getTextLayer().clear();
    sidebarPanel.clearSavedEntries();
    setTitle(APP_TITLE + " - " + documentTitle);
    cardLayout.show(cardPanel, VIEWER_CARD);
    viewerPanel.getOverlay().setPage(1);
    updatePageControls();
    // Lay out the viewer first so fit-to-width sees its real width.
    SwingUtilities.invokeLater(() -> requestPage(1, ZoomAction.FIT_WIDTH));
  }

  private void openSelectedDocument() {
    if (filePath != null) {
      cardLayout.show(cardPanel, VIEWER_CARD);
    } else {
      setStatus("Reopening saved documents comes with the dashboard use case; use Import PDF.");
    }
  }

  // ------------------------------------------------- page display (UC2)

  /** What a page request does to the zoom. */
  private enum ZoomAction { KEEP, IN, OUT, FIT_WIDTH }

  /**
   * Asks the navigate page use case for a page on the pdf-worker thread. Requests that
   * are superseded before they start are skipped.
   */
  private void requestPage(final int page, final ZoomAction action) {
    if (filePath == null || navigateController == null) {
      return;
    }
    requestedPage = page;
    final int generation = pageGeneration.incrementAndGet();
    final NavigatePageControllerRequest request =
        new NavigatePageControllerRequest(
            filePath,
            pageCount,
            page,
            zoom,
            fitWidth,
            viewerPanel.getAvailablePageWidth(),
            deviceScale());
    pdfWorker.execute(
        () -> {
          if (generation != pageGeneration.get()) {
            return; // The user has already moved on.
          }
          runningGeneration = generation;
          switch (action) {
            case IN:
              navigateController.zoomIn(request);
              break;
            case OUT:
              navigateController.zoomOut(request);
              break;
            case FIT_WIDTH:
              navigateController.fitToWidth(request);
              break;
            default:
              navigateController.showPage(request);
              break;
          }
        });
  }

  private void onNavigateState(final NavigatePageViewModelState state, final int generation) {
    if (generation != pageGeneration.get()) {
      return; // Answer to a request that has since been replaced.
    }
    setStatus(state.getMessage());
    if (!state.isSuccess()) {
      requestedPage = currentPage;
      updatePageControls();
      return;
    }
    if (!state.getFilePath().equals(filePath)) {
      return;
    }
    final boolean pageChanged =
        state.getPage() != currentPage || !viewerPanel.getTextLayer().isLoaded();
    currentPage = state.getPage();
    requestedPage = currentPage;
    zoom = state.getZoom();
    fitWidth = state.isFitWidth();
    fittedWidth = state.getFittedWidth();
    viewerPanel.showPage(
        state.getPixels(),
        state.getImageWidth(),
        state.getImageHeight(),
        state.getDisplayWidth(),
        state.getDisplayHeight());
    updatePageControls();
    if (pageChanged) {
      final AnnotationOverlayPanel overlay = viewerPanel.getOverlay();
      overlay.setPage(currentPage);
      overlay.clearPendingPosition();
      viewerPanel.getTextLayer().clear();
      viewerPanel.scrollToTop();
      loadTextLayer();
    }
  }

  /** Loads the selectable text of the page on screen. Positions are page fractions, so
   * the same text layer stays valid at every zoom. */
  private void loadTextLayer() {
    if (selectTextController == null) {
      return;
    }
    final String path = filePath;
    final int page = currentPage;
    pdfWorker.execute(() -> selectTextController.loadTextLayer(path, page));
  }

  /** Screen pixels per logical pixel, for example 1.5 at 150% Windows display scaling. */
  private double deviceScale() {
    final GraphicsConfiguration configuration = getGraphicsConfiguration();
    if (configuration == null) {
      return 1.0;
    }
    return Math.max(1.0, configuration.getDefaultTransform().getScaleX());
  }

  private void refitIfNeeded() {
    if (fitWidth && filePath != null
        && Math.abs(viewerPanel.getAvailablePageWidth() - fittedWidth) > REFIT_THRESHOLD) {
      requestPage(requestedPage, ZoomAction.KEEP);
    }
  }

  @Override
  public void onPreviousPage() {
    if (filePath != null && requestedPage > 1) {
      requestPage(Math.min(requestedPage, pageCount) - 1, ZoomAction.KEEP);
    }
  }

  @Override
  public void onNextPage() {
    if (filePath != null && requestedPage < pageCount) {
      requestPage(requestedPage + 1, ZoomAction.KEEP);
    }
  }

  @Override
  public void onGoToPage(final int page) {
    if (filePath == null) {
      updatePageControls();
      return;
    }
    requestPage(page, ZoomAction.KEEP);
  }

  @Override
  public void onZoomIn() {
    requestPage(requestedPage, ZoomAction.IN);
  }

  @Override
  public void onZoomOut() {
    requestPage(requestedPage, ZoomAction.OUT);
  }

  @Override
  public void onFitWidth() {
    requestPage(requestedPage, ZoomAction.FIT_WIDTH);
  }

  private void updatePageControls() {
    toolbarPanel.setPageIndicator(filePath == null ? 0 : currentPage, pageCount);
  }

  // -------------------------------------------------------- text selection

  @Override
  public void onSelectTextMode() {
    viewerPanel.getOverlay().setMode(AnnotationOverlayPanel.Mode.SELECT_TEXT);
    setStatus("Select text: drag across text, then press Ctrl+C or right-click > Copy.");
  }

  @Override
  public void onPlaceNoteMode() {
    viewerPanel.getOverlay().setMode(AnnotationOverlayPanel.Mode.PLACE_NOTE);
    viewerPanel.getTextLayer().clearSelection();
    setStatus("Place note: click where the note goes, then type it in the sidebar.");
  }

  @Override
  public void selectionStarted(final double x, final double y) {
    final TextSelectionLayer layer = viewerPanel.getTextLayer();
    if (!layer.isLoaded()) {
      setStatus(filePath == null ? "Import a PDF first." : "The page text is still loading.");
      return;
    }
    if (!layer.hasText()) {
      setStatus("This page has no selectable text. It may be a scanned image.");
      return;
    }
    layer.beginSelection(x, y);
  }

  @Override
  public void selectionDragged(final double x, final double y) {
    viewerPanel.getTextLayer().extendSelection(x, y);
  }

  @Override
  public void selectionFinished() {
    final TextSelectionLayer layer = viewerPanel.getTextLayer();
    if (layer.hasSelection()) {
      setStatus(layer.selectedBoxCount() + " characters selected. Press Ctrl+C to copy.");
    } else {
      layer.clearSelection();
    }
  }

  @Override
  public void contextMenuRequested(final MouseEvent event) {
    final TextSelectionLayer layer = viewerPanel.getTextLayer();
    final JPopupMenu menu = new JPopupMenu();
    final JMenuItem copy = new JMenuItem("Copy");
    copy.setEnabled(layer.hasSelection());
    copy.addActionListener(action -> copySelection());
    final JMenuItem selectAll = new JMenuItem("Select all on this page");
    selectAll.setEnabled(layer.hasText());
    selectAll.addActionListener(action -> selectAllText());
    menu.add(copy);
    menu.add(selectAll);
    menu.show(event.getComponent(), event.getX(), event.getY());
  }

  private void selectAllText() {
    final TextSelectionLayer layer = viewerPanel.getTextLayer();
    if (!layer.hasText()) {
      return;
    }
    if (viewerPanel.getOverlay().getMode() != AnnotationOverlayPanel.Mode.SELECT_TEXT) {
      toolbarPanel.setSelectTextMode(true);
      onSelectTextMode();
    }
    layer.selectAll();
    setStatus("Selected all text on page " + currentPage + ". Press Ctrl+C to copy.");
  }

  private void copySelection() {
    final TextSelectionLayer layer = viewerPanel.getTextLayer();
    if (selectTextController == null || filePath == null) {
      return;
    }
    if (!layer.hasSelection()) {
      setStatus("Nothing selected. Use Select text and drag across some text.");
      return;
    }
    final String path = filePath;
    final int page = currentPage;
    final int anchor = layer.getAnchorIndex();
    final int focus = layer.getFocusIndex();
    pdfWorker.execute(() -> selectTextController.copySelection(path, page, anchor, focus));
  }

  private void onSelectTextEvent(final PropertyChangeEvent event) {
    switch (event.getPropertyName()) {
      case SelectTextViewModel.TEXT_LAYER_PROPERTY: {
        final TextLayerViewModelState state = (TextLayerViewModelState) event.getNewValue();
        if (state.getFilePath().equals(filePath) && state.getPage() == currentPage) {
          viewerPanel.getTextLayer().setBoxes(state.getBoxes());
        }
        break;
      }
      case SelectTextViewModel.COPIED_TEXT_PROPERTY: {
        final String text = (String) event.getNewValue();
        try {
          Toolkit.getDefaultToolkit()
              .getSystemClipboard()
              .setContents(new StringSelection(text), null);
          setStatus("Copied " + text.length() + " characters.");
        } catch (IllegalStateException exception) {
          setStatus("The clipboard is busy; try copying again.");
        }
        break;
      }
      case SelectTextViewModel.ERROR_PROPERTY:
        setStatus((String) event.getNewValue());
        break;
      default:
        break;
    }
  }

  // ----------------------------------------------------------- annotations

  private void requestAnnotation(final String content, final boolean latex) {
    if (annotationController == null) {
      setStatus("Annotation backend is not wired in this preview.");
      return;
    }
    if (documentId == null) {
      setStatus("Import a PDF before adding notes.");
      return;
    }
    final AnnotationOverlayPanel overlay = viewerPanel.getOverlay();
    if (!overlay.hasPendingPosition()) {
      setStatus("Choose \"Place note\" and click on the page where the note goes.");
      return;
    }
    final Double x = overlay.getPendingX();
    final Double y = overlay.getPendingY();
    pendingRequest = new PendingRequest(currentPage, x, y, content, latex);
    final AddAnnotationControllerPosition position =
        new AddAnnotationControllerPosition(x, y, null, null);
    annotationController.addAnnotation(
        documentId, currentPage, position, content, MANUAL_KIND, null);
  }

  private void onAnnotationState(final AddAnnotationViewModelState state) {
    setStatus(state.getMessage());
    if (state.isSuccess() && pendingRequest != null) {
      final AnnotationOverlayPanel overlay = viewerPanel.getOverlay();
      overlay.addMarker(
          new AnnotationOverlayPanel.PlacedAnnotation(
              pendingRequest.page,
              pendingRequest.pageX,
              pendingRequest.pageY,
              pendingRequest.content,
              pendingRequest.latex));
      final String prefix = pendingRequest.latex ? "[LaTeX] " : "";
      sidebarPanel.addSavedEntry(prefix + pendingRequest.content);
      sidebarPanel.clearEditor();
      overlay.clearPendingPosition();
      pendingRequest = null;
    }
  }

  @Override
  public void onToggleAnnotations() {
    annotationsVisible = !annotationsVisible;
    viewerPanel.getOverlay().setAnnotationsVisible(annotationsVisible);
    setStatus(annotationsVisible ? "Annotations shown" : "Annotations hidden");
  }

  // ----------------------------------------------------------------- other

  @Override
  public void onSave() {
    setStatus(
        "Annotations are saved to SQLite as they are added; a document-level save comes later");
  }

  @Override
  public void onShowDashboard() {
    cardLayout.show(cardPanel, DASHBOARD_CARD);
    setStatus("[wireframe] Back to the saved-documents dashboard");
  }

  @Override
  public void onDetectReferences() {
    sidebarPanel.showLookupTab();
    setStatus("[wireframe] Detect references will extract lemma/footnote/citation markers");
  }

  @Override
  public void onLookupReference() {
    sidebarPanel.showLookupTab();
    setStatus("[wireframe] Look up will call the external reference API");
  }

  private void setStatus(final String message) {
    statusLabel.setText(message);
  }

  private static void onEdt(final Runnable action) {
    if (SwingUtilities.isEventDispatchThread()) {
      action.run();
    } else {
      SwingUtilities.invokeLater(action);
    }
  }
}
