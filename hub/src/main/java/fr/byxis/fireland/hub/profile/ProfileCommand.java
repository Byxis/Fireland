package fr.byxis.fireland.hub.profile;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /profile command, for the own profile or for the one of a survivor of the list.
 */
public class ProfileCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final ProfileMenu m_menu;
    private final ProfileSource m_source;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _menu    the profile
     * @param _source  the survivors that a player can read
     */
    public ProfileCommand(CommandSupport _support, ProfileMenu _menu, ProfileSource _source)
    {
        this.m_support = _support;
        this.m_menu = _menu;
        this.m_source = _source;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("profile")
                .requires(CommandSupport.requires(HubPermission.PROFILE_OPEN))
                .executes(context ->
                {
                    m_support.runForPlayer(context,
                            player -> m_menu.open(player, player.getUniqueId(), Optional.empty()));
                    return Command.SINGLE_SUCCESS;
                })
                .then(CommandSupport.playerArgument().executes(context ->
                {
                    m_support.runForPlayer(context, player -> openOf(context, player));
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    @Override
    public List<String> aliases()
    {
        return List.of("profil");
    }

    @Override
    public String description()
    {
        return "Read the profile of a survivor";
    }

    private void openOf(CommandContext<CommandSourceStack> _context, Player _reader)
    {
        m_support.findKnown(_context).ifPresent(known ->
        {
            boolean isListed = known.uuid().equals(_reader.getUniqueId()) || m_source.survivors(_reader).stream()
                    .anyMatch(survivor -> survivor.player().equals(known.uuid()));
            if (isListed)
            {
                m_menu.open(_reader, known.uuid(), Optional.empty());
            }
            else
            {
                m_support.messages().error(_reader, CommonMessage.NOT_CONNECTED,
                        Placeholder.unparsed("player", known.name()));
            }
        });
    }
}
