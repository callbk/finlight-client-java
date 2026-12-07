package me.finlight.client;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Parameters of {@code articles().search(...)} and {@code searchAll(...)}. Every key is optional
 * and only the keys you set are sent: the SDK adds no defaults (an empty search sends {@code {}}).
 * Vocabulary values are not checked locally, so new server values work without an SDK update.
 * Shapes are checked at once and throw {@link FinlightValidationException}.
 *
 * <pre>{@code
 * SearchParams params = SearchParams.builder()
 *     .query("ticker:NVDA")
 *     .languages("en")
 *     .include(IncludeBlock.COMPANIES, IncludeBlock.EVENTS)
 *     .limit(10)
 *     .build();
 * }</pre>
 */
public final class SearchParams {
  private final Map<String, Object> values;

  private SearchParams(Map<String, Object> values) {
    this.values = values;
  }

  /** A new builder. */
  public static Builder builder() {
    return new Builder(new LinkedHashMap<>());
  }

  /** A builder with the values of these parameters. */
  public Builder toBuilder() {
    return new Builder(new LinkedHashMap<>(values));
  }

  /** A copy with {@code cursor} set to the {@code nextCursor} of a previous page. */
  public SearchParams withCursor(@Nullable String cursor) {
    return toBuilder().cursor(cursor).build();
  }

  /** The cursor, or null. */
  public @Nullable String cursor() {
    Object c = values.get("cursor");
    return c instanceof String s ? s : null;
  }

  /** The request body: only the keys that were set. */
  ObjectNode toJson() {
    return Params.toJson(values);
  }

  @Override
  public String toString() {
    return "SearchParams" + Json.write(toJson());
  }

  @Override
  public boolean equals(@Nullable Object o) {
    return o instanceof SearchParams p && p.toJson().equals(toJson());
  }

  @Override
  public int hashCode() {
    return Objects.hash(toJson());
  }

  /**
   * Builder of {@link SearchParams}: the 19 filters plus the search keys. Setting a key to null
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

    /** Lower bound on the {@code orderBy} timestamp, sent unchanged. */
    public Builder from(@Nullable String from) {
      Params.set(values, "from", from);
      return this;
    }

    /** Lower bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder from(Instant from) {
      return from(Params.time(Objects.requireNonNull(from, "from")));
    }

    /** Lower bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder from(OffsetDateTime from) {
      return from(Params.time(Objects.requireNonNull(from, "from")));
    }

    /** Lower bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder from(ZonedDateTime from) {
      return from(Params.time(Objects.requireNonNull(from, "from")));
    }

    /** Lower bound, sent as {@code YYYY-MM-DD}. */
    public Builder from(LocalDate from) {
      return from(Params.date(Objects.requireNonNull(from, "from")));
    }

    /** Upper bound on the {@code orderBy} timestamp, sent unchanged. */
    public Builder to(@Nullable String to) {
      Params.set(values, "to", to);
      return this;
    }

    /** Upper bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder to(Instant to) {
      return to(Params.time(Objects.requireNonNull(to, "to")));
    }

    /** Upper bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder to(OffsetDateTime to) {
      return to(Params.time(Objects.requireNonNull(to, "to")));
    }

    /** Upper bound, sent as UTC ISO 8601 with milliseconds. */
    public Builder to(ZonedDateTime to) {
      return to(Params.time(Objects.requireNonNull(to, "to")));
    }

    /** Upper bound, sent as {@code YYYY-MM-DD}. */
    public Builder to(LocalDate to) {
      return to(Params.date(Objects.requireNonNull(to, "to")));
    }

    /** The timestamp to sort and filter on. Server default {@code publishedAt}. */
    public Builder orderBy(@Nullable String orderBy) {
      Params.set(values, "orderBy", orderBy);
      return this;
    }

    /** The timestamp to sort and filter on. */
    public Builder orderBy(OrderBy orderBy) {
      return orderBy(Objects.requireNonNull(orderBy, "orderBy").value());
    }

    /** {@code asc} or {@code desc} (lowercase). Server default {@code desc}. */
    public Builder order(@Nullable String order) {
      Params.set(values, "order", order);
      return this;
    }

    /** Sort direction. */
    public Builder order(SortOrder order) {
      return order(Objects.requireNonNull(order, "order").value());
    }

    /** Page size, 1 to 100. Server default 20. */
    public Builder limit(@Nullable Integer limit) {
      if (limit != null && (limit < 1 || limit > 100)) {
        throw new FinlightValidationException("limit", "limit must be between 1 and 100");
      }
      Params.set(values, "limit", limit);
      return this;
    }

    /** The {@code nextCursor} of the previous page. Never build or parse one yourself. */
    public Builder cursor(@Nullable String cursor) {
      Params.set(values, "cursor", cursor);
      return this;
    }

    /** Blocks to add: {@code content}, {@code companies}, {@code events}; at most 3. */
    public Builder include(@Nullable List<String> blocks) {
      Params.set(values, "include", blocks == null ? null : Params.include("include", blocks));
      return this;
    }

    /** Blocks to add: {@code content}, {@code companies}, {@code events}; at most 3. */
    public Builder include(String @Nullable ... blocks) {
      return include(blocks == null ? null : java.util.Arrays.asList(blocks));
    }

    /** Blocks to add; at most 3. */
    public Builder include(IncludeBlock... blocks) {
      return include(Params.toStrings(blocks));
    }

    /** Builds the parameters. */
    public SearchParams build() {
      return new SearchParams(new LinkedHashMap<>(values));
    }
  }
}
