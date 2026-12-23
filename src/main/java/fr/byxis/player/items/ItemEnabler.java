package fr.byxis.player.items;

import fr.byxis.fireland.Fireland;
import fr.byxis.player.items.backpack.BackPack;
import fr.byxis.player.items.compass.Compass;
import fr.byxis.player.items.lamp.Lamp;
import fr.byxis.player.items.notes.OpenNotes;
import fr.byxis.player.items.parachute.Parachute;

public class ItemEnabler
{

    private final Fireland main;

    public ItemEnabler(Fireland _main)
    {
        this.main = _main;

        // Enable
        backPack();
        lamp();
        parachute();
        boussole();
        notes();
    }

    private void backPack()
    {
        main.getCommand("backpack").setExecutor(new BackPack());
        main.getServer().getPluginManager().registerEvents(new BackPack(), main);
    }

    private void lamp()
    {
        main.getServer().getPluginManager().registerEvents(new Lamp(main), main);
    }

    private void parachute()
    {
        main.getServer().getPluginManager().registerEvents(new Parachute(main), main);
    }

    private void boussole()
    {
        main.getServer().getPluginManager().registerEvents(new Compass(main), main);
    }

    private void notes()
    {
        OpenNotes openNotes = new OpenNotes(main);
        main.getServer().getPluginManager().registerEvents(openNotes, main);
        main.getCommand("fnote").setExecutor(openNotes);

    }
}
