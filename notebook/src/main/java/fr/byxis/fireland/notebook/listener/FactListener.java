package fr.byxis.fireland.notebook.listener;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionStartedEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionWonEvent;
import fr.byxis.fireland.notebook.Notebooks;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.world.note.NoteReadEvent;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Turn what happens to the players into facts for their notebook.
 */
public class FactListener implements Listener
{
    private final Notebooks m_notebooks;

    /**
     * Create the listener.
     *
     * @param _notebooks the notebooks
     */
    public FactListener(Notebooks _notebooks)
    {
        this.m_notebooks = _notebooks;
    }

    /**
     * Keep a note that has a name.
     *
     * @param _event the reading
     */
    @EventHandler
    public void onNote(NoteReadEvent _event)
    {
        m_notebooks.record(_event.getPlayer(), new Fact(Fact.Kind.NOTE, _event.getNote()));
    }

    /**
     * Keep what another module says that a player did.
     *
     * @param _event the deed
     */
    @EventHandler
    public void onDeed(PlayerDeedEvent _event)
    {
        m_notebooks.record(_event.getPlayer(), Fact.of(_event.getDeed()));
    }

    /**
     * Keep a nest for each member of the group that starts an expedition.
     *
     * @param _event the start
     */
    @EventHandler
    public void onNestStart(ExpeditionStartedEvent _event)
    {
        record(_event.getPlayers(), new Fact(Fact.Kind.NEST_STARTED, _event.getNest().id()));
        record(_event.getPlayers(), Fact.of(Deed.STARTED_EXPEDITION));
    }

    /**
     * Keep a nest and its boss for each member who was still inside at the victory.
     *
     * @param _event the victory
     */
    @EventHandler
    public void onNest(ExpeditionWonEvent _event)
    {
        _event.getRewards().keySet().stream().map(Bukkit::getPlayer).filter(Objects::nonNull)
                .forEach(player -> m_notebooks.recordVictory(player, _event.getNest().id()));
    }

    private void record(Set<UUID> _players, Fact _fact)
    {
        _players.stream().map(Bukkit::getPlayer).filter(Objects::nonNull)
                .forEach(player -> m_notebooks.record(player, _fact));
    }

    /**
     * Keep an effect, which is how the game shows the thirst, an infection or a broken leg.
     *
     * @param _event the effect
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent _event)
    {
        if (_event.getEntity() instanceof Player player && _event.getAction() == EntityPotionEffectEvent.Action.ADDED)
        {
            m_notebooks.record(player, new Fact(Fact.Kind.EFFECT, _event.getModifiedType().getKey().getKey()));
        }
    }

    /**
     * Keep the world that a player enters.
     *
     * @param _event the travel
     */
    @EventHandler
    public void onWorld(PlayerChangedWorldEvent _event)
    {
        Player player = _event.getPlayer();
        m_notebooks.record(player, new Fact(Fact.Kind.WORLD, player.getWorld().getName()));
    }

    /**
     * Keep the kind of block that a player uses, such as the reader of a pass door.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getHand() == EquipmentSlot.HAND && block != null)
        {
            m_notebooks.record(_event.getPlayer(), new Fact(Fact.Kind.BLOCK, block.getType().name()));
        }
    }
}
