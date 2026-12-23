package io.github.blockboerse;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;

final class PriceFeed {
  private static final long INTERVAL = Duration.ofMinutes(5).toNanos();
  private static final int MAX_BYTES = 2 * 1024 * 1024;
  private String activeSource = "";
  private long nextFetch;
  private CompletableFuture<PriceBook> pending;
  private PriceBook current = PriceBook.EMPTY;

  // Called on the client thread. Only the download and parsing run in the background.
  PriceBook poll(String source, Consumer<String> onError) {
    long now = System.nanoTime();
    if (!source.equals(activeSource)) {
      if (pending != null) {
        pending.cancel(false);
        pending = null;
      }
      current = PriceBook.EMPTY;
      activeSource = source;
      nextFetch = now;
    }
    if (pending != null && pending.isDone()) {
      try {
        current = pending.join();
      } catch (java.util.concurrent.CompletionException ex) {
        onError.accept(ex.getCause().getMessage());
      }
      pending = null;
      nextFetch = now + INTERVAL;
    }
    if (!source.isEmpty() && pending == null && now - nextFetch >= 0) {
      pending = CompletableFuture.supplyAsync(() -> load(source));
    }
    return current;
  }

  private static PriceBook load(String source) {
    try {
      URI uri = URI.create(source);
      if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
        throw new IllegalArgumentException("Expected a direct HTTPS URL");
      }
      HttpsURLConnection http = (HttpsURLConnection) uri.toURL().openConnection();
      http.setConnectTimeout(5000);
      http.setReadTimeout(8000);
      http.setInstanceFollowRedirects(false);
      http.setUseCaches(false);
      http.setRequestProperty("Accept", "application/json");
      try {
        int status = http.getResponseCode();
        if (status != 200) throw new IOException("HTTP " + status);
        try (InputStream input = http.getInputStream()) {
          return read(input);
        }
      } finally {
        http.disconnect();
      }
    } catch (IOException ex) {
      throw new IllegalArgumentException("Could not read price list: " + ex.getMessage(), ex);
    }
  }

  private static PriceBook read(InputStream input) throws IOException {
    byte[] data = input.readNBytes(MAX_BYTES + 1);
    if (data.length > MAX_BYTES) throw new IOException("Price list exceeds 2 MiB");
    return PriceJson.parse(new String(data, StandardCharsets.UTF_8));
  }
}
