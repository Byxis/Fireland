package fr.byxis.player;

import fr.byxis.fireland.Fireland;
import fr.byxis.player.items.ItemEnabler;
import fr.byxis.player.primes.PrimeEvent;
import fr.byxis.player.scoreboard.PlayerScoreboardManager;

public class PlayerAddonsEnabler
{

    private final Fireland m_fireland;
    private final ItemEnabler m_itemEnabler;

    public PlayerAddonsEnabler(Fireland _fireland)
    {
        this.m_fireland = _fireland;
        m_itemEnabler = new ItemEnabler(_fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PrimeEvent(_fireland), _fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PlayerScoreboardManager(_fireland, m_itemEnabler.getInfectionManager()),
                _fireland);
    }

    public void saveAll()
    {
        m_itemEnabler.saveAll();
        PrimeEvent.savePrime();
    }

    public ItemEnabler getItemEnabler()
    {
        return m_itemEnabler;
    }
}
