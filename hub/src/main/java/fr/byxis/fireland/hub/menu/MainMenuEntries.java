package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.progression.ProgressionModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The buttons of the main menu, and what each one opens.
 */
public class MainMenuEntries
{
    private static final int QUESTS_SLOT = 10;
    private static final int BOOSTERS_SLOT = 12;
    private static final int AUCTIONS_SLOT = 14;
    private static final int NESTS_SLOT = 16;
    private static final int BOUNTIES_SLOT = 29;
    private static final int FACTION_SLOT = 31;
    private static final int LEVEL_SLOT = 33;

    private final EconomyModule m_economy;
    private final ProgressionModule m_progression;
    private final LegacyMenus m_legacy;
    private final Optional<Auctions> m_auctions;
    private final Messages m_messages;

    /**
     * Create the buttons.
     *
     * @param _economy     the boosters
     * @param _progression the quests and the levels
     * @param _legacy      the menus that no module owns yet
     * @param _auctions    the auctions, or nothing if their plugin is missing
     * @param _messages    the texts
     */
    public MainMenuEntries(EconomyModule _economy, ProgressionModule _progression, LegacyMenus _legacy,
                           Optional<Auctions> _auctions, Messages _messages)
    {
        this.m_economy = _economy;
        this.m_progression = _progression;
        this.m_legacy = _legacy;
        this.m_auctions = _auctions;
        this.m_messages = _messages;
    }

    /**
     * Get the buttons.
     *
     * @param _back opens the main menu again
     * @return the buttons
     */
    public List<MenuEntry> list(Consumer<Player> _back)
    {
        List<MenuEntry> entries = new ArrayList<>(List.of(
                MenuEntry.of(QUESTS_SLOT, HubMessage.MENU_QUESTS, Material.BELL,
                        player -> m_progression.questMenu().open(player, click -> _back.accept(click.player()))),
                MenuEntry.of(BOOSTERS_SLOT, HubMessage.MENU_BOOSTERS, Material.FIREWORK_ROCKET,
                        player -> m_economy.boosterMenu().openShop(player, click -> _back.accept(click.player()))),
                MenuEntry.of(NESTS_SLOT, HubMessage.MENU_NESTS, Material.DEAD_FIRE_CORAL, m_legacy::openNests),
                MenuEntry.of(BOUNTIES_SLOT, HubMessage.MENU_BOUNTIES, Material.PLAYER_HEAD, m_legacy::openBounties),
                MenuEntry.of(FACTION_SLOT, HubMessage.MENU_FACTION, Material.NETHERITE_SWORD, this::openFaction),
                new MenuEntry(LEVEL_SLOT, HubMessage.MENU_LEVEL,
                        (player, name) -> NationBanner.of(m_progression.nations().nationOf(player), name),
                        player -> m_progression.levelMenu().open(player, click -> _back.accept(click.player())))));
        m_auctions.ifPresent(auctions ->
                entries.add(MenuEntry.of(AUCTIONS_SLOT, HubMessage.MENU_AUCTIONS, Material.EMERALD, auctions::open)));
        return entries;
    }

    private void openFaction(Player _player)
    {
        if (!m_legacy.openFaction(_player))
        {
            m_messages.error(_player, HubMessage.MENU_NO_FACTION);
        }
    }
}
