package fr.byxis.fireland;

import fr.byxis.event.SaveEvent;

public class Save
{

    public static void saveAll(Fireland main)
    {
        if (main.getPlayerAddonsEnabler() != null)
        {
            main.getPlayerAddonsEnabler().saveAll();
        }
        if (main.getEssaimManager() != null)
        {
            main.getEssaimManager().getConfigService().saveConfiguration();
        }

        SaveEvent.saveAllPlayerDatas();

    }

    public static void reloadAll(Fireland main)
    {
        if (main.getEssaimManager() != null)
        {
            main.getEssaimManager().getConfigService().reloadConfiguration();
        }
    }
}
