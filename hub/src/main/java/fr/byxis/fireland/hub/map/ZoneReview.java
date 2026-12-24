package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.BuildMode;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The way of a zone from the builders to the next update: checked, submitted, then approved or refused by a reviewer. Call
 * every method on the main thread.
 */
public class ZoneReview
{
    private static final String REASON = "reason";
    private static final String BLOCKS = "blocks";

    private final BuildMode m_mode;
    private final MapZones m_zones;
    private final ZoneFiles m_files;
    private final Function<Area, CompletableFuture<ZoneDifference>> m_comparison;
    private final Function<MapZone, CompletableFuture<Void>> m_freezer;
    private final Function<MapZone, CompletableFuture<Void>> m_refresher;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Set<String> m_busy = new HashSet<>();

    /**
     * Create the review.
     *
     * @param _mode       tells who builds
     * @param _zones      every zone
     * @param _files      where the approved zones are
     * @param _comparison compares a place with the real map, and answers on the main thread
     * @param _freezer    writes the file of a zone, and answers on the main thread
     * @param _refresher  copies the real map into a zone, and answers on the main thread
     * @param _messages   the texts
     * @param _logger     where the failures are written
     */
    public ZoneReview(BuildMode _mode, MapZones _zones, ZoneFiles _files,
                      Function<Area, CompletableFuture<ZoneDifference>> _comparison,
                      Function<MapZone, CompletableFuture<Void>> _freezer,
                      Function<MapZone, CompletableFuture<Void>> _refresher, Messages _messages, Logger _logger)
    {
        this.m_mode = _mode;
        this.m_zones = _zones;
        this.m_files = _files;
        this.m_comparison = _comparison;
        this.m_freezer = _freezer;
        this.m_refresher = _refresher;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Tell if a zone is being read, so its limits and its state must not change.
     *
     * @param _name the name of the zone
     * @return whether a check, a submission or an approval is going on
     */
    public boolean isBusy(String _name)
    {
        return m_busy.contains(_name);
    }

    /**
     * Tell what an update of a zone would change.
     *
     * @param _sender who asks for it
     * @param _zone   the zone
     */
    public void check(CommandSender _sender, MapZone _zone)
    {
        compare(_sender, _zone, difference -> report(_sender, _zone, difference));
    }

    /**
     * Ask the reviewers to look at a zone.
     *
     * @param _player the builder
     * @param _zone   the zone
     */
    public void submit(Player _player, MapZone _zone)
    {
        compare(_player, _zone, difference ->
        {
            report(_player, _zone, difference);
            MapZone submitted = _zone.submit(_player.getName());
            m_zones.put(submitted);
            m_messages.success(_player, HubMessage.ZONE_SENT, MapZone.placeholder(_zone.name()));
            for (Player reviewer : Bukkit.getOnlinePlayers())
            {
                if (isReviewer(reviewer) && !reviewer.equals(_player))
                {
                    remind(reviewer, submitted);
                }
            }
        });
    }

    private void compare(CommandSender _sender, MapZone _zone, Consumer<ZoneDifference> _next)
    {
        work(_sender, _zone, HubMessage.ZONE_CHECKING, () -> m_comparison.apply(_zone.area()), _next);
    }

    private void report(CommandSender _sender, MapZone _zone, ZoneDifference _difference)
    {
        m_messages.info(_sender, HubMessage.ZONE_CHECKED, MapZone.placeholder(_zone.name()),
                Placeholders.number(BLOCKS, _difference.inside()));
        if (_difference.around() > 0)
        {
            m_messages.error(_sender, HubMessage.ZONE_AROUND, Placeholders.number(BLOCKS, _difference.around()));
        }
    }

    /**
     * Accept a zone for the next update. What the builders change later in the zone stays out of it.
     *
     * @param _sender the reviewer
     * @param _zone   the zone
     */
    public void approve(CommandSender _sender, MapZone _zone)
    {
        if (!_zone.state().isReviewed())
        {
            m_messages.error(_sender, HubMessage.ZONE_NOT_SUBMITTED, MapZone.placeholder(_zone.name()));
            return;
        }
        boolean isUsed = Bukkit.getOnlinePlayers().stream().anyMatch(player -> !player.equals(_sender)
                && m_mode.isInside(player)
                && _zone.area().contains(player.getLocation().getBlockX(), player.getLocation().getBlockZ()));
        work(_sender, _zone, HubMessage.ZONE_FREEZING, () -> m_freezer.apply(_zone), done ->
        {
            m_zones.put(_zone.approve());
            m_messages.success(_sender, HubMessage.ZONE_FROZEN, MapZone.placeholder(_zone.name()));
            if (isUsed)
            {
                m_messages.info(_sender, HubMessage.ZONE_USED);
            }
        });
    }

    /**
     * Give a zone back to the builders. It leaves the next update if it was approved. If it was submitted again after an
     * approval, the version approved before stays.
     *
     * @param _sender the reviewer
     * @param _zone   the zone
     * @param _reason what the builders must change
     */
    public void refuse(CommandSender _sender, MapZone _zone, String _reason)
    {
        TagResolver name = MapZone.placeholder(_zone.name());
        if (isBusy(_zone.name()))
        {
            m_messages.error(_sender, HubMessage.ZONE_BUSY, name);
            return;
        }
        if (!_zone.state().isReviewed())
        {
            m_messages.error(_sender, HubMessage.ZONE_NOT_SUBMITTED, name);
            return;
        }
        if (_zone.state() == ZoneState.APPROVED)
        {
            m_files.removeApproved(_zone.name());
        }
        MapZone refused = _zone.refuse(_reason);
        m_zones.put(refused);
        m_messages.success(_sender, HubMessage.ZONE_GIVEN_BACK, name);
        Player author = Bukkit.getPlayerExact(_zone.author());
        if (author != null && !author.equals(_sender))
        {
            explain(author, refused);
        }
    }

    /**
     * Ask a builder if they really want to lose the work of a zone.
     *
     * @param _player the builder
     * @param _zone   the zone
     */
    public void askRefresh(Player _player, MapZone _zone)
    {
        m_messages.error(_player, HubMessage.ZONE_REFRESH_ASK, MapZone.placeholder(_zone.name()));
    }

    /**
     * Copy the real map into a zone, for example after a maintenance. The approved version does not change.
     *
     * @param _player the builder
     * @param _zone   the zone
     */
    public void refresh(Player _player, MapZone _zone)
    {
        work(_player, _zone, HubMessage.ZONE_REFRESHING, () -> m_refresher.apply(_zone), done ->
        {
            m_zones.put(_zone.resize(_zone.area()));
            m_messages.success(_player, HubMessage.ZONE_REFRESHED, MapZone.placeholder(_zone.name()));
        });
    }

    /**
     * Forget a zone, which frees its place. Its approval leaves the next update, and the blocks do not change.
     *
     * @param _sender the reviewer
     * @param _zone   the zone
     */
    public void delete(CommandSender _sender, MapZone _zone)
    {
        TagResolver name = MapZone.placeholder(_zone.name());
        if (isBusy(_zone.name()))
        {
            m_messages.error(_sender, HubMessage.ZONE_BUSY, name);
            return;
        }
        m_zones.remove(_zone.name());
        m_messages.success(_sender, HubMessage.ZONE_DELETED, name);
    }

    /**
     * Remind a player who connects of what waits for them: the zones to review, and their own refused ones.
     *
     * @param _player the player
     */
    public void join(Player _player)
    {
        for (MapZone zone : m_zones.all())
        {
            if (zone.state() == ZoneState.SUBMITTED && isReviewer(_player))
            {
                remind(_player, zone);
            }
            else if (zone.state() == ZoneState.REFUSED && zone.author().equals(_player.getName()))
            {
                explain(_player, zone);
            }
        }
    }

    private static boolean isReviewer(Player _player)
    {
        return _player.hasPermission(HubPermission.MAP_PUBLISH.path());
    }

    private void remind(Player _reviewer, MapZone _zone)
    {
        m_messages.info(_reviewer, HubMessage.ZONE_TO_REVIEW, MapZone.placeholder(_zone.name()),
                Placeholder.unparsed("player", _zone.author()));
    }

    private void explain(Player _builder, MapZone _zone)
    {
        m_messages.error(_builder, HubMessage.ZONE_TO_CHANGE, MapZone.placeholder(_zone.name()),
                Placeholder.unparsed(REASON, _zone.reason()));
    }

    private <T> void work(CommandSender _sender, MapZone _zone, HubMessage _start, Supplier<CompletableFuture<T>> _work, Consumer<T> _next)
    {
        TagResolver name = MapZone.placeholder(_zone.name());
        if (!m_busy.add(_zone.name()))
        {
            m_messages.error(_sender, HubMessage.ZONE_BUSY, name);
            return;
        }
        m_messages.info(_sender, _start, name);
        CompletableFuture.completedFuture(null).thenCompose(nothing -> _work.get()).thenAccept(_next)
                .whenComplete((nothing, failure) ->
                {
                    m_busy.remove(_zone.name());
                    if (failure != null)
                    {
                        m_logger.log(Level.SEVERE, failure, () -> "The zone " + _zone.name() + " could not be read or written");
                        m_messages.error(_sender, HubMessage.ZONE_FAILED, name);
                    }
                });
    }
}
