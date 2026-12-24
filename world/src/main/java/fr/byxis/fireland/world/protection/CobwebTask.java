package fr.byxis.fireland.world.protection;

import java.util.Collection;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

/**
 * Hurt the players who are in a cobweb. Run it on the main thread.
 */
public class CobwebTask
{
    /** How often the players are hurt. */
    public static final long PERIOD_TICKS = 20;

    private static final double DAMAGE = 0.5;

    private final Protection m_protection;

    /**
     * Create the task.
     *
     * @param _protection what is protected
     */
    public CobwebTask(Protection _protection)
    {
        this.m_protection = _protection;
    }

    /**
     * Run once for every connected player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        _players.stream()
                .filter(player -> player.getGameMode() != GameMode.SPECTATOR && m_protection.appliesTo(player))
                .filter(CobwebTask::isInCobweb)
                .forEach(CobwebTask::hurt);
    }

    private static boolean isInCobweb(Player _player)
    {
        Block feet = _player.getLocation().getBlock();
        return feet.getType() == Material.COBWEB || feet.getRelative(BlockFace.UP).getType() == Material.COBWEB;
    }

    private static void hurt(Player _player)
    {
        _player.damage(DAMAGE);
        _player.getWorld().playSound(_player.getLocation(), Sound.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH,
                SoundCategory.PLAYERS, 1, 1);
    }
}
