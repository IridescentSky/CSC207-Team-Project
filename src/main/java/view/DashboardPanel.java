package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Wireframe dashboard that lists previously saved documents. */
public final class DashboardPanel extends JPanel {
  private static final long serialVersionUID = 1L;
  private static final int LIST_WIDTH = 400;
  private static final int LIST_HEIGHT = 300;

  /**
   * Builds the dashboard.
   *
   * @param onImport callback run when the user asks to import a PDF
   * @param onOpenSelected callback run when the user picks a listed document
   */
  public DashboardPanel(final Runnable onImport, final Runnable onOpenSelected) {
    setLayout(new BorderLayout());
    setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

    add(new JLabel("Saved documents"), BorderLayout.NORTH);

    final DefaultListModel<String> documents = new DefaultListModel<>();
    documents.addElement("Lecture 1 - Proofs.pdf  (3 annotations)");
    documents.addElement("Textbook Chapter 4.pdf  (0 annotations)");
    documents.addElement("Tutorial 8 Worksheet.pdf  (1 annotation)");
    final JList<String> documentList = new JList<>(documents);
    final JScrollPane scrollPane = new JScrollPane(documentList);
    scrollPane.setPreferredSize(new Dimension(LIST_WIDTH, LIST_HEIGHT));
    add(scrollPane, BorderLayout.CENTER);
    documentList.addListSelectionListener(
        event -> {
          if (!event.getValueIsAdjusting()) {
            onOpenSelected.run();
          }
        });

    final JPanel actions = new JPanel();
    final JButton importButton = new JButton("Import PDF");
    importButton.addActionListener(event -> onImport.run());
    actions.add(importButton);
    add(actions, BorderLayout.SOUTH);
  }
}
