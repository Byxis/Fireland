package fr.byxis.fireland.hub.building;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.event.extent.EditSessionEvent;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.extent.validation.BlockChangeLimiter;
import com.sk89q.worldedit.util.eventbus.Subscribe;
import com.sk89q.worldedit.world.World;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Refuses the operations of WorldEdit on the closed map, also for the operators, and limits their size while somebody plays,
 * because WorldEdit stops the game until the end of an operation. What another plugin pastes is never concerned.
 */
public class WorldEditLock
{
    private final MapLock m_lock;
    private final int m_limit;
    private final BooleanSupplier m_isSomebodyPlaying;

    /**
     * Create the lock. Register it on the event bus of WorldEdit.
     *
     * @param _lock              tells if the map is closed
     * @param _limit             the most blocks of one operation while somebody plays
     * @param _isSomebodyPlaying tells if a player is connected outside the build mode
     */
    public WorldEditLock(MapLock _lock, int _limit, BooleanSupplier _isSomebodyPlaying)
    {
        this.m_lock = _lock;
        this.m_limit = _limit;
        this.m_isSomebodyPlaying = _isSomebodyPlaying;
    }

    /**
     * Close or limit an operation. The world is closed at the last stage, because an undo skips the first ones.
     *
     * @param _event the operation that starts
     */
    @Subscribe
    public void onEdit(EditSessionEvent _event)
    {
        Actor actor = _event.getActor();
        World world = _event.getWorld();
        if (actor == null || world == null)
        {
            return;
        }
        if (_event.getStage() == EditSession.Stage.BEFORE_CHANGE && m_lock.isClosed(world.getName()))
        {
            _event.setExtent(new ClosedExtent(_event.getExtent(), () -> explain(actor)));
        }
        else if (_event.getStage() == EditSession.Stage.BEFORE_HISTORY && m_isSomebodyPlaying.getAsBoolean())
        {
            _event.setExtent(new BlockChangeLimiter(_event.getExtent(), m_limit));
        }
    }

    private void explain(Actor _actor)
    {
        Player player = Bukkit.getPlayer(_actor.getUniqueId());
        if (player != null)
        {
            m_lock.explain(player);
        }
    }
}
