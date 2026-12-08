package me.finlight.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Channel parity: one filter set for search, stream and rawStream, the raw subset, frame metadata,
 * dedupe on eventId, clientNonce. Mocks and kit fixtures only.
 */
@Timeout(120)
class ChannelParityTest {
  /** contract.md 2.2, copied by hand (not derived from the SDK). */
  private static final List<String> ARTICLE_KEYS =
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

  /** contract.md 3.2, copied by hand. */
  private static final List<String> RAW_KEYS =
      List.of(
          "query", "sources", "excludeSources", "sourceTypes", "excludeSourceTypes", "languages");

  private static final String ADMITTED =
      "{\"event\":\"connection.admitted\",\"payloadVersion\":3,\"data\":{\"leaseId\":\"l1\",\"serverNow\":1,\"clientNonce\":\"n\"}}";

  private static final JsonNode SKELETON =
      Kit.load("fixtures/decode/raw-skeleton.json").get("wire");

  private static String frame(String event, String eventId, String articleId) {
    ObjectNode a = SKELETON.deepCopy();
    a.put("id", articleId);
    a.put("link", "https://news.example.com/" + articleId);
    return "{\"eventId\":\""
        + eventId
        + "\",\"event\":\""
        + event
        + "\",\"occurredAt\":\"2026-12-01T10:00:00.000Z\",\"payloadVersion\":3,\"data\":"
        + a
        + "}";
  }

  private static ObjectNode allFilters() {
    return (ObjectNode)
        Kit.parse(
            "{\"query\":\"ticker:XMPL\",\"sources\":[\"a.example.com\"],"
                + "\"optInSources\":[\"b.example.com\"],\"excludeSources\":[\"c.example.com\"],"
                + "\"sourceTypes\":[\"newswire\"],\"excludeSourceTypes\":[\"blog\"],"
                + "\"languages\":[\"en\",\"de\"],\"tickers\":[\"XMPL\"],\"countries\":[\"US\"],"
                + "\"categories\":[\"markets\"],\"hasContent\":false,\"roles\":[\"subject\"],"
                + "\"minRelevance\":0.5,\"sectors\":[\"Energy\"],\"companyCountries\":[\"DE\"],"
                + "\"exchanges\":[\"XNAS\"],\"eventTypes\":[\"mna\"],"
                + "\"eventDirections\":[\"positive\"],\"minImportance\":\"high\"}");
  }

  private static ObjectNode only(ObjectNode all, List<String> keys) {
    ObjectNode o = Kit.MAPPER.createObjectNode();
    keys.forEach(k -> o.set(k, all.get(k)));
    return o;
  }

  private static ObjectNode withFrameKeys(JsonNode params, String nonce) {
    ObjectNode o = Kit.MAPPER.createObjectNode();
    o.put("payloadVersion", 3);
    o.setAll((ObjectNode) params);
    o.put("clientNonce", nonce);
    return o;
  }

  private static void waitLong(BooleanSupplier condition, String what) {
    long end = System.currentTimeMillis() + 60_000;
    while (!condition.getAsBoolean()) {
      if (System.currentTimeMillis() > end) {
        throw new AssertionError("timed out waiting for " + what);
      }
      try {
        Thread.sleep(2);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new AssertionError(e);
      }
    }
  }

  private static StreamProbe start(WsServer ws, boolean raw, ObjectNode params) {
    return new StreamProbe(ws, "n")
        .start(Kit.API_KEY, raw, params, StreamOptions.defaults(), b -> {});
  }

  private static List<String> kinds(StreamProbe p) {
    return p.articleItems().stream().map(e -> e.kind().value() + ":" + e.eventId()).toList();
  }

  // --- key lists and builders: one place -------------------------------------------------------

  @Test
  void rawKeysAreASubsetOfTheArticleKeys() {
    assertTrue(ARTICLE_KEYS.containsAll(RAW_KEYS));
  }

  private static Set<String> filterMethods(Class<?> builder) {
    return Arrays.stream(builder.getMethods())
        .map(Method::getName)
        .filter(ARTICLE_KEYS::contains)
        .collect(Collectors.toSet());
  }

  @Test
  void searchAndStreamBuildersHaveExactlyTheNineteenFilters() {
    assertEquals(new HashSet<>(ARTICLE_KEYS), filterMethods(SearchParams.Builder.class));
    assertEquals(new HashSet<>(ARTICLE_KEYS), filterMethods(StreamParams.Builder.class));
  }

  @Test
  void rawBuilderHasExactlyTheRawSubset() {
    assertEquals(new HashSet<>(RAW_KEYS), filterMethods(RawStreamParams.Builder.class));
  }

  /** What raw does not deliver cannot be set; the compiler says no. */
  @Test
  void rawBuilderCannotCarryEnrichmentOrInclude() {
    Set<String> methods =
        Arrays.stream(RawStreamParams.Builder.class.getMethods())
            .map(Method::getName)
            .collect(Collectors.toSet());
    for (String key :
        List.of(
            "roles",
            "minRelevance",
            "eventTypes",
            "eventDirections",
            "minImportance",
            "sectors",
            "companyCountries",
            "exchanges",
            "tickers",
            "countries",
            "categories",
            "hasContent",
            "optInSources",
            "include",
            "payloadVersion",
            "language",
            "excludeEmptyContent")) {
      assertFalse(methods.contains(key), "raw has no " + key);
    }
    assertTrue(methods.contains("includeUpdates"));
    assertTrue(methods.contains("clientNonce"));
  }

  @Test
  void renamedAndRestOnlyKeysAreNotOnTheStreamBuilders() {
    for (Class<?> b : List.of(StreamParams.Builder.class, RawStreamParams.Builder.class)) {
      Set<String> methods =
          Arrays.stream(b.getMethods()).map(Method::getName).collect(Collectors.toSet());
      for (String key :
          List.of(
              "language",
              "excludeEmptyContent",
              "source",
              "from",
              "to",
              "orderBy",
              "order",
              "limit",
              "cursor",
              "payloadVersion",
              "includeContent",
              "includeEntities",
              "includeEvents",
              "extended")) {
        assertFalse(methods.contains(key), b.getSimpleName() + " has no " + key);
      }
    }
  }

  @Test
  void everyFilterBuildsTheSameWireKeyOnSearchAndStream() {
    ObjectNode all = allFilters();
    assertEquals(new HashSet<>(ARTICLE_KEYS), new HashSet<>(Kit.fieldNames(all)));
    assertEquals(all, SdkCalls.search(all).toJson());
    assertEquals(all, SdkCalls.stream(all).toJson());
    ObjectNode raw = only(all, RAW_KEYS);
    assertEquals(raw, SdkCalls.rawStream(raw).toJson());
  }

  // --- frames: all filters reach the wire, absent / false / [] ----------------------------------

  @Test
  void allNineteenFiltersReachTheStreamFrame() throws Exception {
    try (WsServer ws = new WsServer()) {
      ObjectNode all = allFilters();
      all.put("includeUpdates", true);
      all.set("include", Kit.parse("[\"companies\",\"events\"]"));
      StreamProbe p = start(ws, false, SdkCalls.stream(all).toJson());
      assertEquals(withFrameKeys(all, "n"), ws.nextDial("dial").conn().nextSubscribe());
      p.stop();
    }
  }

  @Test
  void rawFiltersReachTheRawFrame() throws Exception {
    try (WsServer ws = new WsServer()) {
      ObjectNode raw = only(allFilters(), RAW_KEYS);
      StreamProbe p = start(ws, true, SdkCalls.rawStream(raw).toJson());
      assertEquals(withFrameKeys(raw, "n"), ws.nextDial("dial").conn().nextSubscribe());
      p.stop();
    }
  }

  /** False, 0 and [] are set values and go out; unset filters are absent. */
  @Test
  void falseZeroAndEmptyListsGoOutAndUnsetKeysAreAbsent() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamParams params =
          StreamParams.builder()
              .query("q")
              .hasContent(false)
              .tickers(List.of())
              .sources(List.of())
              .roles(List.of())
              .minRelevance(0.0)
              .build();
      StreamProbe p = start(ws, false, params.toJson());
      assertEquals(
          Kit.parse(
              "{\"payloadVersion\":3,\"query\":\"q\",\"hasContent\":false,\"tickers\":[],"
                  + "\"sources\":[],\"roles\":[],\"minRelevance\":0.0,\"clientNonce\":\"n\"}"),
          ws.nextDial("dial").conn().nextSubscribe());
      p.stop();
    }
    try (WsServer ws = new WsServer()) {
      RawStreamParams params =
          RawStreamParams.builder().sources(List.of()).excludeSourceTypes(List.of()).build();
      StreamProbe p = start(ws, true, params.toJson());
      assertEquals(
          Kit.parse(
              "{\"payloadVersion\":3,\"sources\":[],\"excludeSourceTypes\":[],\"clientNonce\":\"n\"}"),
          ws.nextDial("dial").conn().nextSubscribe());
      p.stop();
    }
    try (WsServer ws = new WsServer()) {
      StreamProbe p = start(ws, false, StreamParams.builder().build().toJson());
      assertEquals(
          Kit.parse("{\"payloadVersion\":3,\"clientNonce\":\"n\"}"),
          ws.nextDial("dial").conn().nextSubscribe());
      p.stop();
    }
  }

  @Test
  void settingNullRemovesTheKey() {
    StreamParams p =
        StreamParams.builder().hasContent(true).hasContent(null).languages("en").build();
    assertEquals(Kit.parse("{\"languages\":[\"en\"]}"), p.toJson());
  }

  // --- local value checks, mirrored from search --------------------------------------------------

  @Test
  void languagesMustNotBeEmptyAndMinRelevanceIsBoundedOnEveryChannel() {
    List<java.util.function.Supplier<Object>> emptyLanguages =
        List.of(
            () -> SearchParams.builder().languages(List.of()),
            () -> StreamParams.builder().languages(List.of()),
            () -> RawStreamParams.builder().languages(List.of()));
    for (var call : emptyLanguages) {
      FinlightValidationException e = assertThrows(FinlightValidationException.class, call::get);
      assertEquals("languages", e.param());
    }
    for (double bad : new double[] {-0.1, 1.1, Double.NaN}) {
      assertThrows(
          FinlightValidationException.class, () -> SearchParams.builder().minRelevance(bad));
      FinlightValidationException e =
          assertThrows(
              FinlightValidationException.class, () -> StreamParams.builder().minRelevance(bad));
      assertEquals("minRelevance", e.param());
    }
    StreamParams.builder().minRelevance(0.0).minRelevance(1.0);
  }

  @Test
  void aNullTypedVarargNamesItsParameter() {
    assertEquals(
        "roles",
        assertThrows(
                FinlightValidationException.class,
                () -> SearchParams.builder().roles((CompanyRole[]) null))
            .param());
    assertEquals(
        "eventTypes",
        assertThrows(
                FinlightValidationException.class,
                () -> StreamParams.builder().eventTypes(EventType.EARNINGS, null))
            .param());
    assertEquals(
        "sourceTypes",
        assertThrows(
                FinlightValidationException.class,
                () -> RawStreamParams.builder().sourceTypes((SourceType[]) null))
            .param());
  }

  // --- clientNonce -------------------------------------------------------------------------------

  @Test
  void clientNonceMustNotBeEmpty() {
    assertThrows(FinlightValidationException.class, () -> StreamParams.builder().clientNonce(""));
    assertThrows(
        FinlightValidationException.class, () -> RawStreamParams.builder().clientNonce(""));
  }

  @Test
  void aCallerNonceGoesOutOnEveryConnectionAndNeverInTheUrl() throws Exception {
    for (boolean raw : new boolean[] {false, true}) {
      try (WsServer ws = new WsServer()) {
        ObjectNode params =
            raw
                ? RawStreamParams.builder().clientNonce("mine-1").build().toJson()
                : StreamParams.builder().clientNonce("mine-1").build().toJson();
        // no test-hook nonce: the SDK's own choice is in play
        StreamProbe p = new StreamProbe(ws, null);
        p.start(Kit.API_KEY, raw, params, StreamOptions.defaults(), b -> {});
        WsServer.Dial d1 = ws.nextDial("dial");
        assertFalse(d1.head().contains("mine-1"), "never in the URL or headers");
        assertEquals("mine-1", d1.conn().nextSubscribe().get("clientNonce").asText());
        d1.conn().close(1001);
        StreamProbe.waitFor(() -> !p.scheduled.isEmpty(), "a reconnect");
        p.advance(p.scheduled.get(0).dueAt() - p.clock.millis());
        WsServer.Conn c2 = ws.nextDial("redial").conn();
        assertEquals("mine-1", c2.nextSubscribe().get("clientNonce").asText());
        p.stop();
      }
    }
  }

  @Test
  void withoutACallerNonceEveryConnectionGetsItsOwn() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamProbe p = new StreamProbe(ws, null);
      p.start(
          Kit.API_KEY,
          false,
          StreamParams.builder().build().toJson(),
          StreamOptions.defaults(),
          b -> {});
      WsServer.Conn c1 = ws.nextDial("dial").conn();
      String n1 = c1.nextSubscribe().get("clientNonce").asText();
      assertTrue(n1.startsWith("c-") && n1.length() > 3, n1);
      c1.close(1001);
      StreamProbe.waitFor(() -> !p.scheduled.isEmpty(), "a reconnect");
      p.advance(p.scheduled.get(0).dueAt() - p.clock.millis());
      String n2 = ws.nextDial("redial").conn().nextSubscribe().get("clientNonce").asText();
      assertNotEquals(n1, n2);
      p.stop();
    }
  }

  // --- frame metadata ----------------------------------------------------------------------------

  @Test
  void itemsCarryTheFrameMetadata() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamProbe p = start(ws, false, StreamParams.builder().build().toJson());
      WsServer.Conn c = ws.nextDial("dial").conn();
      c.send(ADMITTED);
      ObjectNode f = (ObjectNode) Kit.parse(frame("article.updated", "evt_9", "A1"));
      f.putArray("changedFields").add("title").add("summary");
      c.send(f);
      StreamProbe.waitFor(() -> p.items.size() == 1, "an item");
      StreamEvent e = p.items.get(0);
      assertEquals("evt_9", e.eventId());
      assertEquals("2026-12-01T10:00:00.000Z", e.occurredAt());
      assertEquals(java.time.Instant.parse("2026-12-01T10:00:00Z"), e.occurredAtTime());
      assertEquals(3, e.payloadVersion());
      assertEquals(List.of("title", "summary"), e.changedFields());
      p.stop();
    }
  }

  @Test
  void aFrameWithoutMetadataIsDeliveredEveryTimeAndOddTypesAreNull() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamProbe p = start(ws, false, StreamParams.builder().build().toJson());
      WsServer.Conn c = ws.nextDial("dial").conn();
      c.send(ADMITTED);
      ObjectNode bare = (ObjectNode) Kit.parse(frame("article.created", "x", "A1"));
      bare.remove(List.of("eventId", "occurredAt", "payloadVersion"));
      c.send(bare);
      c.send(bare);
      ObjectNode odd = bare.deepCopy();
      odd.put("eventId", 5);
      odd.put("occurredAt", true);
      odd.put("payloadVersion", "3");
      odd.put("changedFields", "title");
      odd.put("somethingNew", 1);
      c.send(odd);
      StreamProbe.waitFor(() -> p.items.size() == 3, "three items");
      assertTrue(p.duplicates.isEmpty());
      for (StreamEvent e : p.items) {
        assertNull(e.eventId());
        assertNull(e.occurredAt());
        assertNull(e.occurredAtTime());
        assertNull(e.payloadVersion());
        assertNull(e.changedFields());
      }
      p.stop();
    }
  }

  // --- dedupe ------------------------------------------------------------------------------------

  /** The cache is taken over by the reconnect; a new eventId passes. */
  @Test
  void aReplayAfterAReconnectIsDroppedAndAnUpdatePasses() throws Exception {
    for (boolean raw : new boolean[] {false, true}) {
      try (WsServer ws = new WsServer()) {
        ObjectNode params =
            raw
                ? RawStreamParams.builder().includeUpdates(true).build().toJson()
                : StreamParams.builder().includeUpdates(true).build().toJson();
        StreamProbe p = start(ws, raw, params);
        WsServer.Conn c1 = ws.nextDial("dial").conn();
        c1.send(ADMITTED);
        c1.send(frame("article.created", "evt_1", "A1"));
        StreamProbe.waitFor(() -> p.items.size() == 1, "the first item");
        c1.close(1001);
        StreamProbe.waitFor(() -> !p.scheduled.isEmpty(), "a reconnect");
        assertEquals(ReconnectReason.CLOSED, p.scheduled.get(0).reason());
        p.advance(p.scheduled.get(0).dueAt() - p.clock.millis());
        WsServer.Conn c2 = ws.nextDial("redial").conn();
        c2.send(ADMITTED);
        c2.send(frame("article.created", "evt_1", "A1"));
        StreamProbe.waitFor(() -> p.duplicates.size() == 1, "the replay dropped");
        assertEquals(List.of("evt_1"), p.duplicates);
        c2.send(frame("article.updated", "evt_2", "A1"));
        StreamProbe.waitFor(() -> p.items.size() == 2, "the update");
        assertEquals(List.of("created:evt_1", "updated:evt_2"), kinds(p));
        p.stop();
      }
    }
  }

  /** Two streams of one client never share a cache. */
  @Test
  void twoStreamsOfOneClientDoNotShareACache() throws Exception {
    try (WsServer ws = new WsServer()) {
      FinlightClient client =
          new FinlightClient(
              FinlightConfig.builder(Kit.API_KEY)
                  .wssUrl(ws.url())
                  .baseUrl("http://127.0.0.1:9")
                  .build());
      List<StreamEvent> one = new CopyOnWriteArrayList<>();
      List<StreamEvent> two = new CopyOnWriteArrayList<>();
      try {
        client.stream(StreamParams.builder().include("companies").build(), one::add);
        client.stream(StreamParams.builder().include("events").build(), two::add);
        WsServer.Conn a = ws.nextDial("first dial").conn();
        WsServer.Conn b = ws.nextDial("second dial").conn();
        String same = frame("article.created", "evt_same", "A1");
        a.send(same);
        b.send(same);
        waitLong(() -> one.size() == 1 && two.size() == 1, "one item on each stream");
        assertEquals("evt_same", one.get(0).eventId());
        assertEquals("evt_same", two.get(0).eventId());
      } finally {
        client.close();
      }
    }
  }

  /** The cache holds DEDUPE_CACHE_SIZE ids; the oldest is forgotten first. */
  @Test
  void theCacheIsBoundedAndForgetsTheOldestFirst() throws Exception {
    assertEquals(10_000, FinlightConfig.DEDUPE_CACHE_SIZE);
    assertEquals(
        FinlightConfig.DEDUPE_CACHE_SIZE,
        FinlightConfig.builder(Kit.API_KEY).build().dedupeCacheSize());
    int n = FinlightConfig.DEDUPE_CACHE_SIZE + 1;
    try (WsServer ws = new WsServer()) {
      StreamProbe p = start(ws, true, RawStreamParams.builder().build().toJson());
      WsServer.Conn c = ws.nextDial("dial").conn();
      c.send(ADMITTED);
      for (int i = 1; i <= n; i++) {
        c.send(frame("article.created", "evt_" + i, "A" + i));
      }
      waitLong(() -> p.items.size() == n, "all " + n + " items");
      assertTrue(p.duplicates.isEmpty());
      c.send(frame("article.created", "evt_2", "A2"));
      waitLong(() -> p.duplicates.size() == 1, "evt_2 dropped");
      c.send(frame("article.created", "evt_" + n, "A" + n));
      waitLong(() -> p.duplicates.size() == 2, "the newest dropped");
      assertEquals(List.of("evt_2", "evt_" + n), p.duplicates);
      c.send(frame("article.created", "evt_1", "A1"));
      waitLong(() -> p.items.size() == n + 1, "evt_1 delivered again");
      assertEquals("evt_1", p.items.get(n).eventId());
      p.stop();
    }
  }

  @Test
  void aHitDoesNotRefreshThePosition() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamProbe p =
          new StreamProbe(ws, "n")
              .start(
                  Kit.API_KEY,
                  true,
                  RawStreamParams.builder().build().toJson(),
                  StreamOptions.defaults(),
                  b -> b.dedupeCacheSize(2));
      WsServer.Conn c = ws.nextDial("dial").conn();
      c.send(frame("article.created", "evt_1", "A1"));
      c.send(frame("article.created", "evt_2", "A2"));
      c.send(frame("article.created", "evt_1", "A1")); // a hit: FIFO, not LRU
      c.send(frame("article.created", "evt_3", "A3")); // evicts evt_1, not evt_2
      c.send(frame("article.created", "evt_1", "A1")); // forgotten: delivered
      StreamProbe.waitFor(() -> p.items.size() == 4, "four items");
      assertEquals(List.of("evt_1"), p.duplicates);
      assertEquals(
          List.of("evt_1", "evt_2", "evt_3", "evt_1"),
          p.items.stream().map(StreamEvent::eventId).toList());
      p.stop();
    }
  }

  @Test
  void dedupeCacheSizeZeroTurnsDedupeOff() throws Exception {
    try (WsServer ws = new WsServer()) {
      StreamProbe p =
          new StreamProbe(ws, "n")
              .start(
                  Kit.API_KEY,
                  false,
                  StreamParams.builder().build().toJson(),
                  StreamOptions.defaults(),
                  b -> b.dedupeCacheSize(0));
      WsServer.Conn c = ws.nextDial("dial").conn();
      c.send(frame("article.created", "evt_1", "A1"));
      c.send(frame("article.created", "evt_1", "A1"));
      StreamProbe.waitFor(() -> p.items.size() == 2, "both delivered");
      assertTrue(p.duplicates.isEmpty());
      p.stop();
    }
  }

  @Test
  void aSizeAboveTheCapIsCappedWithOneWarning() {
    Logger jul = Logger.getLogger("finlight");
    List<String> lines = new ArrayList<>();
    Handler capture =
        new Handler() {
          @Override
          public void publish(LogRecord r) {
            if (r.getLevel().intValue() >= Level.WARNING.intValue()) {
              lines.add(String.valueOf(r.getMessage()));
            }
          }

          @Override
          public void flush() {}

          @Override
          public void close() {}
        };
    jul.addHandler(capture);
    try {
      FinlightConfig big = FinlightConfig.builder(Kit.API_KEY).dedupeCacheSize(50_000).build();
      assertEquals(10_000, big.dedupeCacheSize());
      assertEquals(List.of("dedupeCacheSize 50000 is above the maximum; using 10000"), lines);
      big.toBuilder().build();
      assertEquals(1, lines.size(), "copying a resolved config does not warn again");
      lines.clear();
      assertEquals(
          10_000,
          FinlightConfig.builder(Kit.API_KEY).dedupeCacheSize(10_000).build().dedupeCacheSize());
      assertEquals(
          0, FinlightConfig.builder(Kit.API_KEY).dedupeCacheSize(0).build().dedupeCacheSize());
      assertEquals(
          500, FinlightConfig.builder(Kit.API_KEY).dedupeCacheSize(500).build().dedupeCacheSize());
      assertTrue(lines.isEmpty());
      assertThrows(
          FinlightValidationException.class,
          () -> FinlightConfig.builder(Kit.API_KEY).dedupeCacheSize(-1));
    } finally {
      jul.removeHandler(capture);
    }
  }
}
