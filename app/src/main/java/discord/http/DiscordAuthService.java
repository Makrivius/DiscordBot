package discord.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import org.slf4j.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

@Profile("!dev")
@Service
public class DiscordAuthService implements AuthService {
    private static final Logger log = LoggerFactory.getLogger(DiscordAuthService.class);

    private final Gson gson = new Gson();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public Optional<DiscordUser> verify(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create("https://discord.com/api/v10/users/@me"))
                    .header("Authorization", "Bearer " + token).timeout(Duration.ofSeconds(3)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                return Optional.empty();
            }
            JsonObject json = gson.fromJson(res.body(), JsonObject.class);
            return Optional.of(new DiscordUser(json.get("id").getAsLong(), json.get("username").getAsString()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Token verify error: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
