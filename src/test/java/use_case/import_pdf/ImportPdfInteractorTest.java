package use_case.import_pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PdfDocument;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImportPdfInteractorTest {
  private final InMemoryDocuments documents = new InMemoryDocuments();
  private final RecordingOutput output = new RecordingOutput();

  private ImportPdfInteractor interactorReading(final ImportPdfFileDataAccessInterface reader) {
    return new ImportPdfInteractor(documents, reader, output);
  }

  @Test
  void importsNewPdfAndSavesDocument() {
    interactorReading(path -> 12).importPdf(new ImportPdfInputData("/notes/Lecture 3.pdf"));

    assertNull(output.failure);
    assertNotNull(output.success);
    assertEquals("Lecture 3", output.success.getTitle());
    assertEquals("/notes/Lecture 3.pdf", output.success.getFilePath());
    assertEquals(12, output.success.getPageCount());
    assertFalse(output.success.isPreviouslyImported());
    final PdfDocument saved = documents.byPath.get("/notes/Lecture 3.pdf");
    assertEquals(output.success.getDocumentId(), saved.getId());
    assertEquals(12, saved.getPageCount());
  }

  @Test
  void acceptsUpperCaseExtensionAndWindowsPaths() {
    interactorReading(path -> 1).importPdf(new ImportPdfInputData("C:\\papers\\Proof.PDF"));

    assertEquals("Proof", output.success.getTitle());
  }

  @Test
  void reimportingSamePathReusesDocumentIdAndUpdatesPageCount() {
    documents.save(new PdfDocument("doc-1", "Renamed title", "/a/paper.pdf", 3));

    interactorReading(path -> 5).importPdf(new ImportPdfInputData("/a/paper.pdf"));

    assertTrue(output.success.isPreviouslyImported());
    assertEquals("doc-1", output.success.getDocumentId());
    assertEquals("Renamed title", output.success.getTitle());
    assertEquals(5, documents.byPath.get("/a/paper.pdf").getPageCount());
    assertEquals(1, documents.byPath.size());
  }

  @Test
  void rejectsFileThatIsNotPdfWithoutReadingIt() {
    interactorReading(path -> {
      throw new AssertionError("reader must not be called");
    }).importPdf(new ImportPdfInputData("/notes/summary.docx"));

    assertNull(output.success);
    assertEquals("\"summary.docx\" is not a PDF file.", output.failure);
    assertTrue(documents.byPath.isEmpty());
  }

  @Test
  void rejectsMissingPath() {
    interactorReading(path -> 1).importPdf(new ImportPdfInputData("  "));

    assertEquals("No file was selected.", output.failure);
  }

  @Test
  void reportsUnreadablePdf() {
    interactorReading(path -> {
      throw new IOException("Header doesn't contain versioninfo");
    }).importPdf(new ImportPdfInputData("/x/broken.pdf"));

    assertNull(output.success);
    assertEquals("Could not open \"broken.pdf\": Header doesn't contain versioninfo",
        output.failure);
    assertTrue(documents.byPath.isEmpty());
  }

  @Test
  void rejectsPdfWithoutPages() {
    interactorReading(path -> 0).importPdf(new ImportPdfInputData("/x/empty.pdf"));

    assertEquals("\"empty.pdf\" has no pages.", output.failure);
  }

  @Test
  void reportsStorageFailure() {
    final ImportPdfDataAccessInterface failing =
        new ImportPdfDataAccessInterface() {
          @Override
          public void save(final PdfDocument document) {
            throw new RuntimeException("disk full");
          }

          @Override
          public PdfDocument findByPath(final String filePath) {
            return null;
          }
        };
    new ImportPdfInteractor(failing, path -> 2, output)
        .importPdf(new ImportPdfInputData("/x/a.pdf"));

    assertNull(output.success);
    assertEquals("Could not save \"a.pdf\": disk full", output.failure);
  }

  private static final class InMemoryDocuments implements ImportPdfDataAccessInterface {
    private final Map<String, PdfDocument> byPath = new HashMap<>();

    @Override
    public void save(final PdfDocument document) {
      byPath.values().removeIf(existing -> existing.getId().equals(document.getId()));
      byPath.put(document.getFilePath(), document);
    }

    @Override
    public PdfDocument findByPath(final String filePath) {
      return byPath.get(filePath);
    }
  }

  private static final class RecordingOutput implements ImportPdfOutputBoundary {
    private ImportPdfOutputData success;
    private String failure;

    @Override
    public void prepareSuccessView(final ImportPdfOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(final String error) {
      failure = error;
    }
  }
}
