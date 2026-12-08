package me.finlight.client;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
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
  public static final class Builder {
    private final Map<String, Object> values;

    private Builder(Map<String, Object> values) {
      this.values = values;
    }

    /** The query language, for example {@code ticker:NVDA AND eventType:mna}. */
    public Builder query(@Nullable String query) {
      Params.set(values, "query", query);
      return this;
    }

    /** Restrict to these domains, for example {@code www.reuters.com}. */
    public Builder sources(@Nullable List<String> values) {
      return list("sources", values);
    }

    /** Restrict to these domains, for example {@code www.reuters.com}. */
    public Builder sources(String @Nullable ... values) {
      return sources(values == null ? null : Arrays.asList(values));
    }

    /** Leave out these domains. */
    public Builder excludeSources(@Nullable List<String> values) {
      return list("excludeSources", values);
    }

    /** Leave out these domains. */
    public Builder excludeSources(String @Nullable ... values) {
      return excludeSources(values == null ? null : Arrays.asList(values));
    }

    /**
     * Keep only articles of sources of these types. Articles of unclassified sources never match.
     * Filters inside the source pool and never adds a source to it.
     */
    public Builder sourceTypes(@Nullable List<String> values) {
      return list("sourceTypes", values);
    }

    /**
     * Keep only articles of sources of these types. Articles of unclassified sources never match.
     * Filters inside the source pool and never adds a source to it.
     */
    public Builder sourceTypes(String @Nullable ... values) {
      return sourceTypes(values == null ? null : Arrays.asList(values));
    }

    /**
     * Keep only articles of sources of these types. Articles of unclassified sources never match.
     * Filters inside the source pool and never adds a source to it.
     */
    public Builder sourceTypes(SourceType... values) {
      return sourceTypes(Params.toStrings("sourceTypes", values));
    }

    /** Leave out articles of sources of these types. Unclassified sources are kept. */
    public Builder excludeSourceTypes(@Nullable List<String> values) {
      return list("excludeSourceTypes", values);
    }

    /** Leave out articles of sources of these types. Unclassified sources are kept. */
    public Builder excludeSourceTypes(String @Nullable ... values) {
      return excludeSourceTypes(values == null ? null : Arrays.asList(values));
    }

    /** Leave out articles of sources of these types. Unclassified sources are kept. */
    public Builder excludeSourceTypes(SourceType... values) {
      return excludeSourceTypes(Params.toStrings("excludeSourceTypes", values));
    }

    /**
     * ISO 639-1 languages. Must not be empty. The server default is {@code en}; several languages
     * are matched together.
     */
    public Builder languages(@Nullable List<String> values) {
      Params.requireLanguages(values);
      return list("languages", values);
    }

    /**
     * ISO 639-1 languages. Must not be empty. The server default is {@code en}; several languages
     * are matched together.
     */
    public Builder languages(String @Nullable ... values) {
      return languages(values == null ? null : Arrays.asList(values));
    }

    private Builder list(String key, @Nullable List<String> list) {
      Params.setList(values, key, list);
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
