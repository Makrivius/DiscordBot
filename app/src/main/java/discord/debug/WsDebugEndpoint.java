package discord.debug;

import java.util.Collection;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.Selector;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import discord.ws.WsEventLog;

@Component
@Profile("dev")
@Endpoint(id = "ws")
public class WsDebugEndpoint {
    private final WsEventLog log;

    public WsDebugEndpoint(WsEventLog log) {
        this.log = log;
    }

    @ReadOperation
    public Collection<WsEventLog.Info> sessions() {
        return log.active();
    }

    @ReadOperation
    public Collection<WsEventLog.Event> session(@Selector String id) {
        return log.history(id);
    }
}