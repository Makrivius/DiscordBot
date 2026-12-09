package discord.http;

import java.util.Optional;

public interface AuthService {
    Optional<DiscordUser> verify(String token);
}