package fr.byxis.fireland.survival.stealth;

import java.util.Collection;
import java.util.Set;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The rules of the stealth, apart from the game.
 */
public class StealthRules
{
    private final StealthSettings m_settings;

    /**
     * Create the rules.
     *
     * @param _settings the values of the file
     */
    public StealthRules(StealthSettings _settings)
    {
        this.m_settings = _settings;
    }

    /**
     * Tell how well a player is hidden.
     *
     * @param _posture what they do and wear
     * @return a score from 0 to {@link Stealth#MAXIMUM}
     */
    public double score(Posture _posture)
    {
        if (_posture.isRevealed())
        {
            return 0;
        }
        StealthSettings.Costs costs = m_settings.costs();
        double cost = costIf(_posture.isMoving(), costs.moving())
                - costIf(_posture.isMoving() && _posture.isSneaking(), m_settings.sneaking())
                + costIf(_posture.isRunning(), costs.running())
                + costIf(_posture.isInAir(), costs.inAir())
                + costIf(_posture.isEating(), costs.eating())
                + costIf(_posture.hasLamp(), costs.lamp())
                - camouflage(_posture.camouflage());
        return Math.clamp(Stealth.MAXIMUM - cost, 0, Stealth.MAXIMUM);
    }

    private static double costIf(boolean _isTrue, double _cost)
    {
        return _isTrue ? _cost : 0;
    }

    private double camouflage(Set<EquipmentSlot> _worn)
    {
        StealthSettings.Camouflage camouflage = m_settings.camouflage();
        double value = _worn.stream().mapToDouble(slot -> camouflage.values().getOrDefault(slot, 0.0)).sum();
        return _worn.containsAll(camouflage.values().keySet()) ? value : value * camouflage.incompleteSet();
    }

    /**
     * Tell if a monster sees a player, when nothing is between them.
     *
     * @param _distance   the distance between them, in blocks
     * @param _angle      the angle between where the monster looks and where the player is, in degrees
     * @param _isSneaking whether the player sneaks
     * @return true if the player is in the field of view, or close enough to be noticed from every side
     */
    public boolean isSeen(double _distance, double _angle, boolean _isSneaking)
    {
        StealthSettings.Sight sight = m_settings.sight();
        double close = _isSneaking ? sight.sneakingCloseDistance() : sight.closeDistance();
        double far = _isSneaking ? sight.sneakingDistance() : sight.distance();
        return _distance <= close || _distance <= far && _angle <= sight.angle() / 2;
    }

    /**
     * Tell if the noise of a player gives them away to a monster.
     *
     * @param _stealth  how well the player is hidden
     * @param _distance the distance between them, in blocks
     * @return true if the player just fired, or if the monster is close enough
     */
    public boolean isNoticed(Stealth _stealth, double _distance)
    {
        double exposure = Stealth.MAXIMUM - _stealth.score();
        return _stealth.hasFired() || _distance < m_settings.noticeFactor() * exposure * exposure;
    }

    /**
     * Tell how far a shot is heard.
     *
     * @param _weapon      the title of the weapon in WeaponMechanics
     * @param _attachments the titles of the attachments on it
     * @return the distance in blocks
     */
    public double noise(String _weapon, Collection<String> _attachments)
    {
        Set<String> silencers = m_settings.shot().silencers();
        boolean isSilenced = silencers.contains(_weapon) || _attachments.stream().anyMatch(silencers::contains);
        return isSilenced ? m_settings.shot().silencedNoise() : m_settings.shot().noise();
    }
}
