package fr.byxis.player.intendant;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.hub.menu.LegacyMenus;
import fr.byxis.player.intendant.menu.MenuEssaim;
import fr.byxis.player.intendant.menu.MenuPrime;
import org.bukkit.entity.Player;

/**
 * Open the menus that are still in the old code.
 */
public class OldMenus implements LegacyMenus
{
    private final Fireland m_main;

    /**
     * Create the access.
     *
     * @param _main the plugin
     */
    public OldMenus(Fireland _main)
    {
        this.m_main = _main;
    }

    @Override
    public void openNests(Player _player)
    {
        MenuEssaim.openEssaimMenu(m_main, _player);
    }

    @Override
    public void openBounties(Player _player)
    {
        MenuPrime.openPrime(m_main, _player);
    }
}
