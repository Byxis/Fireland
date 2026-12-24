package fr.byxis.player;

import fr.byxis.fireland.Fireland;
import fr.byxis.player.primes.PrimeEvent;

public class PlayerAddonsEnabler
{

    public PlayerAddonsEnabler(Fireland _fireland)
    {
        _fireland.getServer().getPluginManager().registerEvents(new PrimeEvent(_fireland), _fireland);
    }

    public void saveAll()
    {
        PrimeEvent.savePrime();
    }
}
