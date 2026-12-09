package discord.audioPlayer.players.lavalink.nodes;

import java.util.List;

public record NodeCandidate(String identifier, String host, int port, String password, boolean secure) {
    public static final List<NodeCandidate> CANDIDATES = List
            .of(new NodeCandidate("jirayu", "lavalink.jirayu.net", 13592, "youshallnotpass", false));
    // .of(new NodeCandidate("serentia", "lavalinkv4.serenetia.com", 80,
    // "https://seretia.link/discord", false));
}
