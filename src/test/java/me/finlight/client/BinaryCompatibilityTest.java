package me.finlight.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 1.1.0 stays binary compatible with 1.0.0 apart from the stream/raw rename: every public builder
 * method of 1.0.0 is still declared by its own builder class, with the same parameter types and the
 * builder class as return type (so the JVM descriptor is unchanged). The lists are the public
 * builder methods of f5241e2 (1.0.0), minus {@code language} and {@code excludeEmptyContent} on
 * stream and raw, which are the intended rename.
 */
class BinaryCompatibilityTest {
  private static final List<String> SEARCH =
      List.of(
          "query|String",
          "sources|List<String>",
          "sources|String...",
          "optInSources|List<String>",
          "optInSources|String...",
          "excludeSources|List<String>",
          "excludeSources|String...",
          "sourceTypes|List<String>",
          "sourceTypes|String...",
          "sourceTypes|SourceType...",
          "excludeSourceTypes|List<String>",
          "excludeSourceTypes|String...",
          "excludeSourceTypes|SourceType...",
          "languages|List<String>",
          "languages|String...",
          "tickers|List<String>",
          "tickers|String...",
          "countries|List<String>",
          "countries|String...",
          "categories|List<String>",
          "categories|String...",
          "roles|List<String>",
          "roles|String...",
          "roles|CompanyRole...",
          "eventTypes|List<String>",
          "eventTypes|String...",
          "eventTypes|EventType...",
          "eventDirections|List<String>",
          "eventDirections|String...",
          "eventDirections|EventDirection...",
          "sectors|List<String>",
          "sectors|String...",
          "companyCountries|List<String>",
          "companyCountries|String...",
          "exchanges|List<String>",
          "exchanges|String...",
          "from|String",
          "from|Instant",
          "from|OffsetDateTime",
          "from|ZonedDateTime",
          "from|LocalDate",
          "to|String",
          "to|Instant",
          "to|OffsetDateTime",
          "to|ZonedDateTime",
          "to|LocalDate",
          "hasContent|Boolean",
          "minRelevance|Double",
          "minImportance|String",
          "minImportance|Importance",
          "orderBy|String",
          "orderBy|OrderBy",
          "order|String",
          "order|SortOrder",
          "limit|Integer",
          "cursor|String",
          "include|List<String>",
          "include|String...",
          "include|IncludeBlock...");

  private static final List<String> STREAM =
      List.of(
          "query|String",
          "sources|List<String>",
          "sources|String...",
          "excludeSources|List<String>",
          "excludeSources|String...",
          "optInSources|List<String>",
          "optInSources|String...",
          "sourceTypes|List<String>",
          "sourceTypes|String...",
          "sourceTypes|SourceType...",
          "excludeSourceTypes|List<String>",
          "excludeSourceTypes|String...",
          "excludeSourceTypes|SourceType...",
          "tickers|List<String>",
          "tickers|String...",
          "countries|List<String>",
          "countries|String...",
          "categories|List<String>",
          "categories|String...",
          "includeUpdates|Boolean",
          "include|List<String>",
          "include|String...",
          "include|IncludeBlock...");

  private static final List<String> RAW =
      List.of(
          "query|String",
          "sources|List<String>",
          "sources|String...",
          "excludeSources|List<String>",
          "excludeSources|String...",
          "sourceTypes|List<String>",
          "sourceTypes|String...",
          "sourceTypes|SourceType...",
          "excludeSourceTypes|List<String>",
          "excludeSourceTypes|String...",
          "excludeSourceTypes|SourceType...",
          "includeUpdates|Boolean");

  private static Class<?> type(String name) {
    return switch (name) {
      case "String" -> String.class;
      case "String..." -> String[].class;
      case "List<String>" -> List.class;
      case "Boolean" -> Boolean.class;
      case "Double" -> Double.class;
      case "Integer" -> Integer.class;
      case "Instant" -> Instant.class;
      case "OffsetDateTime" -> OffsetDateTime.class;
      case "ZonedDateTime" -> ZonedDateTime.class;
      case "LocalDate" -> LocalDate.class;
      case "SourceType..." -> SourceType[].class;
      case "CompanyRole..." -> CompanyRole[].class;
      case "EventType..." -> EventType[].class;
      case "EventDirection..." -> EventDirection[].class;
      case "Importance" -> Importance.class;
      case "OrderBy" -> OrderBy.class;
      case "SortOrder" -> SortOrder.class;
      case "IncludeBlock..." -> IncludeBlock[].class;
      default -> throw new AssertionError(name);
    };
  }

  private static void check(Class<?> builder, List<String> methods) throws Exception {
    for (String m : methods) {
      String[] parts = m.split("[|]");
      Class<?>[] params =
          java.util.Arrays.stream(parts[1].split(";"))
              .map(BinaryCompatibilityTest::type)
              .toArray(Class<?>[]::new);
      Method method = builder.getDeclaredMethod(parts[0], params);
      assertEquals(builder, method.getReturnType(), builder.getSimpleName() + "." + m);
      assertEquals(builder, method.getDeclaringClass());
      assertEquals(false, method.isBridge(), builder.getSimpleName() + "." + m + " is a bridge");
    }
  }

  @Test
  void searchBuilderKeepsItsMethods() throws Exception {
    check(SearchParams.Builder.class, SEARCH);
  }

  @Test
  void streamBuilderKeepsItsMethods() throws Exception {
    check(StreamParams.Builder.class, STREAM);
  }

  @Test
  void rawBuilderKeepsItsMethods() throws Exception {
    check(RawStreamParams.Builder.class, RAW);
  }
}
