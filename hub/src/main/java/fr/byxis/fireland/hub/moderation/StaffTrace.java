package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Keeps in the statistics what each moderator does in the mode, to answer a player who complains, and to find a missing item.
 */
public class StaffTrace
{
    private static final String IN_COMBAT = "IN_COMBAT";
    private static final int LONGEST_SUBJECT = 100;

    private final PlayerFacts m_facts;
    private final Predicate<Player> m_isFighting;
    private final Function<ItemStack, Optional<String>> m_items;
    private final InstantSource m_clock;
    private final Map<UUID, Instant> m_entrances = new HashMap<>();

    /**
     * Create the trace.
     *
     * @param _facts      where the facts are recorded
     * @param _isFighting tells if a player is in combat
     * @param _items      finds the name of an item of Fireland
     * @param _clock      gives the length of a visit
     */
    public StaffTrace(PlayerFacts _facts, Predicate<Player> _isFighting, Function<ItemStack, Optional<String>> _items,
                      InstantSource _clock)
    {
        this.m_facts = _facts;
        this.m_isFighting = _isFighting;
        this.m_items = _items;
        this.m_clock = _clock;
    }

    /**
     * Record an entrance. Call it before the combat ends.
     *
     * @param _moderator the moderator
     */
    void enter(Player _moderator)
    {
        m_entrances.put(_moderator.getUniqueId(), m_clock.instant());
        m_facts.record(StaffFactType.STAFF_ENTERED, _moderator, m_isFighting.test(_moderator) ? IN_COMBAT : null);
    }

    /**
     * Record the end of a visit. Nothing happens if its start is not known, for example after a crash.
     *
     * @param _moderator the moderator
     */
    void leave(Player _moderator)
    {
        Instant entrance = m_entrances.remove(_moderator.getUniqueId());
        if (entrance != null)
        {
            long seconds = Duration.between(entrance, m_clock.instant()).toSeconds();
            m_facts.record(StaffFactType.STAFF_LEFT, _moderator, null, BigDecimal.valueOf(seconds));
        }
    }

    /**
     * Record that a moderator sees through the eyes of a player.
     *
     * @param _moderator the moderator
     * @param _player    the player
     */
    void watch(Player _moderator, Player _player)
    {
        m_facts.record(StaffFactType.STAFF_WATCHED, _moderator, _player.getName());
    }

    /**
     * Record that a moderator opens the sheet of a player.
     *
     * @param _moderator the moderator
     * @param _player    the name of the player, connected or not
     */
    public void read(Player _moderator, String _player)
    {
        m_facts.record(StaffFactType.STAFF_READ, _moderator, _player);
    }

    /**
     * Record that an item moved between a moderator and a player.
     *
     * @param _type      {@link StaffFactType#STAFF_TOOK} or {@link StaffFactType#STAFF_GAVE}
     * @param _moderator the moderator
     * @param _player    the name of the player, connected or not
     * @param _item      the item
     * @param _amount    the quantity
     */
    public void move(StaffFactType _type, Player _moderator, String _player, ItemStack _item, int _amount)
    {
        String subject = _player + ": " + m_items.apply(_item).orElseGet(() -> _item.getType().getKey().getKey());
        m_facts.record(_type, _moderator, subject.substring(0, Math.min(subject.length(), LONGEST_SUBJECT)),
                BigDecimal.valueOf(_amount));
    }
}
