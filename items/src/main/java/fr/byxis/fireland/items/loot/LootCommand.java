package fr.byxis.fireland.items.loot;

import com.codisimus.plugins.phatloots.PhatLoots;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemsMessage;
import fr.byxis.fireland.items.ItemsPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /items convert-loots command, used once after the installation of version 6. This class needs the PhatLoots plugin.
 */
public class LootCommand implements CommandProvider
{
    private final ItemCatalog m_catalog;
    private final Messages m_messages;

    /**
     * Create the command.
     *
     * @param _catalog  the items of the game
     * @param _messages the texts
     */
    public LootCommand(ItemCatalog _catalog, Messages _messages)
    {
        this.m_catalog = _catalog;
        this.m_messages = _messages;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("items")
                .requires(source -> source.getSender().hasPermission(ItemsPermission.CONVERT_ITEMS.path()))
                .then(Commands.literal("convert-loots").executes(context ->
                {
                    convert(context.getSource().getSender());
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    @Override
    public String description()
    {
        return "Convert the items of PhatLoots made before version 6";
    }

    private void convert(CommandSender _sender)
    {
        LootConversion conversion = new LootConverter(new ItemMatcher(m_catalog))
                .convert(PhatLoots.getPhatLoots().stream().map(PhatLootTable::new).toList());

        m_messages.success(_sender, ItemsMessage.LOOTS_CONVERTED,
                Formatter.number("items", conversion.converted()),
                Formatter.number("loots", conversion.tables()));
        if (!conversion.unknown().isEmpty())
        {
            m_messages.info(_sender, ItemsMessage.LOOTS_UNKNOWN,
                    Placeholder.unparsed("names", String.join(", ", conversion.unknown())));
        }
    }
}
