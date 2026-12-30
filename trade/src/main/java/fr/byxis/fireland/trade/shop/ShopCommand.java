package fr.byxis.fireland.trade.shop;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.trade.TradeMessage;
import fr.byxis.fireland.trade.TradePermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * The /shop command. The administrators open a shop for themselves, and the NPCs open one for the player who talks to them.
 */
public class ShopCommand implements CommandProvider
{
    private static final String SHOP = "shop";

    private final CommandSupport m_support;
    private final Shops m_shops;
    private final ShopMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _shops   the shops
     * @param _menu    the menu of a shop
     */
    public ShopCommand(CommandSupport _support, Shops _shops, ShopMenu _menu)
    {
        this.m_support = _support;
        this.m_shops = _shops;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal(SHOP)
                .requires(CommandSupport.requires(TradePermission.SHOP_OPEN))
                .executes(this::list)
                .then(Commands.argument(SHOP, StringArgumentType.word())
                        .suggests((context, builder) ->
                        {
                            m_shops.all().stream().map(Shop::name)
                                    .filter(name -> name.startsWith(builder.getRemainingLowerCase()))
                                    .sorted()
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(this::openOwn)
                        .then(CommandSupport.playerArgument().executes(this::openFor)))
                .build();
    }

    @Override
    public String description()
    {
        return "List the shops, or open one";
    }

    private int list(CommandContext<CommandSourceStack> _context)
    {
        String names = m_shops.all().stream().map(Shop::name).sorted().collect(Collectors.joining(", "));
        m_support.messages().info(_context.getSource().getSender(), TradeMessage.SHOP_LIST,
                Placeholder.unparsed("shops", names));
        return Command.SINGLE_SUCCESS;
    }

    private int openOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> find(_context).ifPresent(shop -> m_menu.open(player, shop)));
        return Command.SINGLE_SUCCESS;
    }

    private int openFor(CommandContext<CommandSourceStack> _context)
    {
        find(_context).ifPresent(shop -> m_support.findConnected(_context).ifPresent(player -> m_menu.open(player, shop)));
        return Command.SINGLE_SUCCESS;
    }

    private Optional<Shop> find(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, SHOP).toLowerCase(Locale.ROOT);
        Optional<Shop> shop = m_shops.find(name);
        if (shop.isEmpty())
        {
            m_support.messages().error(_context.getSource().getSender(), TradeMessage.SHOP_UNKNOWN,
                    Placeholder.unparsed(SHOP, name));
        }
        return shop;
    }
}
