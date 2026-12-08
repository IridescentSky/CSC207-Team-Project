package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

/**
 * Verifies the retry/backoff behaviour in {@link LlmExplanationStrategy} against a local
 * HTTP server, so the test is deterministic and makes no network calls.
 */
class LlmExplanationStrategyTest {

  /** Minimal concrete subclass that exposes the protected {@code post} method. */
  private static final class TestStrategy extends LlmExplanationStrategy {
    String send(final String url) throws IOException, InterruptedException {
      return post(url, null, "{}");
    }
  }

  /** A loopback server that answers each hit with a status chosen by the test. */
  private static final class StubServer {
    private final HttpServer server;
    private final AtomicInteger hits = new AtomicInteger();

    StubServer(final IntFunction<Integer> statusForHit, final String okBody) throws IOException {
      this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      this.server.createContext(
          "/",
          exchange -> {
            final int status = statusForHit.apply(hits.incrementAndGet());
            final byte[] body =
                (status == 200 ? okBody : "{\"error\":\"boom\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
              out.write(body);
            }
          });
      this.server.start();
    }

    private String url() {
      return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    private int hitCount() {
      return hits.get();
    }

    private void stop() {
      server.stop(0);
    }
  }

  @Test
  void retriesAfterTransient503AndThenSucceeds() throws Exception {
    final StubServer stub = new StubServer(hit -> hit == 1 ? 503 : 200, "OK-BODY");
    try {
      final String body = new TestStrategy().send(stub.url());
      assertEquals("OK-BODY", body);
      assertEquals(2, stub.hitCount(), "the first 503 should be retried once");
    } finally {
      stub.stop();
    }
  }

  @Test
  void permanent404IsNotRetried() throws Exception {
    final StubServer stub = new StubServer(hit -> 404, "OK-BODY");
    try {
      final IOException error = assertThrows(IOException.class, () -> new TestStrategy().send(stub.url()));
      assertTrue(error.getMessage().contains("404"));
      assertEquals(1, stub.hitCount(), "a permanent 404 must fail immediately without retrying");
    } finally {
      stub.stop();
    }
  }

  @Test
  void persistent503IsRetriedUpToMaxAttemptsThenFails() throws Exception {
    final StubServer stub = new StubServer(hit -> 503, "OK-BODY");
    try {
      assertThrows(IOException.class, () -> new TestStrategy().send(stub.url()));
      assertEquals(3, stub.hitCount(), "a persistent 503 should be attempted three times");
    } finally {
      stub.stop();
    }
  }
}
