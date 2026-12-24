package fr.byxis.player.items;

import fr.byxis.fireland.Fireland;
import fr.byxis.player.items.backpack.BackPack;

public class ItemEnabler
{

    private final Fireland main;

    public ItemEnabler(Fireland _main)
    {
        this.main = _main;

        // Enable
        backPack();
    }

    private void backPack()
    {
        main.getCommand("backpack").setExecutor(new BackPack());
        main.getServer().getPluginManager().registerEvents(new BackPack(), main);
    }
}
