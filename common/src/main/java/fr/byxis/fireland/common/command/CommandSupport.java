package fr.byxis.fireland.common.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.permission.PermissionNode;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * What the commands of every module need: the texts, the permissions and the names of the players.
 */
public class CommandSupport
{
    private static final String PLAYER = "player";

    private final Messages m_messages;
    private final PlayerDirectory m_players;

    /**
     * Create the support.
     *
     * @param _messages the texts
     * @param _players  every known player
     */
    public CommandSupport(Messages _messages, PlayerDirectory _players)
    {
        this.m_messages = _messages;
        this.m_players = _players;
    }

    /**
     * Get the texts.
     *
     * @return the texts
     */
    public Messages messages()
    {
        return m_messages;
    }

    /**
     * Allow a command only with one of some permissions.
     *
     * @param _permissions the permissions
     * @return the condition
     */
    public static Predicate<CommandSourceStack> requires(PermissionNode... _permissions)
    {
        return source ->
        {
            for (PermissionNode permission : _permissions)
            {
                if (source.getSender().hasPermission(permission.path()))
                {
                    return true;
                }
            }
            return false;
        };
    }

    /**
     * Create the argument that names a player. It suggests the connected ones that the sender can see.
     *
     * @return the argument
     */
    public static RequiredArgumentBuilder<CommandSourceStack, String> playerArgument()
    {
        return Commands.argument(PLAYER, StringArgumentType.word()).suggests((context, builder) ->
        {
            Bukkit.getOnlinePlayers().stream().filter(player -> canSee(context.getSource().getSender(), player))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        });
    }

    /**
     * Find the named player, connected or not, or tell the sender that nobody has this name.
     *
     * @param _context the typed command
     * @return the player
     */
    public Optional<KnownPlayer> findKnown(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, PLAYER);
        Optional<KnownPlayer> player = m_players.findByName(name);
        if (player.isEmpty())
        {
            m_messages.error(_context.getSource().getSender(), CommonMessage.UNKNOWN_PLAYER,
                    Placeholder.unparsed(PLAYER, name));
        }
        return player;
    }

    private static boolean canSee(CommandSender _sender, Player _player)
    {
        return !(_sender instanceof Player viewer) || viewer.canSee(_player);
    }

    /**
     * Find the named player, or tell the sender that this player is not connected. A player hidden from the sender counts as
     * not connected.
     *
     * @param _context the typed command
     * @return the player
     */
    public Optional<Player> findConnected(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, PLAYER);
        Optional<Player> player = Optional.ofNullable(Bukkit.getPlayerExact(name))
                .filter(found -> canSee(_context.getSource().getSender(), found));
        if (player.isEmpty())
        {
            m_messages.error(_context.getSource().getSender(), CommonMessage.NOT_CONNECTED,
                    Placeholder.unparsed(PLAYER, name));
        }
        return player;
    }

    /**
     * Do something for the player who typed the command, or tell the console that it cannot use it.
     *
     * @param _context the typed command
     * @param _action  what to do
     */
    public void runForPlayer(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        if (_context.getSource().getSender() instanceof Player player)
        {
            _action.accept(player);
        }
        else
        {
            m_messages.error(_context.getSource().getSender(), CommonMessage.PLAYERS_ONLY);
        }
    }

    /**
     * Get who signs a change.
     *
     * @param _sender who typed the command
     * @return the player, or null for the console
     */
    public static @Nullable UUID author(CommandSender _sender)
    {
        return _sender instanceof Player player ? player.getUniqueId() : null;
    }
}
