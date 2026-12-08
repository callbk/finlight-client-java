package me.finlight.client;

import java.util.Iterator;
import java.util.LinkedHashSet;

/**
 * The event ids a stream has seen (contract 3.3). First in, first out: when the cache is full the
 * oldest id is forgotten, and a hit does not refresh the position. Capacity 0 remembers nothing, so
 * every frame counts as new. One cache belongs to one stream; it is never shared.
 */
final class EventIdCache {
  private final int capacity;
  private final LinkedHashSet<String> ids = new LinkedHashSet<>();

  EventIdCache(int capacity) {
    this.capacity = Math.max(0, capacity);
  }

  /** Remembers {@code eventId}; false when it was already known (a duplicate to drop). */
  synchronized boolean add(String eventId) {
    if (capacity == 0) {
      return true;
    }
    if (!ids.add(eventId)) {
      return false;
    }
    if (ids.size() > capacity) {
      Iterator<String> oldest = ids.iterator();
      oldest.next();
      oldest.remove();
    }
    return true;
  }

  synchronized int size() {
    return ids.size();
  }

  synchronized void clear() {
    ids.clear();
  }
}
