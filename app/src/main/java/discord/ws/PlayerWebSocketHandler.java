package discord.ws;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import discord.audioPlayer.PlayerStateDTO;
import discord.audioPlayer.TrackScheduler;
import discord.commands.Command;
import discord.commands.CommandContext;
import discord.commands.CommandRegistry;
import discord.guild.SessionRegistry;
import discord.guild.VoiceConnector;
import discord.http.AuthService;
import discord.services.GuildAccessService;
import discord.util.JsonUtil;
import net.dv8tion.jda.api.JDA;

@Component
public class PlayerWebSocketHandler extends TextWebSocketHandler {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final Gson gson = new Gson();

    private final SessionRegistry sessions;
    private final CommandRegistry registry;
    private final JDA jda;
    private final VoiceConnector voiceConnector;
    private final AuthService authService;
    private final GuildAccessService guildAccessService;
    private final WsEventLog eventLog;

    private final Map<String, Long> sessionToGuild = new ConcurrentHashMap<>();
    private final Map<String, Consumer<PlayerStateDTO>> listeners = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> helloTimeouts = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> schedulerTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService pingScheduler = Executors.newSingleThreadScheduledExecutor();

    public PlayerWebSocketHandler(SessionRegistry sessions, CommandRegistry registry, JDA jda, AuthService authService,
            GuildAccessService guildAccessService, WsEventLog eventLog, VoiceConnector voiceConnector) {
        this.sessions = sessions;
        this.registry = registry;
        this.jda = jda;
        this.authService = authService;
        this.guildAccessService = guildAccessService;
        this.eventLog = eventLog;
        this.voiceConnector = voiceConnector;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        helloTimeouts.put(session.getId(), pingScheduler.schedule(() -> closeQuietly(session), 5, TimeUnit.SECONDS));

        schedulerTasks.put(session.getId(), pingScheduler.scheduleAtFixedRate(() -> {
            try {
                if (session.isOpen())
                    session.sendMessage(new PingMessage());
            } catch (Exception e) {
                log.warn("Ping failed", e);
            }
        }, 10, 10, TimeUnit.SECONDS));
        eventLog.opened(session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonObject json = gson.fromJson(message.getPayload(), JsonObject.class);
        String type = json.get("type").getAsString();

        if (type.equals("hello")) {
            handleHello(session, json);
            return;
        }

        Long guildId = sessionToGuild.get(session.getId());

        if (guildId == null) {
            closeQuietly(session);
            return;
        }

        long userId = (long) session.getAttributes().get("userId");
        if (!guildAccessService.isInVoice(guildId, userId)) {
            sendQuietly(session, gson.toJson(Map.of("type", "error", "message", "not in voice")));
            return;
        }

        Map<String, String> named = JsonUtil.toStringMap(json, "type");
        Command cmd = registry.get(type);
        if (cmd == null) {
            log.warn("Unknown command received: '{}' (guild {})", type, guildId);
            return;
        }
        CommandContext ctx = new CommandContext(jda.getGuildById(guildId), sessions.getScheduler(guildId),
                sessions.getLoader(guildId), java.util.List.of(), named, msg -> {
                }, err -> {
                    log.error("WS command error: {}", err);
                }, payload -> {
                    sendQuietly(session, gson.toJson(Map.of("type", "searchResults", "results", payload)));
                });
        try {
            cmd.execute(ctx);
        } catch (Exception e) {
            log.error("Action failed", e);
        }
        eventLog.record(session.getId(), "IN", message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        Long guildId = sessionToGuild.remove(session.getId());
        Consumer<PlayerStateDTO> listener = listeners.remove(session.getId());
        if (guildId != null && listener != null) {
            sessions.getScheduler(guildId).removeListener(listener);
        }
        cancelHelloTimeout(session);
        ScheduledFuture<?> ping = schedulerTasks.remove(session.getId());
        if (ping != null)
            ping.cancel(false);
        eventLog.closed(session.getId());
    }

    private void handleHello(WebSocketSession session, JsonObject json) {
        if (sessionToGuild.containsKey(session.getId()))
            return;
        try {
            var user = authService.verify(json.get("accessToken").getAsString());
            long guildId = json.get("guildId").getAsLong();

            if (user.isEmpty() || !guildAccessService.isInVoice(guildId, user.get().id())) {

                log.warn("hello: user {} not in voice in guild {}", user.isEmpty() ? "empty user" : user.get().id(),
                        guildId);
                closeQuietly(session);
                return;
            }
            cancelHelloTimeout(session);
            session.getAttributes().put("userId", user.get().id());
            sessionToGuild.put(session.getId(), guildId);

            eventLog.identified(session.getId(), guildId, user.get().id());

            TrackScheduler manager = sessions.getScheduler(guildId);
            Consumer<PlayerStateDTO> listener = state -> sendQuietly(session, gson.toJson(state));
            listeners.put(session.getId(), listener);
            manager.onStateChange(listener);

            voiceConnector.ensureConnected(jda.getGuildById(guildId), user.get().id());
            sendQuietly(session, gson.toJson(manager.snapshot()));

        } catch (Exception e) {
            closeQuietly(session);
            log.error("Exception on 'hello' handle: {}", e.getMessage());
        }
    }

    private void cancelHelloTimeout(WebSocketSession session) {
        ScheduledFuture<?> timeout = helloTimeouts.remove(session.getId());
        if (timeout != null) {
            timeout.cancel(false);
        }
    }

    private void sendQuietly(WebSocketSession session, String text) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(text));
                eventLog.record(session.getId(), "OUT", text);
            }
        } catch (Exception e) {
            log.warn("Failed to send WS message", e);
        }
    }

    private void closeQuietly(WebSocketSession session) {
        try {
            session.close();
        } catch (Exception ignored) {
        }
    }
}
