package view;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/**
 * Draws one rendered PDF page, or a message when there is no page to show.
 *
 * <p>The image is usually rendered at the screen's pixel density, so it has more
 * pixels than this panel has logical size on a scaled (HiDPI) display. It is drawn to
 * the panel's logical bounds, and Swing's device transform maps it back one-to-one.
 */
public final class PdfPanel extends JPanel {
  private static final long serialVersionUID = 1L;
  /** Colour of the message shown when no page is displayed. */
  private static final Color MESSAGE_COLOR = new Color(90, 90, 90);

  /** The rendered page, or null. */
  private transient BufferedImage image;
  /** Message shown when there is no image. */
  private String message = "Import a PDF to begin.";
  /** One-based page shown, kept for the older {@link SwingView}. */
  private int page = 1;

  /** Creates an empty page panel. */
  public PdfPanel() {
    setBackground(Color.WHITE);
    setOpaque(true);
  }

  /** Returns the one-based page this panel was last told it shows. */
  public int getPage() {
    return page;
  }

  /**
   * Records which page this panel shows.
   *
   * @param pageNumber the one-based page number
   */
  public void setPage(final int pageNumber) {
    if (pageNumber < 1) {
      throw new IllegalArgumentException("page must be positive");
    }
    this.page = pageNumber;
  }

  /**
   * Shows a rendered page.
   *
   * @param pageImage the rendered page
   */
  public void showImage(final BufferedImage pageImage) {
    this.image = pageImage;
    this.message = null;
    repaint();
  }

  /**
   * Replaces the page with a message.
   *
   * @param text the message to show
   */
  public void showMessage(final String text) {
    this.image = null;
    this.message = text;
    repaint();
  }

  @Override
  protected void paintComponent(final Graphics graphics) {
    super.paintComponent(graphics);
    if (image != null) {
      final Graphics2D g2 = (Graphics2D) graphics.create();
      try {
        g2.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(image, 0, 0, getWidth(), getHeight(), null);
      } finally {
        g2.dispose();
      }
    } else if (message != null) {
      graphics.setColor(MESSAGE_COLOR);
      final FontMetrics metrics = graphics.getFontMetrics();
      final int x = Math.max(0, (getWidth() - metrics.stringWidth(message)) / 2);
      final int y = (getHeight() + metrics.getAscent()) / 2;
      graphics.drawString(message, x, y);
    }
  }
}
