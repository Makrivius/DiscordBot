package discord.http;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("dev")
public class DevAuthService implements AuthService {
    @Value("${discord.dev-user-id}")
    private long devUserId;

    @Override
    public Optional<DiscordUser> verify(String token) {
        return "dev".equals(token) ? Optional.of(new DiscordUser(devUserId, "dev")) : Optional.empty();
    }
}