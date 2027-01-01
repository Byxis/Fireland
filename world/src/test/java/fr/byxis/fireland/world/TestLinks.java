package fr.byxis.fireland.world;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.respawn.Side;
import java.time.InstantSource;
import java.util.HashSet;
import java.util.OptionalInt;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The answers of the other modules, chosen by a test. This class contains no test.
 */
public class TestLinks
{
    /** The shop whose level is checked. The others are open to everybody. */
    public static final String SHOP = "passb";
    /** The level of this shop. */
    public static final int SHOP_LEVEL = 25;

    private final Set<Player> m_fighting = new HashSet<>();
    private final Set<Player> m_infected = new HashSet<>();
    private int m_level;

    /**
     * Create the links.
     *
     * @param _plugin   the plugin that owns the travels
     * @param _messages the texts
     * @return the links, which follow the later changes
     */
    public WorldLinks create(Plugin _plugin, Messages _messages)
    {
        return new WorldLinks(new Protections(_messages, InstantSource.system()), new Travels(_plugin, _messages),
                player -> Side.NEUTRAL, player ->
                {
                },
                (player, shop) -> SHOP.equals(shop) && m_level < SHOP_LEVEL ? OptionalInt.of(SHOP_LEVEL) : OptionalInt.empty(),
                m_fighting::contains, m_infected::contains, (player, distance) ->
                {
                }, player -> m_level);
    }

    /**
     * Change the level of everybody.
     *
     * @param _level the level
     */
    public void setLevel(int _level)
    {
        this.m_level = _level;
    }

    /**
     * Put a player in combat.
     *
     * @param _player the player
     */
    public void fight(Player _player)
    {
        m_fighting.add(_player);
    }

    /**
     * Infect a player.
     *
     * @param _player the player
     */
    public void infect(Player _player)
    {
        m_infected.add(_player);
    }
}
