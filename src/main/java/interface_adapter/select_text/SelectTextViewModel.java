package interface_adapter.select_text;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Publishes the results of the select text use case as three properties: a page's
 * text layer, text copied for the clipboard, and failure messages. Listeners may be
 * called from a background thread.
 */
public final class SelectTextViewModel {
  /** Property fired with a {@link TextLayerViewModelState} when a page's text is loaded. */
  public static final String TEXT_LAYER_PROPERTY = "textLayer";
  /** Property fired with the copied {@link String} when text is ready for the clipboard. */
  public static final String COPIED_TEXT_PROPERTY = "copiedText";
  /** Property fired with an error {@link String} when an operation fails. */
  public static final String ERROR_PROPERTY = "selectTextError";

  /** State change event support. */
  private final PropertyChangeSupport propertyChangeSupport = new PropertyChangeSupport(this);
  /** Most recently loaded text layer, or null. */
  private TextLayerViewModelState textLayer;

  /** Returns the most recently loaded text layer, or null. */
  public TextLayerViewModelState getTextLayer() {
    return textLayer;
  }

  /**
   * Records a loaded text layer.
   *
   * @param state the text layer
   */
  public void setTextLayer(final TextLayerViewModelState state) {
    textLayer = state;
    propertyChangeSupport.firePropertyChange(TEXT_LAYER_PROPERTY, null, state);
  }

  /**
   * Publishes text that is ready for the clipboard.
   *
   * @param text the text
   */
  public void publishCopiedText(final String text) {
    propertyChangeSupport.firePropertyChange(COPIED_TEXT_PROPERTY, null, text);
  }

  /**
   * Publishes a failure message.
   *
   * @param error the message
   */
  public void publishError(final String error) {
    propertyChangeSupport.firePropertyChange(ERROR_PROPERTY, null, error);
  }

  /**
   * Adds a listener for all properties.
   *
   * @param listener the listener to add
   */
  public void addPropertyChangeListener(final PropertyChangeListener listener) {
    propertyChangeSupport.addPropertyChangeListener(listener);
  }

  /**
   * Removes a listener.
   *
   * @param listener the listener to remove
   */
  public void removePropertyChangeListener(final PropertyChangeListener listener) {
    propertyChangeSupport.removePropertyChangeListener(listener);
  }
}
