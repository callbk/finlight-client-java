package me.finlight.client;

import java.util.List;

/**
 * The wire keys of the shared filter set, in the order of the contract (2.2 and 3.2). The builders
 * of {@link SearchParams}, {@link StreamParams} and {@link RawStreamParams} offer exactly these
 * keys as filters.
 */
final class FilterKeys {
  /** The 19 filters of search and the enriched stream. */
  static final List<String> ARTICLE =
      List.of(
          "query",
          "sources",
          "optInSources",
          "excludeSources",
          "sourceTypes",
          "excludeSourceTypes",
          "languages",
          "tickers",
          "countries",
          "categories",
          "hasContent",
          "roles",
          "minRelevance",
          "sectors",
          "companyCountries",
          "exchanges",
          "eventTypes",
          "eventDirections",
          "minImportance");

  /**
   * The filters of a raw stream: a subset of {@code ARTICLE}, because raw is delivered before
   * tagging.
   */
  static final List<String> RAW =
      List.of(
          "query", "sources", "excludeSources", "sourceTypes", "excludeSourceTypes", "languages");

  private FilterKeys() {}
}
