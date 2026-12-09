package discord.services;

import org.springframework.stereotype.Service;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.Member;

@Service
public class GuildAccessService {
    private final JDA jda;

    public GuildAccessService(JDA jda) {
        this.jda = jda;
    }

    public boolean isInVoice(long guildId, long userId) {
        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            return false;
        }
        Member member = guild.getMemberById(userId);
        if (member == null) {
            return false;
        }
        GuildVoiceState voiceState = member.getVoiceState();
        return voiceState != null && voiceState.inAudioChannel();
    }
}
