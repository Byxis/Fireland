package fr.byxis.fireland.survival.stealth;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /season command: the staff reads or changes the season, which tells what camouflage hides.
 */
public class SeasonCommand implements CommandProvider
{
    private final Messages m_messages;
    private final SeasonCalendar m_calendar;

    /**
     * Create the command.
     *
     * @param _messages the texts
     * @param _calendar the current season
     */
    public SeasonCommand(Messages _messages, SeasonCalendar _calendar)
    {
        this.m_messages = _messages;
        this.m_calendar = _calendar;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("season")
                .requires(CommandSupport.requires(SurvivalPermission.SEASON_SET))
                .executes(context -> tell(context.getSource().getSender(), SurvivalMessage.SEASON_CURRENT));
        for (Season season : Season.values())
        {
            command.then(Commands.literal(season.id()).executes(context ->
            {
                m_calendar.change(season);
                return tell(context.getSource().getSender(), SurvivalMessage.SEASON_CHANGED);
            }));
        }
        return command.build();
    }

    @Override
    public String description()
    {
        return "Show or change the season";
    }

    private int tell(CommandSender _sender, MessageKey _message)
    {
        m_messages.success(_sender, _message,
                Placeholder.component("season", m_messages.text(_sender, m_calendar.current())));
        return Command.SINGLE_SUCCESS;
    }
}
