package me.finlight.client;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * All 19 filters of the 19 filters: the filters of search and of the enriched stream. The raw
 * subset is in the raw subset of the filters. Setting a key to null removes it; {@code
 * hasContent(false)}, {@code minRelevance(0.0)} and empty lists are set values and are sent.
 *
 * @param <B> the concrete builder
 */
abstract class ArticleFilterBuilder<B extends ArticleFilterBuilder<B>> extends RawFilterBuilder<B> {
  ArticleFilterBuilder(Map<String, Object> values) {
    super(values);
  }

  /** Add non-default sources to the default pool. */
  public B optInSources(@Nullable List<String> values) {
    return list("optInSources", values);
  }

  /** Add non-default sources to the default pool. */
  public B optInSources(String @Nullable ... values) {
    return optInSources(values == null ? null : Arrays.asList(values));
  }

  /** Tickers: {@code SYMBOL}, {@code SYMBOL@MIC} or vendor notations such as {@code 000660.KS}. */
  public B tickers(@Nullable List<String> values) {
    return list("tickers", values);
  }

  /** Tickers: {@code SYMBOL}, {@code SYMBOL@MIC} or vendor notations such as {@code 000660.KS}. */
  public B tickers(String @Nullable ... values) {
    return tickers(values == null ? null : Arrays.asList(values));
  }

  /** ISO 3166-1 alpha-2 countries the story is about. */
  public B countries(@Nullable List<String> values) {
    return list("countries", values);
  }

  /** ISO 3166-1 alpha-2 countries the story is about. */
  public B countries(String @Nullable ... values) {
    return countries(values == null ? null : Arrays.asList(values));
  }

  /** Categories (open vocabulary). */
  public B categories(@Nullable List<String> values) {
    return list("categories", values);
  }

  /** Categories (open vocabulary). */
  public B categories(String @Nullable ... values) {
    return categories(values == null ? null : Arrays.asList(values));
  }

  /** True keeps only articles with content. False is sent as false (it has no effect). */
  public B hasContent(@Nullable Boolean hasContent) {
    Params.set(values, "hasContent", hasContent);
    return self();
  }

  /**
   * Company roles, correlated with {@code tickers} and {@code minRelevance} on the same company.
   */
  public B roles(@Nullable List<String> values) {
    return list("roles", values);
  }

  /**
   * Company roles, correlated with {@code tickers} and {@code minRelevance} on the same company.
   */
  public B roles(String @Nullable ... values) {
    return roles(values == null ? null : Arrays.asList(values));
  }

  /**
   * Company roles, correlated with {@code tickers} and {@code minRelevance} on the same company.
   */
  public B roles(CompanyRole... values) {
    return roles(Params.toStrings(values));
  }

  /** Minimum relevance of a tagged company, 0 to 1. */
  public B minRelevance(@Nullable Double minRelevance) {
    if (minRelevance != null && (minRelevance.isNaN() || minRelevance < 0 || minRelevance > 1)) {
      throw new FinlightValidationException("minRelevance", "minRelevance must be between 0 and 1");
    }
    Params.set(values, "minRelevance", minRelevance);
    return self();
  }

  /** GICS sector names. */
  public B sectors(@Nullable List<String> values) {
    return list("sectors", values);
  }

  /** GICS sector names. */
  public B sectors(String @Nullable ... values) {
    return sectors(values == null ? null : Arrays.asList(values));
  }

  /** Countries where the company is domiciled. */
  public B companyCountries(@Nullable List<String> values) {
    return list("companyCountries", values);
  }

  /** Countries where the company is domiciled. */
  public B companyCountries(String @Nullable ... values) {
    return companyCountries(values == null ? null : Arrays.asList(values));
  }

  /** Primary-listing exchanges (MIC). */
  public B exchanges(@Nullable List<String> values) {
    return list("exchanges", values);
  }

  /** Primary-listing exchanges (MIC). */
  public B exchanges(String @Nullable ... values) {
    return exchanges(values == null ? null : Arrays.asList(values));
  }

  /** Event types, correlated with {@code eventDirections} and {@code minImportance}. */
  public B eventTypes(@Nullable List<String> values) {
    return list("eventTypes", values);
  }

  /** Event types, correlated with {@code eventDirections} and {@code minImportance}. */
  public B eventTypes(String @Nullable ... values) {
    return eventTypes(values == null ? null : Arrays.asList(values));
  }

  /** Event types, correlated with {@code eventDirections} and {@code minImportance}. */
  public B eventTypes(EventType... values) {
    return eventTypes(Params.toStrings(values));
  }

  /** Event directions. */
  public B eventDirections(@Nullable List<String> values) {
    return list("eventDirections", values);
  }

  /** Event directions. */
  public B eventDirections(String @Nullable ... values) {
    return eventDirections(values == null ? null : Arrays.asList(values));
  }

  /** Event directions. */
  public B eventDirections(EventDirection... values) {
    return eventDirections(Params.toStrings(values));
  }

  /**
   * Minimum importance of an event: {@code low}, {@code medium}, {@code high}, {@code critical}.
   */
  public B minImportance(@Nullable String minImportance) {
    Params.set(values, "minImportance", minImportance);
    return self();
  }

  /** Minimum importance of an event. */
  public B minImportance(Importance minImportance) {
    return minImportance(java.util.Objects.requireNonNull(minImportance, "minImportance").value());
  }
}
