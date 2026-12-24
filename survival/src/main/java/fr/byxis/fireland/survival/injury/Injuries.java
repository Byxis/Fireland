package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.BodyEffect;
import java.util.UUID;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Break and heal the legs of the connected players. Every method runs on the main thread.
 */
public class Injuries
{
    private static final String BREAK_SOUND = "minecraft:entity.player.bonebreak";

    private final SessionStore<Boolean> m_store;
    private final EventPublisher m_events;
    private final Messages m_messages;

    /**
     * Create the service.
     *
     * @param _store    whether each connected player has a broken leg
     * @param _events   announces the broken legs
     * @param _messages the texts
     */
    public Injuries(SessionStore<Boolean> _store, EventPublisher _events, Messages _messages)
    {
        this.m_store = _store;
        this.m_events = _events;
        this.m_messages = _messages;
    }

    /**
     * Tell a real player from a character of another plugin, whose data is not loaded.
     *
     * @param _player the player
     * @return whether this player can be injured and healed
     */
    boolean isKnown(UUID _player)
    {
        return m_store.find(_player).isPresent();
    }

    /**
     * Tell if a connected player has a broken leg.
     *
     * @param _player the player
     * @return false if the player is healthy or not connected
     */
    public boolean isLegBroken(UUID _player)
    {
        return m_store.find(_player).orElse(false);
    }

    /**
     * Break the leg of a player. Nothing happens if it is already broken, or for a character of another plugin.
     *
     * @param _player the player
     */
    public void breakLeg(Player _player)
    {
        UUID uuid = _player.getUniqueId();
        if (!isKnown(uuid) || isLegBroken(uuid))
        {
            return;
        }
        m_store.update(uuid, isBroken -> true);
        BodyEffect.BROKEN_LEG.display(_player, true);
        _player.getWorld().playSound(_player.getLocation(), BREAK_SOUND, SoundCategory.PLAYERS, 1, 1);
        m_messages.error(_player, SurvivalMessage.LEG_BROKEN);
        m_events.publish(new LegBrokenEvent(_player));
    }

    /**
     * Heal the leg of a player. Nothing happens if it is not broken.
     *
     * @param _player the player
     */
    public void heal(Player _player)
    {
        if (isLegBroken(_player.getUniqueId()))
        {
            m_store.update(_player.getUniqueId(), isBroken -> false);
            BodyEffect.BROKEN_LEG.display(_player, false);
        }
    }
}
