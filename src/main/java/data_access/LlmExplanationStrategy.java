package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Shared HTTP and prompt-building behaviour for LLM explanation strategies. All
 * {@code java.net.http} usage stays in this layer so the use-case and entity layers remain
 * free of any framework or network dependency.
 */
public abstract class LlmExplanationStrategy {
  /** Network timeout for one explanation request. */
  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  /** Maximum error-body characters echoed into an exception message. */
  private static final int MAX_ERROR_BODY = 200;
  /** Total attempts (including the first) when the server returns a transient error. */
  private static final int MAX_ATTEMPTS = 3;
  /** Backoff before the first retry; it doubles for each subsequent retry. */
  private static final Duration INITIAL_BACKOFF = Duration.ofMillis(800);
  /** Upper bound on a single backoff, including any Retry-After value. */
  private static final Duration MAX_BACKOFF = Duration.ofSeconds(8);
  /**
   * Status codes worth retrying: a client/request timeout, rate limiting, and the 5xx
   * overload/gateway family. A 404 (e.g. a retired model) is permanent and is not retried.
   */
  private static final Set<Integer> TRANSIENT_STATUSES = Set.of(408, 429, 500, 502, 503, 504);

  /** One shared client is safe for concurrent use. */
  private final HttpClient client = HttpClient.newHttpClient();

  /**
   * Builds the prompt sent to the model.
   *
   * @param noteText the annotation to explain
   * @param pageContext the page text used as context
   * @return the prompt text
   */
  protected String buildPrompt(final String noteText, final String pageContext) {
    final StringBuilder prompt = new StringBuilder();
    prompt.append("You are a study assistant. Explain the student's annotation clearly and ");
    prompt.append("concisely, using the page text as context when it is relevant.\n\n");
    prompt.append("Annotation:\n").append(noteText).append("\n\n");
    prompt.append("Page text (context):\n");
    prompt.append(pageContext == null || pageContext.isBlank() ? "(not available)" : pageContext);
    return prompt.toString();
  }

  /**
   * Performs an HTTP POST and returns the response body, throwing on a non-2xx status.
   *
   * <p>Transient failures (timeouts, rate limiting, and 5xx overload/gateway errors) are
   * retried with exponential backoff, honouring a server-supplied {@code Retry-After}
   * header when present. Permanent failures such as a 404 are reported immediately.
   *
   * @param url the endpoint
   * @param authorization the Authorization header value, or null to omit it
   * @param jsonBody the request body
   * @return the response body
   * @throws IOException on a transport or HTTP error that persists after retries
   * @throws InterruptedException if the request or a backoff wait is interrupted
   */
  protected String post(
      final String url, final String authorization, final String jsonBody)
      throws IOException, InterruptedException {
    final HttpRequest request = buildRequest(url, authorization, jsonBody);
    long backoffMillis = INITIAL_BACKOFF.toMillis();
    IOException lastError = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      final HttpResponse<String> response =
          client.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() / 100 == 2) {
        return response.body();
      }
      lastError = toHttpError(response);
      if (attempt == MAX_ATTEMPTS || !TRANSIENT_STATUSES.contains(response.statusCode())) {
        throw lastError;
      }
      Thread.sleep(retryDelayMillis(backoffMillis, response));
      backoffMillis = Math.min(backoffMillis * 2, MAX_BACKOFF.toMillis());
    }
    throw lastError != null ? lastError : new IOException("HTTP request failed without a response");
  }

  /**
   * Builds the POST request, adding the Authorization header only when one is supplied.
   *
   * @param url the endpoint
   * @param authorization the Authorization header value, or null to omit it
   * @param jsonBody the request body
   * @return the ready-to-send request
   */
  private static HttpRequest buildRequest(
      final String url, final String authorization, final String jsonBody) {
    final HttpRequest.Builder builder =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(TIMEOUT)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
    if (authorization != null) {
      builder.header("Authorization", authorization);
    }
    return builder.build();
  }

  /**
   * Turns a non-2xx response into an exception carrying a truncated body for diagnosis.
   *
   * @param response the failed response
   * @return the exception to throw or retry
   */
  private static IOException toHttpError(final HttpResponse<String> response) {
    final String body = response.body();
    final String detail =
        body == null ? "" : body.substring(0, Math.min(body.length(), MAX_ERROR_BODY));
    return new IOException("HTTP " + response.statusCode() + " " + detail);
  }

  /**
   * Resolves how long to wait before the next retry, preferring the server's
   * {@code Retry-After} value (in delta-seconds) and falling back to exponential backoff.
   *
   * @param fallbackMillis the exponential-backoff delay to use without Retry-After
   * @param response the failed response that may carry Retry-After
   * @return the delay in milliseconds, capped at {@link #MAX_BACKOFF}
   */
  private static long retryDelayMillis(
      final long fallbackMillis, final HttpResponse<?> response) {
    final String retryAfter = response.headers().firstValue("Retry-After").orElse(null);
    if (retryAfter != null) {
      try {
        final long seconds = Long.parseLong(retryAfter.trim());
        return Math.min(TimeUnit.SECONDS.toMillis(seconds), MAX_BACKOFF.toMillis());
      } catch (final NumberFormatException ignored) {
        // An HTTP-date Retry-After is not supported; fall through to backoff.
      }
    }
    return fallbackMillis;
  }
}
