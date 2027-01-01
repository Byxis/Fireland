package fr.byxis.fireland.items;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The /items command of the staff. It gives any item by its identifier.
 */
public class ItemsCommand implements CommandProvider
{
    private static final String PLAYER = "player";
    private static final String ITEM = "item";
    private static final String AMOUNT = "amount";
    private static final int MOST_ITEMS = 36 * 64;

    private final ItemCatalog m_catalog;
    private final Messages m_messages;
    private final List<LiteralArgumentBuilder<CommandSourceStack>> m_others;

    /**
     * Create the command.
     *
     * @param _catalog  the items
     * @param _messages the texts
     * @param _others   the other subcommands of /items, each one with its own condition
     */
    public ItemsCommand(ItemCatalog _catalog, Messages _messages,
            List<LiteralArgumentBuilder<CommandSourceStack>> _others)
    {
        this.m_catalog = _catalog;
        this.m_messages = _messages;
        this.m_others = List.copyOf(_others);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("items")
                .requires(source -> Stream.of(ItemsPermission.values())
                        .anyMatch(permission -> source.getSender().hasPermission(permission.path())))
                .then(give());
        m_others.forEach(command::then);
        return command.build();
    }

    @Override
    public String description()
    {
        return "Give an item to a player, or convert the old items of PhatLoots";
    }

    private LiteralArgumentBuilder<CommandSourceStack> give()
    {
        return Commands.literal("give")
                .requires(source -> source.getSender().hasPermission(ItemsPermission.GIVE_ITEMS.path()))
                .then(Commands.argument(PLAYER, StringArgumentType.word())
                        .suggests((context, builder) ->
                        {
                            Bukkit.getOnlinePlayers().stream().map(Player::getName)
                                    .filter(name -> name.toLowerCase(Locale.ROOT)
                                            .startsWith(builder.getRemainingLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .then(item()));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> item()
    {
        return Commands.argument(ITEM, StringArgumentType.word())
                .suggests((context, builder) ->
                {
                    m_catalog.ids().stream().filter(id -> id.startsWith(builder.getRemainingLowerCase()))
                            .forEach(builder::suggest);
                    return builder.buildFuture();
                })
                .executes(context -> run(context, 1))
                .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(1, MOST_ITEMS))
                        .executes(context -> run(context, IntegerArgumentType.getInteger(context, AMOUNT))));
    }

    private int run(CommandContext<CommandSourceStack> _context, int _amount)
    {
        CommandSender sender = _context.getSource().getSender();
        String name = StringArgumentType.getString(_context, PLAYER);
        String id = StringArgumentType.getString(_context, ITEM);
        TagResolver[] placeholders = {Placeholder.unparsed(PLAYER, name), Placeholder.unparsed(ITEM, id),
                Formatter.number(AMOUNT, _amount)};
        Player player = Bukkit.getPlayerExact(name);
        if (player == null)
        {
            m_messages.error(sender, ItemsMessage.GIVE_OFFLINE, placeholders);
        }
        else if (!m_catalog.contains(id))
        {
            m_messages.error(sender, ItemsMessage.GIVE_UNKNOWN, placeholders);
        }
        else
        {
            give(sender, player, m_catalog.create(id, _amount), placeholders);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void give(CommandSender _sender, Player _player, Optional<ItemStack> _item, TagResolver[] _placeholders)
    {
        if (_item.isEmpty())
        {
            m_messages.error(_sender, ItemsMessage.GIVE_BROKEN, _placeholders);
        }
        else if (ItemGiver.give(_player.getInventory(), List.of(_item.get())))
        {
            m_messages.success(_sender, ItemsMessage.GIVE_DONE, _placeholders);
        }
        else
        {
            m_messages.error(_sender, ItemsMessage.GIVE_FULL, _placeholders);
        }
    }
}
