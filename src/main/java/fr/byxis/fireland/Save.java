package fr.byxis.fireland;

import fr.byxis.player.primes.PrimeEvent;

public class Save
{

    public static void saveAll(Fireland main)
    {
        if (main.getPlayerAddonsEnabler() != null)
        {
            main.getPlayerAddonsEnabler().saveAll();
        }
    }

    public static void reloadAll(Fireland main)
    {
        if (PrimeEvent.getConfig() != null)
        {
            PrimeEvent.getConfig().reload();
        }
    }
}
