package fr.byxis.fireland.trade.workshop;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.trade.TradeMessage;
import fr.byxis.fireland.trade.TradePermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /workshop command. The NPCs open the workshop for a player, and the staff teaches or forgets recipes, one or all.
 */
public class WorkshopCommand implements CommandProvider
{
    private static final String RECIPE = "recipe";
    private static final String ALL = "all";

    private final CommandSupport m_support;
    private final Workshop m_workshop;
    private final WorkshopMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support  what the commands share
     * @param _workshop the workshop
     * @param _menu     the menus of the workshop
     */
    public WorkshopCommand(CommandSupport _support, Workshop _workshop, WorkshopMenu _menu)
    {
        this.m_support = _support;
        this.m_workshop = _workshop;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("workshop")
                .requires(CommandSupport.requires(TradePermission.WORKSHOP_OPEN, TradePermission.WORKSHOP_MANAGE))
                .executes(context ->
                {
                    m_support.runForPlayer(context, player ->
                    {
                        if (TradePermission.WORKSHOP_OPEN.isGivenTo(player))
                        {
                            m_menu.open(player);
                        }
                    });
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("open")
                        .requires(CommandSupport.requires(TradePermission.WORKSHOP_OPEN))
                        .then(CommandSupport.playerArgument().executes(context ->
                        {
                            m_support.findConnected(context).ifPresent(m_menu::open);
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(change("learn", m_workshop::teach, TradeMessage.WORKSHOP_TAUGHT))
                .then(change("forget", m_workshop::forget, TradeMessage.WORKSHOP_FORGOTTEN))
                .build();
    }

    @Override
    public List<String> aliases()
    {
        return List.of("ws");
    }

    @Override
    public String description()
    {
        return "Open the workshop, or teach and forget recipes";
    }

    private LiteralArgumentBuilder<CommandSourceStack> change(String _name, BiConsumer<Player, Recipe> _change,
            TradeMessage _done)
    {
        return Commands.literal(_name)
                .requires(CommandSupport.requires(TradePermission.WORKSHOP_MANAGE))
                .then(CommandSupport.playerArgument().then(Commands.argument(RECIPE, StringArgumentType.word())
                        .suggests((context, builder) ->
                        {
                            Stream.concat(Stream.of(ALL), m_workshop.recipes().keySet().stream().sorted())
                                    .filter(name -> name.startsWith(builder.getRemainingLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(context ->
                        {
                            m_support.findConnected(context).ifPresent(player -> recipes(context).ifPresent(recipes ->
                            {
                                recipes.forEach(recipe -> _change.accept(player, recipe));
                                m_support.messages().success(context.getSource().getSender(), _done,
                                        Placeholder.unparsed("player", player.getName()),
                                        Placeholder.unparsed(RECIPE, StringArgumentType.getString(context, RECIPE)));
                            }));
                            return Command.SINGLE_SUCCESS;
                        })));
    }

    private Optional<Collection<Recipe>> recipes(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, RECIPE);
        if (ALL.equals(name))
        {
            return Optional.of(m_workshop.recipes().values());
        }
        Optional<Recipe> recipe = m_workshop.find(name);
        if (recipe.isEmpty())
        {
            m_support.messages().error(_context.getSource().getSender(), TradeMessage.WORKSHOP_UNKNOWN_RECIPE,
                    Placeholder.unparsed(RECIPE, name));
        }
        return recipe.map(List::of);
    }
}
