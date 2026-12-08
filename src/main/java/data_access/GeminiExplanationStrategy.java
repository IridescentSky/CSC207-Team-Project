package data_access;

import java.io.IOException;
import use_case.explain_note.ExplanationProvider;
import use_case.explain_note.ExplanationStrategy;

/**
 * Explanation strategy backed by the Google Gemini generateContent API. The API key is
 * read from {@code GEMINI_API_KEY} (environment variable or the local, git-ignored .env
 * file) and passed as a query parameter.
 */
public final class GeminiExplanationStrategy extends LlmExplanationStrategy
    implements ExplanationStrategy {
  /** Base endpoint; the model and key are appended below. */
  private static final String ENDPOINT_TEMPLATE =
      "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s";
  /**
   * Free-tier model used for explanations. The previous {@code gemini-2.0-flash} was retired
   * by Google and now answers with HTTP 404 "no longer available"; this is the supported
   * flash-lite replacement.
   */
  private static final String MODEL = "gemini-3.5-flash-lite";
  /** Environment variable holding the API key. */
  public static final String API_KEY_VARIABLE = "GEMINI_API_KEY";

  @Override
  public String explain(final String noteText, final String pageContext)
      throws IOException, InterruptedException {
    final String apiKey = EnvLoader.get(API_KEY_VARIABLE);
    if (apiKey == null || apiKey.isBlank()) {
      throw new IOException(API_KEY_VARIABLE + " is not set. Add it to your .env file.");
    }
    final String prompt = buildPrompt(noteText, pageContext);
    final String url = String.format(ENDPOINT_TEMPLATE, MODEL, apiKey);
    final String body =
        "{\"contents\":[{\"parts\":[{\"text\":" + Json.quote(prompt) + "}]}]}";
    final String response = post(url, null, body);
    final String text = Json.extractString(response, "text");
    if (text == null) {
      throw new IOException("Unexpected Gemini response (no text field).");
    }
    return text;
  }

  @Override
  public ExplanationProvider provider() {
    return ExplanationProvider.GEMINI;
  }
}
