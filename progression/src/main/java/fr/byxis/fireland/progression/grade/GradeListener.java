package fr.byxis.fireland.progression.grade;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Tell who joins and who leaves to the players who can see them, and show the messages of the paid ranks.
 */
public class GradeListener implements Listener
{
    private final GradeMessages m_grades;
    private final Messages m_messages;
    private final Predicate<Player> m_infected;
    private final Set<UUID> m_infectedDeaths = new HashSet<>();

    /**
     * Create the listener.
     *
     * @param _grades   the messages of the paid ranks
     * @param _messages the other texts
     * @param _infected tells, during a death, if the infection is the cause
     */
    public GradeListener(GradeMessages _grades, Messages _messages, Predicate<Player> _infected)
    {
        this.m_grades = _grades;
        this.m_messages = _messages;
        this.m_infected = _infected;
    }

    /**
     * Announce a player who joins.
     *
     * @param _event the connection
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        _event.joinMessage(null);
        announce(_event.getPlayer(), ProgressionMessage.PRESENCE_JOIN, GradeMessages.JOIN);
    }

    /**
     * Announce a player who leaves.
     *
     * @param _event the disconnection
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent _event)
    {
        _event.quitMessage(null);
        announce(_event.getPlayer(), ProgressionMessage.PRESENCE_QUIT, GradeMessages.QUIT);
    }

    /**
     * Remember who dies from an infection, because it ends with the death.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDying(PlayerDeathEvent _event)
    {
        m_infectedDeaths.remove(_event.getEntity().getUniqueId());
        if (m_infected.test(_event.getEntity()))
        {
            m_infectedDeaths.add(_event.getEntity().getUniqueId());
        }
    }

    /**
     * Replace the message of a death.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player player = _event.getEntity();
        Player killer = player.getKiller();
        m_grades.find(player, messageOf(player), player.getName(), killer == null ? "" : killer.getName())
                .ifPresent(_event::deathMessage);
    }

    private String messageOf(Player _player)
    {
        if (_player.getKiller() != null)
        {
            return GradeMessages.PLAYER_KILL;
        }
        if (m_infectedDeaths.remove(_player.getUniqueId()))
        {
            return GradeMessages.INFECTION;
        }
        EntityDamageEvent damage = _player.getLastDamageCause();
        return GradeMessages.nameOf(damage == null ? DamageCause.CUSTOM : damage.getCause());
    }

    private void announce(Player _player, ProgressionMessage _presence, String _message)
    {
        List<? extends Player> readers = Bukkit.getOnlinePlayers().stream().filter(reader -> reader.canSee(_player)).toList();
        readers.forEach(reader -> reader.sendMessage(
                m_messages.text(reader, _presence, Placeholder.unparsed("player", _player.getName()))));
        m_grades.find(_player, _message, _player.getName(), "").ifPresent(text ->
        {
            Audience.audience(readers).sendMessage(text);
            Bukkit.getConsoleSender().sendMessage(text);
        });
    }
}
