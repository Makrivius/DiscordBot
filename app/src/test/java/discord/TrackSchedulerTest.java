package discord;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import discord.audioPlayer.TrackScheduler;
import discord.audioPlayer.interfaces.PlayerInterface;
import discord.audioPlayer.interfaces.TrackInterface;

class FakePlayer implements PlayerInterface {
    TrackInterface current;
    boolean paused;
    Runnable onEnd = () -> {
    };

    public TrackInterface getCurrentTrack() {
        return current;
    }

    public void setPosition(long p) {
    }

    public long getCurrentPosition() {
        return 0;
    }

    public boolean isPaused() {
        return paused;
    }

    public CompletableFuture<PlayResult> requestPlay(TrackInterface t) {
        current = t;
        return CompletableFuture.completedFuture(PlayResult.STARTED);
    }

    public void resume() {
        paused = false;
    }

    public void pause() {
        paused = true;
    }

    public void setBroadcastFunction(Runnable r) {
    }

    public void setOnTrackEnd(Runnable r) {
        onEnd = r;
    }

    public CompletableFuture<LoadResult> load(String q) {
        return null;
    }
}

class TrackSchedulerTest {
    FakePlayer player = new FakePlayer();
    TrackScheduler s = new TrackScheduler(1L, player, Executors.newSingleThreadScheduledExecutor());

    @Test
    void firstEnqueuedTrackStartsPlaying() {
        s.enqueue(track("a"));
        assertEquals(0, s.getCurrentIndex());
        assertEquals("a", player.current.getIdentifier());
    }

    @Test
    void trackEndAdvancesToNext() {
        s.enqueue(track("a"));
        s.enqueue(track("b"));
        player.onEnd.run();
        assertEquals(1, s.getCurrentIndex());
    }

    TrackInterface track(String id) {
        return new TrackInterface() {
            String trackId = id;
            String queueId = UUID.randomUUID().toString();

            @Override
            public String getTitle() {
                return trackId;
            }

            @Override
            public String getQueueId() {
                return queueId;
            }

            @Override
            public String getIdentifier() {
                return trackId;
            }

            @Override
            public String getAuthor() {
                return "No author";
            }

            @Override
            public long getDurationMs() {
                return 1000;
            }

        };
    }
}