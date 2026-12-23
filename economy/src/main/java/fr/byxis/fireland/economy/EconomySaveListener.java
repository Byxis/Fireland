package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.economy.bank.BankChests;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Purses;
import java.util.UUID;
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
     * Save every player, or the one who leaves.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        _event.getPlayerId().ifPresentOrElse(this::save, this::saveAll);
    }

    private void save(UUID _player)
    {
        m_purses.save(_player);
        m_tokens.save(_player);
        m_chests.save(_player);
    }

    private void saveAll()
    {
        m_purses.saveAll();
        m_tokens.saveAll();
        m_chests.saveAll();
    }
}
