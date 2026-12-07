package me.finlight.client;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The filters every channel takes, including a raw stream: the six raw filters. Setting a key to
 * null removes it. Vocabulary values are not checked locally, so new server values work without an
 * SDK update. Shapes are checked at once and throw {@link FinlightValidationException}.
 *
 * @param <B> the concrete builder
 */
abstract class RawFilterBuilder<B extends RawFilterBuilder<B>> {
  final Map<String, Object> values;

  RawFilterBuilder(Map<String, Object> values) {
    this.values = values;
  }

  abstract B self();

  /** The query language, for example {@code ticker:NVDA AND eventType:mna}. */
  public B query(@Nullable String query) {
    Params.set(values, "query", query);
    return self();
  }

  /** Restrict to these domains, for example {@code www.reuters.com}. */
  public B sources(@Nullable List<String> values) {
    return list("sources", values);
  }

  /** Restrict to these domains, for example {@code www.reuters.com}. */
  public B sources(String @Nullable ... values) {
    return sources(values == null ? null : Arrays.asList(values));
  }

  /** Leave out these domains. */
  public B excludeSources(@Nullable List<String> values) {
    return list("excludeSources", values);
  }

  /** Leave out these domains. */
  public B excludeSources(String @Nullable ... values) {
    return excludeSources(values == null ? null : Arrays.asList(values));
  }

  /**
   * Keep only articles of sources of these types. Articles of unclassified sources never match.
   * Filters inside the source pool and never adds a source to it.
   */
  public B sourceTypes(@Nullable List<String> values) {
    return list("sourceTypes", values);
  }

  /**
   * Keep only articles of sources of these types. Articles of unclassified sources never match.
   * Filters inside the source pool and never adds a source to it.
   */
  public B sourceTypes(String @Nullable ... values) {
    return sourceTypes(values == null ? null : Arrays.asList(values));
  }

  /**
   * Keep only articles of sources of these types. Articles of unclassified sources never match.
   * Filters inside the source pool and never adds a source to it.
   */
  public B sourceTypes(SourceType... values) {
    return sourceTypes(Params.toStrings(values));
  }

  /** Leave out articles of sources of these types. Unclassified sources are kept. */
  public B excludeSourceTypes(@Nullable List<String> values) {
    return list("excludeSourceTypes", values);
  }

  /** Leave out articles of sources of these types. Unclassified sources are kept. */
  public B excludeSourceTypes(String @Nullable ... values) {
    return excludeSourceTypes(values == null ? null : Arrays.asList(values));
  }

  /** Leave out articles of sources of these types. Unclassified sources are kept. */
  public B excludeSourceTypes(SourceType... values) {
    return excludeSourceTypes(Params.toStrings(values));
  }

  /**
   * ISO 639-1 languages. Must not be empty. The server default is {@code en}; several languages are
   * matched together.
   */
  public B languages(@Nullable List<String> values) {
    if (values != null && values.isEmpty()) {
      throw new FinlightValidationException("languages", "languages must not be empty");
    }
    return list("languages", values);
  }

  /**
   * ISO 639-1 languages. Must not be empty. The server default is {@code en}; several languages are
   * matched together.
   */
  public B languages(String @Nullable ... values) {
    return languages(values == null ? null : Arrays.asList(values));
  }

  /** Sets a list-valued key, or removes it for null. */
  final B list(String key, @Nullable List<String> list) {
    Params.set(values, key, list == null ? null : Params.strings(key, list));
    return self();
  }
}
