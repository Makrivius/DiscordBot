package discord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

import discord.util.ArgParser;

class ArgParserTest {
    @Test
    void splitsPositionalAndNamedArgs() {
        var p = new ArgParser(new String[] { "hello", "--shuffle", "--x=5" });
        assertEquals(List.of("hello"), p.positional());
        assertEquals("true", p.named().get("shuffle"));
        assertEquals("5", p.named().get("x"));
    }

    @Test
    void lowercasesKeysConsistently() {
        var p = new ArgParser(new String[] { "--Shuffle" });
        assertTrue(p.named().containsKey("shuffle")); // fails today: real bug, fix it (TDD!)
    }
}