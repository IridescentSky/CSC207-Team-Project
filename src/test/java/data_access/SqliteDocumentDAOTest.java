package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import database.DatabaseManager;
import entity.PdfDocument;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteDocumentDAOTest {
  @TempDir Path tempDir;

  private SqliteDocumentDAO dao;

  @BeforeEach
  void setUp() {
    final DatabaseManager database =
        new DatabaseManager(tempDir.resolve("documents.db").toString());
    database.initSchema();
    dao = new SqliteDocumentDAO(database);
  }

  @Test
  void savesAndFindsByPathAndId() {
    dao.save(new PdfDocument("doc-1", "Lecture 1", "/notes/lecture1.pdf", 14));

    final PdfDocument byPath = dao.findByPath("/notes/lecture1.pdf");
    assertEquals("doc-1", byPath.getId());
    assertEquals("Lecture 1", byPath.getTitle());
    assertEquals(14, byPath.getPageCount());
    assertEquals("/notes/lecture1.pdf", dao.findById("doc-1").getFilePath());
  }

  @Test
  void savingSameIdUpdatesInsteadOfFailing() {
    dao.save(new PdfDocument("doc-1", "Draft", "/p.pdf", 3));
    dao.save(new PdfDocument("doc-1", "Draft", "/p.pdf", 5));

    assertEquals(5, dao.findById("doc-1").getPageCount());
  }

  @Test
  void unknownPathOrIdGivesNull() {
    assertNull(dao.findByPath("/missing.pdf"));
    assertNull(dao.findById("missing"));
  }
}
