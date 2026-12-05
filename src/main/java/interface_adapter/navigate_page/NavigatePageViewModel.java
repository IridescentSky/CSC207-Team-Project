package interface_adapter.navigate_page;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Holds and publishes the page the viewer should display. */
public final class NavigatePageViewModel {
  /** Property name published when the state changes. */
  public static final String STATE_PROPERTY = "navigatePageState";

  /** Current state. */
  private NavigatePageViewModelState state = NavigatePageViewModelState.failure("");
  /** State change event support. */
  private final PropertyChangeSupport propertyChangeSupport = new PropertyChangeSupport(this);

  /** Returns the current state. */
  public NavigatePageViewModelState getState() {
    return state;
  }

  /**
   * Replaces the state and notifies listeners. Listeners may be called from a
   * background thread.
   *
   * @param newState the new state
   */
  public void setState(final NavigatePageViewModelState newState) {
    final NavigatePageViewModelState oldState = state;
    state = newState;
    propertyChangeSupport.firePropertyChange(STATE_PROPERTY, oldState, newState);
  }

  /**
   * Adds a listener for state changes.
   *
   * @param listener the listener to add
   */
  public void addPropertyChangeListener(final PropertyChangeListener listener) {
    propertyChangeSupport.addPropertyChangeListener(STATE_PROPERTY, listener);
  }

  /**
   * Removes a listener for state changes.
   *
   * @param listener the listener to remove
   */
  public void removePropertyChangeListener(final PropertyChangeListener listener) {
    propertyChangeSupport.removePropertyChangeListener(STATE_PROPERTY, listener);
  }
}
