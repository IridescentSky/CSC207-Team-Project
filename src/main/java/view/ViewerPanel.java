package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;

/**
 * Scrollable viewer that shows one page. The page image, the text selection layer and
 * the annotation overlay are stacked in a layered pane that is sized exactly to the
 * rendered page, so positions on every layer are fractions of the page itself and stay
 * attached to the same spot when zooming or resizing the window.
 *
 * <pre>
 * JScrollPane
 *   centring panel
 *     pageStack (JLayeredPane, page-sized)
 *       PdfPanel               DEFAULT_LAYER   page image
 *       TextSelectionLayer     PALETTE_LAYER   selection highlight (no mouse input)
 *       AnnotationOverlayPanel MODAL_LAYER     markers; receives all mouse input
 * </pre>
 */
public final class ViewerPanel extends JPanel {
  private static final long serialVersionUID = 1L;
  /** Size of the empty viewer before a document is open. */
  private static final Dimension PLACEHOLDER_SIZE = new Dimension(520, 320);
  /** Pixels scrolled per mouse wheel notch. */
  private static final int SCROLL_UNIT = 24;
  /** Gap around the page. */
  private static final int PAGE_MARGIN = 12;
  /** Background around the page. */
  private static final Color DESK_COLOR = new Color(128, 128, 128);
  /** Bit masks of packed 0xRRGGBB pixels. */
  private static final int[] RGB_MASKS = {0xFF0000, 0x00FF00, 0x0000FF};
  /** Colour model of packed 0xRRGGBB pixels. */
  private static final DirectColorModel RGB_MODEL =
      new DirectColorModel(24, RGB_MASKS[0], RGB_MASKS[1], RGB_MASKS[2]);

  /** Rendered page. */
  private final PdfPanel pdfPanel = new PdfPanel();
  /** Selection highlight. */
  private final TextSelectionLayer textLayer = new TextSelectionLayer();
  /** Annotation markers and mouse input. */
  private final AnnotationOverlayPanel overlay = new AnnotationOverlayPanel();
  /** Page-sized stack of the three layers. */
  private final JLayeredPane pageStack = new JLayeredPane();
  /** Panel that keeps the page centred when it is narrower than the viewport. */
  private final JPanel centringPanel = new JPanel(new GridBagLayout());
  /** Scroll pane around the page. */
  private final JScrollPane scrollPane;

  /** Creates the viewer. */
  public ViewerPanel() {
    super(new BorderLayout());
    pageStack.setLayout(null);
    pageStack.add(pdfPanel, JLayeredPane.DEFAULT_LAYER);
    pageStack.add(textLayer, JLayeredPane.PALETTE_LAYER);
    pageStack.add(overlay, JLayeredPane.MODAL_LAYER);
    setPageSize(PLACEHOLDER_SIZE.width, PLACEHOLDER_SIZE.height);

    centringPanel.setBackground(DESK_COLOR);
    centringPanel.setBorder(BorderFactory.createEmptyBorder(
        PAGE_MARGIN, PAGE_MARGIN, PAGE_MARGIN, PAGE_MARGIN));
    centringPanel.add(pageStack);

    scrollPane = new JScrollPane(centringPanel);
    // Keeping the vertical bar stops fit-to-width from oscillating as it appears and hides.
    scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
    scrollPane.getVerticalScrollBar().setUnitIncrement(SCROLL_UNIT);
    scrollPane.getHorizontalScrollBar().setUnitIncrement(SCROLL_UNIT);
    add(scrollPane, BorderLayout.CENTER);
  }

  /**
   * Shows a rendered page at a logical size. The pixels are wrapped, not copied.
   *
   * @param rgbPixels packed 0xRRGGBB pixels, row by row
   * @param imageWidth image width in pixels
   * @param imageHeight image height in pixels
   * @param width logical display width, which may be smaller on a scaled display
   * @param height logical display height
   */
  public void showPage(
      final int[] rgbPixels,
      final int imageWidth,
      final int imageHeight,
      final int width,
      final int height) {
    final WritableRaster raster =
        Raster.createPackedRaster(
            new DataBufferInt(rgbPixels, imageWidth * imageHeight),
            imageWidth,
            imageHeight,
            imageWidth,
            RGB_MASKS,
            null);
    setPageSize(width, height);
    pdfPanel.showImage(new BufferedImage(RGB_MODEL, raster, false, null));
  }

  /**
   * Replaces the page with a message.
   *
   * @param message the message
   */
  public void showMessage(final String message) {
    pdfPanel.showMessage(message);
  }

  /** Scrolls back to the top-left of the page. */
  public void scrollToTop() {
    scrollPane.getViewport().setViewPosition(new Point(0, 0));
  }

  /** Returns the width available for the page, excluding the margin. */
  public int getAvailablePageWidth() {
    return scrollPane.getViewport().getExtentSize().width - 2 * PAGE_MARGIN - 2;
  }

  /**
   * Runs an action whenever the visible area changes size.
   *
   * @param action the action
   */
  public void addViewportResizeListener(final Runnable action) {
    scrollPane.getViewport().addComponentListener(
        new ComponentAdapter() {
          @Override
          public void componentResized(final ComponentEvent event) {
            action.run();
          }
        });
  }

  /**
   * Binds the platform copy and select-all shortcuts (Ctrl+C and Ctrl+A, or Cmd on a
   * Mac) while the page has keyboard focus. Clicking the page gives it focus.
   *
   * @param copy action run for copy
   * @param selectAll action run for select all
   */
  public void bindTextShortcuts(final Runnable copy, final Runnable selectAll) {
    final int menuKey = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    final InputMap inputs = overlay.getInputMap(JComponent.WHEN_FOCUSED);
    inputs.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, menuKey), "copySelection");
    inputs.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, menuKey), "selectAllText");
    overlay.getActionMap().put("copySelection", action(copy));
    overlay.getActionMap().put("selectAllText", action(selectAll));
  }

  /** Returns the page image panel. */
  public PdfPanel getPdfPanel() {
    return pdfPanel;
  }

  /** Returns the text selection layer. */
  public TextSelectionLayer getTextLayer() {
    return textLayer;
  }

  /** Returns the annotation overlay. */
  public AnnotationOverlayPanel getOverlay() {
    return overlay;
  }

  private void setPageSize(final int width, final int height) {
    final Dimension size = new Dimension(Math.max(1, width), Math.max(1, height));
    pageStack.setPreferredSize(size);
    pdfPanel.setBounds(0, 0, size.width, size.height);
    textLayer.setBounds(0, 0, size.width, size.height);
    overlay.setBounds(0, 0, size.width, size.height);
    centringPanel.revalidate();
    centringPanel.repaint();
  }

  private static AbstractAction action(final Runnable runnable) {
    return new AbstractAction() {
      private static final long serialVersionUID = 1L;

      @Override
      public void actionPerformed(final ActionEvent event) {
        runnable.run();
      }
    };
  }
}
