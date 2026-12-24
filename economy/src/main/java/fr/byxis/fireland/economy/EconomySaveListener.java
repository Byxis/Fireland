package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.economy.bank.BankChests;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Purses;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Save the pocket money, the tokens and the chests of the banks at the same moment as the world and the inventories.
 */
class EconomySaveListener implements Listener
{
    private final Purses m_purses;
    private final Tokens m_tokens;
    private final BankChests m_chests;

    /**
     * Create the listener.
     *
     * @param _purses the pocket money
     * @param _tokens the tokens
     * @param _chests the chests of the banks
     */
    EconomySaveListener(Purses _purses, Tokens _tokens, BankChests _chests)
    {
        this.m_purses = _purses;
        this.m_tokens = _tokens;
        this.m_chests = _chests;
    }

    /**
     * Save everything that changed.
     *
     * @param _event the save of the server
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_purses.saveAll();
        m_tokens.saveAll();
        m_chests.saveAll();
    }
}
