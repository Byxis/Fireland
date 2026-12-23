package fr.byxis.fireland.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.economy.bank.Bank;
import fr.byxis.fireland.economy.bank.BankChests;
import fr.byxis.fireland.economy.bank.BankItemRepository;
import fr.byxis.fireland.economy.bank.BankItems;
import fr.byxis.fireland.economy.wallet.PurseRepository;
import fr.byxis.fireland.economy.wallet.Purses;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EconomySaveListenerTest
{
    private EconomyServer m_server;
    private Purses m_purses;
    private BankItems m_items;
    private EconomySaveListener m_listener;
    private UUID m_anna;
    private UUID m_boris;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_purses = new Purses(new PurseRepository(m_server.database().get()), m_server.background(),
                EconomyServer.logger());
        m_items = new BankItems(new BankItemRepository(m_server.database().get()), m_server.background(),
                EconomyServer.logger());
        BankChests chests = new BankChests(new Bank(m_server.accounts(), m_server.wallet()), m_items,
                m_server.messages());
        m_listener = new EconomySaveListener(m_purses, m_server.tokens(), chests);
        m_anna = m_server.join("Anna").getUniqueId();
        m_boris = m_server.join("Boris").getUniqueId();
        earn(m_anna);
        earn(m_boris);
        assertUnsaved(2);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void earn(UUID _player)
    {
        m_purses.add(_player, BigDecimal.TEN);
        m_server.tokens().give(_player, 3, Reason.QUEST, "");
        m_items.save(_player, 0, Map.of(0, ItemStack.of(Material.DIAMOND)));
    }

    private void assertUnsaved(int _players)
    {
        assertEquals(_players, m_purses.countUnsaved());
        assertEquals(_players, m_server.tokens().countUnsaved());
        assertEquals(_players, m_items.countUnsaved());
    }

    @Test
    void savesEveryPlayerWithTheWorld()
    {
        m_listener.onSave(new PlayerDataSaveEvent());

        assertUnsaved(0);
    }

    @Test
    void savesOnlyThePlayerWhoLeaves()
    {
        m_listener.onSave(new PlayerDataSaveEvent(m_anna));

        assertUnsaved(1);
        assertEquals(Map.of(m_anna, new BigDecimal("10.00")),
                new PurseRepository(m_server.database().get()).load());
    }
}
