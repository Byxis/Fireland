package fr.byxis.player;

import fr.byxis.fireland.Fireland;
import fr.byxis.player.items.ItemEnabler;
import fr.byxis.player.primes.PrimeEvent;
import fr.byxis.player.protection.ProtectionManager;
import fr.byxis.player.pvpmanager.PvPManager;
import fr.byxis.player.pvpmanager.PvpLevel;
import fr.byxis.player.scoreboard.PlayerScoreboardManager;

public class PlayerAddonsEnabler
{

    public PlayerAddonsEnabler(Fireland _fireland)
    {
        new ItemEnabler(_fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PrimeEvent(_fireland), _fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PvpLevel(), _fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PvPManager(_fireland), _fireland);
        _fireland.getServer().getPluginManager().registerEvents(new ProtectionManager(), _fireland);
        _fireland.getServer().getPluginManager().registerEvents(new PlayerScoreboardManager(_fireland), _fireland);
    }

    public void saveAll()
    {
        PrimeEvent.savePrime();
    }
}
