package fr.byxis.fireland;

public class Save
{

    public static void saveAll(Fireland main)
    {
        if (main.getEssaimManager() != null)
        {
            main.getEssaimManager().getConfigService().saveConfiguration();
        }
    }

    public static void reloadAll(Fireland main)
    {
        if (main.getEssaimManager() != null)
        {
            main.getEssaimManager().getConfigService().reloadConfiguration();
        }
    }
}
