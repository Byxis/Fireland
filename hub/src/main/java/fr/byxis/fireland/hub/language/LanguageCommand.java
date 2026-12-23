package fr.byxis.fireland.hub.language;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.player.HubPlayer;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/**
 * The /language command: a player chooses the language of the texts of the server.
 */
public class LanguageCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final SessionStore<HubPlayer> m_players;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _players the choices of the connected players
     */
    public LanguageCommand(CommandSupport _support, SessionStore<HubPlayer> _players)
    {
        this.m_support = _support;
        this.m_players = _players;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("language")
                .requires(CommandSupport.requires(HubPermission.LANGUAGE_CHOOSE));
        for (LanguageChoice choice : LanguageChoice.values())
        {
            command.then(Commands.literal(choice.word()).executes(context ->
            {
                m_support.runForPlayer(context, player -> choose(player, choice));
                return Command.SINGLE_SUCCESS;
            }));
        }
        return command.build();
    }

    @Override
    public String description()
    {
        return "Choose the language of the texts of the server";
    }

    private void choose(Player _player, LanguageChoice _choice)
    {
        m_players.update(_player.getUniqueId(), player -> player.withLanguage(_choice));
        m_players.saveNow(_player.getUniqueId());
        m_support.messages().success(_player, _choice == LanguageChoice.AUTOMATIC
                ? HubMessage.LANGUAGE_AUTOMATIC : HubMessage.LANGUAGE_CHANGED);
    }
}
