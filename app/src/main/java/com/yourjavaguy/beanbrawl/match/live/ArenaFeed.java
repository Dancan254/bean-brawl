package com.yourjavaguy.beanbrawl.match.live;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.match.engine.IdentityScrubber;
import com.yourjavaguy.beanbrawl.match.engine.TurnPlayer;
import com.yourjavaguy.beanbrawl.ui.ArenaState;
import com.yourjavaguy.beanbrawl.ui.ArenaStateCodec;
import com.yourjavaguy.beanbrawl.ui.ArenaTurn;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Pushes the arena of each match to its open browsers. Every event carries the whole arena
 * state, so a browser that reconnects or misses an event catches up with the next one.
 * Streamed text is scrubbed as a whole on each send, since a name can span two deltas.
 */
@Component
public class ArenaFeed {

    private static final long MIN_DELTA_INTERVAL_NANOS = 70_000_000;

    private final Map<UUID, Channel> channels = new ConcurrentHashMap<>();
    private final IdentityScrubber scrubber;

    public ArenaFeed(TurnPlayer turnPlayer) {
        this.scrubber = turnPlayer.scrubber();
    }

    public SseEmitter subscribe(UUID matchId, Function<UUID, ArenaState> loader) {
        var channel = channel(matchId, loader);
        var emitter = new SseEmitter(0L);
        emitter.onCompletion(() -> channel.emitters.remove(emitter));
        emitter.onError(error -> channel.emitters.remove(emitter));
        channel.emitters.add(emitter);
        send(channel, List.of(emitter));
        return emitter;
    }

    public ArenaState current(UUID matchId, Function<UUID, ArenaState> loader) {
        return channel(matchId, loader).snapshot(scrubber);
    }

    /** A graph step completed: the persisted state replaces the streamed text. */
    public void refresh(UUID matchId, ArenaState persisted) {
        var channel = channels.computeIfAbsent(matchId, id -> new Channel(persisted));
        synchronized (channel) {
            channel.base = persisted;
            channel.live = null;
        }
        send(channel, channel.emitters);
    }

    public void turnStarted(UUID matchId, Side side, int number) {
        var channel = channels.get(matchId);
        if (channel == null) {
            return;
        }
        synchronized (channel) {
            channel.live = new LiveTurn(side, number, new StringBuilder(), System.currentTimeMillis());
        }
        send(channel, channel.emitters);
    }

    public void delta(UUID matchId, String text) {
        var channel = channels.get(matchId);
        if (channel == null) {
            return;
        }
        boolean due;
        synchronized (channel) {
            if (channel.live == null) {
                return;
            }
            channel.live.text.append(text);
            long now = System.nanoTime();
            due = now - channel.lastSentNanos >= MIN_DELTA_INTERVAL_NANOS;
            if (due) {
                channel.lastSentNanos = now;
            }
        }
        if (due) {
            send(channel, channel.emitters);
        }
    }

    private Channel channel(UUID matchId, Function<UUID, ArenaState> loader) {
        return channels.computeIfAbsent(matchId, id -> new Channel(loader.apply(id)));
    }

    private void send(Channel channel, List<SseEmitter> emitters) {
        if (emitters.isEmpty()) {
            return;
        }
        var payload = ArenaStateCodec.encodeArenaState(channel.snapshot(scrubber));
        for (SseEmitter emitter : emitters) {
            try {
                synchronized (emitter) {
                    emitter.send(SseEmitter.event().data(payload));
                }
            } catch (IOException | IllegalStateException disconnected) {
                // The browser went away: Spring MVC completes the emitter, which removes it
                channel.emitters.remove(emitter);
            }
        }
    }

    private static final class Channel {

        private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
        private ArenaState base;
        private @Nullable LiveTurn live;
        private long lastSentNanos;

        private Channel(ArenaState base) {
            this.base = base;
        }

        private synchronized ArenaState snapshot(IdentityScrubber scrubber) {
            if (live == null) {
                return base;
            }
            var turn = new ArenaTurn("live", live.number, live.side.name(), scrubber.scrub(live.text.toString()), true,
                    live.startedAtMs, 0, 0, 0, 0, null, null, "STREAMING", 0, 0);
            return ArenaStateCodec.withLiveTurn(base, turn);
        }
    }

    private record LiveTurn(Side side, int number, StringBuilder text, long startedAtMs) {
    }
}
