package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.analytics.AnalyticsPermission;
import fr.byxis.fireland.core.command.CommandProvider;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * The /stats command. Each subcommand is written in the class that runs it.
 */
public class StatsCommand implements CommandProvider
{
    private final FactCommands m_facts;
    private final MapCommands m_maps;
    private final HeatmapCommands m_heatmaps;

    /**
     * Create the command.
     *
     * @param _facts    the subcommands that show numbers
     * @param _maps     the subcommands that draw maps
     * @param _heatmaps the subcommands that draw heatmaps
     */
    public StatsCommand(FactCommands _facts, MapCommands _maps, HeatmapCommands _heatmaps)
    {
        this.m_facts = _facts;
        this.m_maps = _maps;
        this.m_heatmaps = _heatmaps;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("stats")
                .requires(source -> isAllowed(source, AnalyticsPermission.VIEW) || isAllowed(source, AnalyticsPermission.MAP))
                .then(restrict(m_facts.count(), AnalyticsPermission.VIEW))
                .then(restrict(m_facts.top(), AnalyticsPermission.VIEW))
                .then(restrict(m_facts.flush(), AnalyticsPermission.VIEW))
                .then(restrict(m_maps.scan(), AnalyticsPermission.MAP))
                .then(restrict(m_maps.upscale(), AnalyticsPermission.MAP))
                .then(restrict(m_heatmaps.heatmap(), AnalyticsPermission.MAP))
                .then(restrict(m_heatmaps.test(), AnalyticsPermission.MAP))
                .build();
    }

    @Override
    public String description()
    {
        return "Read the statistics and draw the heatmaps";
    }

    private static LiteralArgumentBuilder<CommandSourceStack> restrict(
            LiteralArgumentBuilder<CommandSourceStack> _command, AnalyticsPermission _permission)
    {
        return _command.requires(source -> isAllowed(source, _permission));
    }

    private static boolean isAllowed(CommandSourceStack _source, AnalyticsPermission _permission)
    {
        return _source.getSender().hasPermission(_permission.path());
    }
}
