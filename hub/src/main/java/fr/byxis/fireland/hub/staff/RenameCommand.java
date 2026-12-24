package fr.byxis.fireland.hub.staff;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.items.ItemCatalog;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The /rename command: the staff changes the displayed name of the item in their hand. The game still recognizes the item,
 * because it reads its identifier.
 */
public class RenameCommand implements CommandProvider
{
    private static final String NAME = "name";

    private final CommandSupport m_support;
    private final ItemCatalog m_items;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _items   the items of the game, which know their original name
     */
    public RenameCommand(CommandSupport _support, ItemCatalog _items)
    {
        this.m_support = _support;
        this.m_items = _items;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("rename")
                .requires(CommandSupport.requires(HubPermission.STAFF_RENAME))
                .executes(context -> run(context, this::reset))
                .then(Commands.argument(NAME, StringArgumentType.greedyString()).executes(context ->
                {
                    Component name = read(StringArgumentType.getString(context, NAME));
                    return run(context, (player, item) -> rename(player, item, name));
                }))
                .build();
    }

    @Override
    public String description()
    {
        return "Rename the item in your hand, or give back its original name";
    }

    private int run(CommandContext<CommandSourceStack> _context, BiConsumer<Player, ItemStack> _change)
    {
        m_support.runForPlayer(_context, player ->
        {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.isEmpty())
            {
                m_support.messages().error(player, HubMessage.RENAME_EMPTY_HAND);
                return;
            }
            _change.accept(player, item);
            player.getInventory().setItemInMainHand(item);
        });
        return Command.SINGLE_SUCCESS;
    }

    private void rename(Player _player, ItemStack _item, Component _name)
    {
        _item.editMeta(meta -> meta.customName(_name));
        m_support.messages().success(_player, HubMessage.RENAME_DONE, Placeholder.component(NAME, _name));
    }

    private void reset(Player _player, ItemStack _item)
    {
        Component name = findOriginalName(_item);
        _item.editMeta(meta -> meta.customName(name));
        m_support.messages().success(_player, HubMessage.RENAME_RESET);
    }

    private static Component read(String _name)
    {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(_name)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private @Nullable Component findOriginalName(ItemStack _item)
    {
        return m_items.identify(_item)
                .flatMap(id -> m_items.create(id, 1))
                .map(original -> original.getItemMeta().customName())
                .orElse(null);
    }
}
