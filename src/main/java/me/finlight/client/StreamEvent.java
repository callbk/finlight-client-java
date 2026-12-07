package me.finlight.client;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * An element of a stream: {@link Created}, {@link Updated} or {@link Other} (an event this SDK
 * version does not know). {@code article.created} and {@code article.updated} for the same article
 * are two elements; a frame whose {@link #eventId()} was already seen is dropped.
 *
 * <pre>{@code
 * if (event instanceof StreamEvent.Created created) {
 *   System.out.println(created.data().title());
 * }
 * }</pre>
 */
public abstract sealed class StreamEvent
    permits StreamEvent.Created, StreamEvent.Updated, StreamEvent.Other {
  private final StreamEventName event;
  private final String rawJson;
  private final @Nullable String eventId;
  private final @Nullable String occurredAt;
  private final @Nullable Integer payloadVersion;
  private final @Nullable List<String> changedFields;

  private StreamEvent(StreamEventName event, String rawJson, Frames.@Nullable ArticleFrame meta) {
    this.event = event;
    this.rawJson = rawJson;
    this.eventId = meta == null ? null : meta.eventId();
    this.occurredAt = meta == null ? null : meta.occurredAt();
    this.payloadVersion = meta == null ? null : meta.payloadVersion();
    this.changedFields = meta == null ? null : meta.changedFields();
  }

  /** {@code created}, {@code updated} or {@code other}. */
  public abstract StreamEventKind kind();

  /** The wire name of the frame, for example {@code article.created}. Open. */
  public StreamEventName event() {
    return event;
  }

  /** The article, or null for {@link Other}. */
  public abstract @Nullable Article data();

  /**
   * The id of this event, the same on every replay of it (after a reconnect or a renewal); null
   * when the frame had none. The stream drops a frame whose id it has seen.
   */
  public @Nullable String eventId() {
    return eventId;
  }

  /** When the event happened, as sent; null when the frame had none. */
  public @Nullable String occurredAt() {
    return occurredAt;
  }

  /** {@link #occurredAt()} parsed strictly (RFC 3339), or null. */
  public @Nullable Instant occurredAtTime() {
    return Times.parse(occurredAt);
  }

  /** The payload version of the frame (3), or null when the frame had none. */
  public @Nullable Integer payloadVersion() {
    return payloadVersion;
  }

  /** Fields that changed on {@code article.updated}; null when the frame did not send them. */
  public @Nullable List<String> changedFields() {
    return changedFields;
  }

  /** The whole frame as received. */
  public String rawJson() {
    return rawJson;
  }

  @Override
  public String toString() {
    Article a = data();
    return "StreamEvent{" + kind() + ", " + event + (a == null ? "" : ", " + a.id()) + "}";
  }

  /** {@code article.created}: a new article (also the initial push after each subscribe). */
  public static final class Created extends StreamEvent {
    private final Article data;

    Created(StreamEventName event, Article data, String rawJson) {
      this(event, data, rawJson, null);
    }

    Created(
        StreamEventName event, Article data, String rawJson, Frames.@Nullable ArticleFrame meta) {
      super(event, rawJson, meta);
      this.data = data;
    }

    @Override
    public StreamEventKind kind() {
      return StreamEventKind.CREATED;
    }

    @Override
    public Article data() {
      return data;
    }
  }

  /** {@code article.updated}: needs {@code includeUpdates}. */
  public static final class Updated extends StreamEvent {
    private final Article data;

    Updated(StreamEventName event, Article data, String rawJson) {
      this(event, data, rawJson, null);
    }

    Updated(
        StreamEventName event, Article data, String rawJson, Frames.@Nullable ArticleFrame meta) {
      super(event, rawJson, meta);
      this.data = data;
    }

    @Override
    public StreamEventKind kind() {
      return StreamEventKind.UPDATED;
    }

    @Override
    public Article data() {
      return data;
    }
  }

  /** An event this SDK version does not know. Not an error; the stream goes on. */
  public static final class Other extends StreamEvent {
    Other(StreamEventName event, String rawJson) {
      super(event, rawJson, null);
    }

    @Override
    public StreamEventKind kind() {
      return StreamEventKind.OTHER;
    }

    @Override
    public @Nullable Article data() {
      return null;
    }
  }
}
