package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.BodyEffect;
import fr.byxis.fireland.survival.effect.Mortals;
import java.time.Duration;
import java.time.InstantSource;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Infect and heal the connected players. Every method runs on the main thread, and does nothing for a player whose data
 * is not loaded, such as a character of another plugin.
 */
public class Infections
{
    private static final String BITE_SOUND = "minecraft:entity.infected.bite";

    private final SessionStore<InfectionStatus> m_store;
    private final InfectionRules m_rules;
    private final ArmorProtection m_armor;
    private final EventPublisher m_events;
    private final Messages m_messages;
    private final InstantSource m_clock;
    private final Set<UUID> m_dying = new HashSet<>();

    /**
     * Create the service.
     *
     * @param _store    the infection of the connected players
     * @param _rules    the rules
     * @param _armor    the protection of the armor
     * @param _events   announces who is infected and who is cured
     * @param _messages the texts
     * @param _clock    the current time
     */
    public Infections(SessionStore<InfectionStatus> _store, InfectionRules _rules, ArmorProtection _armor,
                      EventPublisher _events, Messages _messages, InstantSource _clock)
    {
        this.m_store = _store;
        this.m_rules = _rules;
        this.m_armor = _armor;
        this.m_events = _events;
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Get the infection of a connected player.
     *
     * @param _player the player
     * @return the infection, or empty if the player is healthy or not connected
     */
    public Optional<Infection> find(UUID _player)
    {
        return m_store.find(_player).flatMap(InfectionStatus::infection);
    }

    /**
     * Tell if a connected player is infected.
     *
     * @param _player the player
     * @return false if the player is healthy or not connected
     */
    public boolean isInfected(UUID _player)
    {
        return find(_player).isPresent();
    }

    /**
     * Tell if a connected player feels their infection now.
     *
     * @param _player the player
     * @return false for a healthy or a dead player, and for the staff in creative or spectator mode
     */
    public boolean isSuffering(Player _player)
    {
        return Mortals.isMortal(_player) && !_player.isDead() && isInfected(_player.getUniqueId());
    }

    /**
     * Expose a player to an infection. The dice and the armor decide.
     *
     * @param _player the player
     * @param _kind   the infection
     */
    public void expose(Player _player, InfectionKind _kind)
    {
        if (isVulnerable(_player) && m_rules.isCaught(m_armor.of(armorOf(_player))))
        {
            infect(_player, _kind);
        }
    }

    /**
     * Give an infection that no armor stops, for example with a drink, unless the player is already infected or immune.
     *
     * @param _player the player
     * @param _kind   the infection
     */
    public void contaminate(Player _player, InfectionKind _kind)
    {
        if (isVulnerable(_player))
        {
            infect(_player, _kind);
        }
    }

    private boolean isVulnerable(Player _player)
    {
        return Mortals.isMortal(_player) && !_player.isInvulnerable() && m_store.find(_player.getUniqueId())
                .filter(status -> m_rules.isVulnerable(status, m_clock.instant())).isPresent();
    }

    private static List<String> armorOf(Player _player)
    {
        return Arrays.stream(_player.getInventory().getArmorContents()).filter(Objects::nonNull)
                .map(piece -> piece.getType().name()).toList();
    }

    /**
     * Expose each of two players to the infection of the other, after a hit with bare hands.
     *
     * @param _attacker who hit
     * @param _victim   who was hit
     */
    public void touch(Player _attacker, Player _victim)
    {
        Optional<Infection> ofAttacker = find(_attacker.getUniqueId());
        Optional<Infection> ofVictim = find(_victim.getUniqueId());
        ofAttacker.ifPresent(infection -> expose(_victim, infection.kind()));
        ofVictim.ifPresent(infection -> expose(_attacker, infection.kind()));
    }

    /**
     * Give an infection, whatever protects the player. It replaces the current one.
     *
     * @param _player the player
     * @param _kind   the infection
     */
    public void infect(Player _player, InfectionKind _kind)
    {
        if (m_store.find(_player.getUniqueId()).isPresent())
        {
            m_store.update(_player.getUniqueId(), status -> m_rules.infect(status, _kind, m_clock.instant()));
            announce(_player, _kind);
        }
    }

    private void announce(Player _player, InfectionKind _kind)
    {
        BodyEffect.INFECTION.display(_player, true);
        m_messages.info(_player, SurvivalMessage.INFECTED,
                Placeholder.component("kind", m_messages.text(_player, _kind)));
        _player.showTitle(Title.title(m_messages.text(_player, SurvivalMessage.INFECTED_TITLE), Component.empty()));
        _player.playSound(_player.getLocation(), BITE_SOUND, 1, 1);
        m_events.publish(new PlayerInfectedEvent(_player, _kind));
    }

    /**
     * Heal a player.
     *
     * @param _player the player
     * @return false if the player was not infected
     */
    public boolean cure(Player _player)
    {
        Optional<Infection> infection = find(_player.getUniqueId());
        infection.ifPresent(cured ->
        {
            forget(_player);
            m_events.publish(new PlayerCuredEvent(_player, cured.kind()));
        });
        return infection.isPresent();
    }

    /**
     * End the infection of a player who died.
     *
     * @param _player the player
     */
    void forget(Player _player)
    {
        m_store.update(_player.getUniqueId(), status -> status.withInfection(null));
        BodyEffect.INFECTION.display(_player, false);
    }

    /**
     * Tell if a vaccine would do something.
     *
     * @param _player the player
     * @return false if the player is already immune, or has the last infection
     */
    public boolean canVaccinate(Player _player)
    {
        return m_store.find(_player.getUniqueId())
                .flatMap(status -> m_rules.vaccinate(status, m_clock.instant())).isPresent();
    }

    /**
     * Use a vaccine: a healthy player becomes immune, and an infected one gets the next infection.
     *
     * @param _player the player
     */
    public void vaccinate(Player _player)
    {
        if (!canVaccinate(_player))
        {
            return;
        }
        InfectionStatus after = m_store.update(_player.getUniqueId(),
                status -> m_rules.vaccinate(status, m_clock.instant()).orElse(status));
        after.infection().ifPresentOrElse(infection ->
        {
            m_messages.error(_player, SurvivalMessage.INFECTION_WORSE);
            announce(_player, infection.kind());
        }, () ->
        {
            showImmunity(_player);
            m_messages.success(_player, SurvivalMessage.IMMUNE);
        });
    }

    /**
     * Show how long a vaccine still protects a player. The immunity goes on while they are away, and after a death.
     *
     * @param _player the player
     */
    void showImmunity(Player _player)
    {
        BodyEffect.VACCINATED.display(_player, immunityLeft(_player.getUniqueId()));
    }

    /**
     * Get how long a vaccine still protects a connected player.
     *
     * @param _player the player
     * @return the time left, or zero for a player who is not protected or not connected
     */
    public Duration immunityLeft(UUID _player)
    {
        return m_store.find(_player).map(status -> status.immunityLeft(m_clock.instant())).orElse(Duration.ZERO);
    }

    /**
     * Leave some time to an infected player who comes back.
     *
     * @param _player the player
     */
    void comeBack(Player _player)
    {
        if (isInfected(_player.getUniqueId()))
        {
            m_store.update(_player.getUniqueId(), status -> m_rules.comeBack(status, m_clock.instant()));
        }
    }

    /**
     * Kill a player because of their infection.
     *
     * @param _player the player
     */
    public void kill(Player _player)
    {
        m_dying.add(_player.getUniqueId());
        try
        {
            _player.setHealth(0);
        }
        finally
        {
            m_dying.remove(_player.getUniqueId());
        }
    }

    /**
     * Tell, during the death of a player, if the infection is the cause. Withering counts, because the infection does it.
     *
     * @param _player the player who dies
     * @return false if an infected player dies from something else, such as a fall
     */
    public boolean isKilling(Player _player)
    {
        EntityDamageEvent last = _player.getLastDamageCause();
        return m_dying.contains(_player.getUniqueId())
                || isInfected(_player.getUniqueId()) && last != null && last.getCause() == DamageCause.WITHER;
    }
}
