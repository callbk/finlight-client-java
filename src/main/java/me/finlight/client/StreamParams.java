package me.finlight.client;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Filters of an enriched stream ({@code client.stream}): the same 19 filters as search, plus {@code
 * include}, {@code includeUpdates} and {@code clientNonce}. Only the keys you set are sent, plus
 * the SDK's {@code payloadVersion} (always the number 3) and a {@code clientNonce} of its own when
 * you set none.
 */
public final class StreamParams {
  private final Map<String, Object> values;

  private StreamParams(Map<String, Object> values) {
    this.values = values;
  }

  /** A new builder. */
  public static Builder builder() {
    return new Builder(new LinkedHashMap<>());
  }

  /** A builder with these values. */
  public Builder toBuilder() {
    return new Builder(new LinkedHashMap<>(values));
  }

  /** The subscribe keys the caller set, without {@code payloadVersion}. */
  ObjectNode toJson() {
    return Params.toJson(values);
  }

  @Override
  public String toString() {
    return "StreamParams" + Json.write(toJson());
  }

  @Override
  public boolean equals(@Nullable Object o) {
    return o instanceof StreamParams p && p.toJson().equals(toJson());
  }

  @Override
  public int hashCode() {
    return Objects.hash(toJson());
  }

  /**
   * Builder of {@link StreamParams}: the 19 filters plus the stream keys. Setting a key to null
   * removes it.
   */
  public static final class Builder extends ArticleFilterBuilder<Builder> {
    private Builder(Map<String, Object> values) {
      super(values);
    }

    @Override
    Builder self() {
      return this;
    }

    /** Also deliver {@code article.updated}. Server default false. */
    public Builder includeUpdates(@Nullable Boolean value) {
      Params.set(values, "includeUpdates", value);
      return this;
    }

    /** Blocks to add: {@code content}, {@code companies}, {@code events}; at most 3. */
    public Builder include(@Nullable List<String> blocks) {
      Params.set(values, "include", blocks == null ? null : Params.include("include", blocks));
      return this;
    }

    /** Blocks to add; at most 3. */
    public Builder include(String @Nullable ... blocks) {
      return include(blocks == null ? null : Arrays.asList(blocks));
    }

    /** Blocks to add; at most 3. */
    public Builder include(IncludeBlock... blocks) {
      return include(Params.toStrings(blocks));
    }

    /**
     * An id of your own for the connection, not empty. It goes out on every connection of the
     * stream, after a reconnect and a renewal too. Without it the SDK makes up one per connection.
     */
    public Builder clientNonce(@Nullable String value) {
      Params.set(values, "clientNonce", Params.nonce(value));
      return this;
    }

    /** Builds the parameters. */
    public StreamParams build() {
      return new StreamParams(new LinkedHashMap<>(values));
    }
  }
}
