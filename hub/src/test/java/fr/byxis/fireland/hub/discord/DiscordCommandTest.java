package fr.byxis.fireland.hub.discord;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class DiscordCommandTest
{
    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void invitesEveryoneWithoutPermission() throws CommandSyntaxException
    {
        CommandRunner commands = new CommandRunner(new DiscordCommand(TestMessages.create()));

        assertEquals(List.of("discord.invitation"), commands.run(MockBukkit.mock().addPlayer(), "discord"));
    }
}
