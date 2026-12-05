package data_access;

import database.DatabaseManager;
import entity.PdfDocument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import use_case.import_pdf.ImportPdfDataAccessInterface;

/** Stores imported documents in the SQLite {@code documents} table. */
public final class SqliteDocumentDAO implements ImportPdfDataAccessInterface {
  /** Prepared statement index for the document id. */
  private static final int ID_COLUMN = 1;
  /** Prepared statement index for the title. */
  private static final int TITLE_COLUMN = 2;
  /** Prepared statement index for the PDF path. */
  private static final int PATH_COLUMN = 3;
  /** Prepared statement index for the page count. */
  private static final int PAGE_COUNT_COLUMN = 4;

  /** Database manager used by this adapter. */
  private final DatabaseManager databaseManager;

  /**
   * Creates a document data access object.
   *
   * @param manager the database manager
   */
  public SqliteDocumentDAO(final DatabaseManager manager) {
    this.databaseManager = manager;
  }

  @Override
  public void save(final PdfDocument document) {
    final String sql =
        "INSERT INTO documents (id, title, pdf_path, page_count) VALUES (?,?,?,?) "
            + "ON CONFLICT(id) DO UPDATE SET "
            + "title = excluded.title, "
            + "pdf_path = excluded.pdf_path, "
            + "page_count = excluded.page_count";
    try (Connection connection = databaseManager.connect();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(ID_COLUMN, document.getId());
      statement.setString(TITLE_COLUMN, document.getTitle());
      statement.setString(PATH_COLUMN, document.getFilePath());
      statement.setInt(PAGE_COUNT_COLUMN, document.getPageCount());
      statement.executeUpdate();
    } catch (SQLException exception) {
      throw new RuntimeException("Failed to save document", exception);
    }
  }

  @Override
  public PdfDocument findByPath(final String filePath) {
    return findOne("SELECT * FROM documents WHERE pdf_path = ? LIMIT 1", filePath);
  }

  /**
   * Finds a document by id.
   *
   * @param documentId the document id
   * @return the document, or null if there is none
   */
  public PdfDocument findById(final String documentId) {
    return findOne("SELECT * FROM documents WHERE id = ?", documentId);
  }

  private PdfDocument findOne(final String sql, final String parameter) {
    try (Connection connection = databaseManager.connect();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, parameter);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new PdfDocument(
            rows.getString("id"),
            rows.getString("title"),
            rows.getString("pdf_path"),
            rows.getInt("page_count"));
      }
    } catch (SQLException exception) {
      throw new RuntimeException("Failed to load document", exception);
    }
  }
}
