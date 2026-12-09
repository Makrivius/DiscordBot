package discord.debug;

import java.util.Map;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import discord.ws.PlayerWebSocketHandler;

@Component
@Profile("dev")
@Endpoint(id = "ws")
public class WsDebugEndpoint {
    private final PlayerWebSocketHandler handler;

    public WsDebugEndpoint(PlayerWebSocketHandler handler) {
        this.handler = handler;
    }

    // ctor...
    // @ReadOperation
    // public Map<String, Object> state() {
    // return Map.of("sessionToGuild", handler.debugSessions(), // add small getter
    // "listeners", handler.debugListenerCount());
    // }
}
