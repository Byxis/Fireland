package fr.byxis.fireland.survival.stealth;

import java.util.function.DoubleSupplier;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * The noise of a shot: it brings the monsters to the player who fired.
 */
public class ShotNoise
{
    /** The far cry of a monster, from the resource pack. */
    static final String CRY = "minecraft:entity.infected.scream_far";

    private static final double CRY_DISTANCE = 60;
    private static final double CRY_CHANCE = 0.1;
    private static final float CRY_VOLUME = 3;

    private final Traces m_traces;
    private final Monsters m_monsters;
    private final DoubleSupplier m_dice;

    /**
     * Create the noise.
     *
     * @param _traces   the last actions of the players
     * @param _monsters tells which creatures are monsters
     * @param _dice     gives a number from 0 included to 1 excluded
     */
    public ShotNoise(Traces _traces, Monsters _monsters, DoubleSupplier _dice)
    {
        this.m_traces = _traces;
        this.m_monsters = _monsters;
        this.m_dice = _dice;
    }

    /**
     * Make every monster notice the shooter, and bring the ones that hear the shot. A monster that already hunts a closer
     * player keeps its prey.
     *
     * @param _shooter  the player who fired
     * @param _distance how far the shot is heard, in blocks
     */
    public void spread(Player _shooter, double _distance)
    {
        m_traces.leave(_shooter.getUniqueId(), Trace.SHOT);
        Location source = _shooter.getLocation();
        for (Mob monster : source.getNearbyEntitiesByType(Mob.class, _distance, m_monsters::contains))
        {
            double distance = source.distance(monster.getLocation());
            if (distance <= _distance && !hasCloserPrey(monster, distance))
            {
                monster.setTarget(_shooter);
                cryFromFar(_shooter, monster, distance);
            }
        }
    }

    private static boolean hasCloserPrey(Mob _monster, double _distance)
    {
        LivingEntity target = _monster.getTarget();
        return target instanceof Player && target.getWorld().equals(_monster.getWorld())
                && target.getLocation().distance(_monster.getLocation()) <= _distance;
    }

    private void cryFromFar(Player _shooter, Mob _monster, double _distance)
    {
        if (_distance > CRY_DISTANCE && m_dice.getAsDouble() < CRY_CHANCE)
        {
            _shooter.playSound(_shooter.getLocation(), CRY, SoundCategory.HOSTILE, CRY_VOLUME, 1);
            _monster.getWorld().playSound(_monster.getLocation(), CRY, SoundCategory.HOSTILE, CRY_VOLUME, 1);
        }
    }
}
