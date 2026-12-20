package discord.ws;

import java.util.Collection;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

import org.springframework.stereotype.Component;

@Component
public class WsEventLog {
    public record Event(long ts, String dir, String payload) {
    }

    public record Info(String id, Long guildId, Long userId, long openedAt) {
    }

    private static int MAX = 200;
    private final Map<String, Deque<Event>> history = new ConcurrentHashMap<>();
    private final Map<String, Info> open = new ConcurrentHashMap<>();

    public void opened(String id) {
        open.put(id, new Info(id, null, null, System.currentTimeMillis()));

    }

    public void identified(String id, long guildId, long userId) {
        open.computeIfPresent(id, (k, i) -> new Info(id, guildId, userId, i.openedAt()));
    }

    public void closed(String id) {
        open.remove(id);
    }

    public void record(String id, String dir, String payload) {
        var q = history.computeIfAbsent(id, k -> new ConcurrentLinkedDeque<>());
        q.add(new Event(System.currentTimeMillis(), dir,
                payload.replaceAll("\"accessToken\":\"[^\"]*\"", "\"accessToken\":\"***\"")));
        while (q.size() > MAX) {
            q.poll();
        }
    }

    public Collection<Info> active() {
        return open.values();
    }

    public Collection<Event> history(String id) {
        return history.getOrDefault(id, new ConcurrentLinkedDeque<>());
    }
}
