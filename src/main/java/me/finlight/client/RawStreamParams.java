package me.finlight.client;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Filters of a raw stream ({@code client.rawStream}): articles before enrichment, so only the raw
 * subset of the filters and no {@code include}. Only the keys you set are sent, plus {@code
 * payloadVersion} 3 and a {@code clientNonce} of the SDK's when you set none.
 */
public final class RawStreamParams {
  private final Map<String, Object> values;

  private RawStreamParams(Map<String, Object> values) {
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
    return "RawStreamParams" + Json.write(toJson());
  }

  @Override
  public boolean equals(@Nullable Object o) {
    return o instanceof RawStreamParams p && p.toJson().equals(toJson());
  }

  @Override
  public int hashCode() {
    return Objects.hash(toJson());
  }

  /**
   * Builder of {@link RawStreamParams}: the raw filters plus the stream keys. Setting a key to null
   * removes it.
   */
  public static final class Builder extends RawFilterBuilder<Builder> {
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

    /**
     * An id of your own for the connection, not empty. It goes out on every connection of the
     * stream, after a reconnect and a renewal too. Without it the SDK makes up one per connection.
     */
    public Builder clientNonce(@Nullable String value) {
      Params.set(values, "clientNonce", Params.nonce(value));
      return this;
    }

    /** Builds the parameters. */
    public RawStreamParams build() {
      return new RawStreamParams(new LinkedHashMap<>(values));
    }
  }
}
