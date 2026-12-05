package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

/** Top toolbar grouping the wireframe actions into document, navigation and reference groups. */
public final class ToolbarPanel extends JPanel {
  private static final long serialVersionUID = 1L;

  /** Callbacks invoked when the user activates a toolbar control. */
  public interface Actions {
    /** Called when the user asks to import a PDF. */
    default void onImportPdf() {}

    /** Called when the user asks to save the current document. */
    default void onSave() {}

    /** Called when the user asks to return to the dashboard. */
    default void onShowDashboard() {}

    /** Called when the user asks for the previous page. */
    default void onPreviousPage() {}

    /** Called when the user asks for the next page. */
    default void onNextPage() {}

    /**
     * Called when the user types a page number.
     *
     * @param page the requested one-based page, possibly out of range
     */
    default void onGoToPage(int page) {}

    /** Called when the user asks to fit the page to the window width. */
    default void onFitWidth() {}

    /** Called when the user switches to selecting text. */
    default void onSelectTextMode() {}

    /** Called when the user switches to placing notes. */
    default void onPlaceNoteMode() {}

    /** Called when the user asks to zoom in. */
    default void onZoomIn() {}

    /** Called when the user asks to zoom out. */
    default void onZoomOut() {}

    /** Called when the user toggles annotation visibility. */
    default void onToggleAnnotations() {}

    /** Called when the user asks to detect reference markers. */
    default void onDetectReferences() {}

    /** Called when the user asks to look up a reference. */
    default void onLookupReference() {}
  }

  /** Width of the page number field in columns. */
  private static final int PAGE_FIELD_COLUMNS = 3;

  /** Editable current page number. */
  private final JTextField pageField = new JTextField("-", PAGE_FIELD_COLUMNS);
  /** Total page count. */
  private final JLabel pageTotalLabel = new JLabel("/ -");
  /** Toggle for text selection mode. */
  private final JToggleButton selectTextToggle = new JToggleButton("Select text", true);
  /** Toggle for note placement mode. */
  private final JToggleButton placeNoteToggle = new JToggleButton("Place note");
  /** Last page indicator, restored when the user types something that is not a number. */
  private String shownPage = "-";

  /**
   * Builds the toolbar.
   *
   * @param actions the sink for toolbar events
   */
  public ToolbarPanel(final Actions actions) {
    // Two rows, so every control stays visible on a laptop-sized window.
    setLayout(new BorderLayout());
    final JPanel documentRow = new JPanel(new BorderLayout());
    documentRow.add(buildDocumentGroup(actions), BorderLayout.WEST);
    documentRow.add(buildReferenceGroup(actions), BorderLayout.EAST);
    add(documentRow, BorderLayout.NORTH);
    add(buildNavigationGroup(actions), BorderLayout.SOUTH);
  }

  private JPanel buildDocumentGroup(final Actions actions) {
    final JPanel group = new JPanel(new FlowLayout(FlowLayout.LEFT));
    final JButton dashboard = new JButton("Dashboard");
    dashboard.addActionListener(event -> actions.onShowDashboard());
    final JButton importPdf = new JButton("Import PDF");
    importPdf.addActionListener(event -> actions.onImportPdf());
    final JButton save = new JButton("Save");
    save.addActionListener(event -> actions.onSave());
    group.add(dashboard);
    group.add(importPdf);
    group.add(save);
    return group;
  }

  private JPanel buildNavigationGroup(final Actions actions) {
    final JPanel group = new JPanel(new FlowLayout(FlowLayout.CENTER));
    final JButton previous = new JButton("< Prev");
    previous.addActionListener(event -> actions.onPreviousPage());
    final JButton next = new JButton("Next >");
    next.addActionListener(event -> actions.onNextPage());
    final JButton zoomOut = new JButton("Zoom -");
    zoomOut.addActionListener(event -> actions.onZoomOut());
    final JButton zoomIn = new JButton("Zoom +");
    zoomIn.addActionListener(event -> actions.onZoomIn());
    final JButton fitWidth = new JButton("Fit width");
    fitWidth.addActionListener(event -> actions.onFitWidth());
    pageField.setHorizontalAlignment(JTextField.CENTER);
    pageField.setToolTipText("Type a page number and press Enter");
    pageField.addActionListener(event -> submitPage(actions));
    group.add(previous);
    group.add(new JLabel("Page"));
    group.add(pageField);
    group.add(pageTotalLabel);
    group.add(next);
    group.add(zoomOut);
    group.add(zoomIn);
    group.add(fitWidth);
    final ButtonGroup modes = new ButtonGroup();
    modes.add(selectTextToggle);
    modes.add(placeNoteToggle);
    selectTextToggle.setToolTipText("Drag across text to select it, then press Ctrl+C");
    placeNoteToggle.setToolTipText("Click on the page to choose where a note goes");
    selectTextToggle.addActionListener(event -> actions.onSelectTextMode());
    placeNoteToggle.addActionListener(event -> actions.onPlaceNoteMode());
    group.add(selectTextToggle);
    group.add(placeNoteToggle);
    return group;
  }

  private JPanel buildReferenceGroup(final Actions actions) {
    final JPanel group = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    final JButton toggle = new JButton("Show/Hide notes");
    toggle.addActionListener(event -> actions.onToggleAnnotations());
    final JButton detect = new JButton("Detect references");
    detect.addActionListener(event -> actions.onDetectReferences());
    final JButton lookup = new JButton("Look up");
    lookup.addActionListener(event -> actions.onLookupReference());
    group.add(toggle);
    group.add(detect);
    group.add(lookup);
    return group;
  }

  /**
   * Updates the page indicator.
   *
   * @param page the current one-based page, or 0 when no document is open
   * @param pageCount the number of pages, or 0 when no document is open
   */
  public void setPageIndicator(final int page, final int pageCount) {
    shownPage = page > 0 ? Integer.toString(page) : "-";
    pageField.setText(shownPage);
    pageTotalLabel.setText("/ " + (pageCount > 0 ? Integer.toString(pageCount) : "-"));
  }

  /**
   * Shows which interaction mode is active, without firing the mode actions.
   *
   * @param selectText true for text selection, false for note placement
   */
  public void setSelectTextMode(final boolean selectText) {
    selectTextToggle.setSelected(selectText);
    placeNoteToggle.setSelected(!selectText);
  }

  private void submitPage(final Actions actions) {
    final String text = pageField.getText().trim();
    try {
      actions.onGoToPage(Integer.parseInt(text));
    } catch (NumberFormatException exception) {
      pageField.setText(shownPage);
    }
  }
}
