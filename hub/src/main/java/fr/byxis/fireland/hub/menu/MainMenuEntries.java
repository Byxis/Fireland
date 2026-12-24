package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.bounty.BountyModule;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.nest.NestModule;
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

    private static final MenuCard QUESTS_CARD = new MenuCard(0, 2, 2);
    private static final MenuCard BOOSTERS_CARD = new MenuCard(2, 2, 2);
    private static final MenuCard AUCTIONS_CARD = new MenuCard(5, 2, 2);
    private static final MenuCard NESTS_CARD = new MenuCard(7, 2, 2);
    private static final MenuCard BOUNTIES_CARD = new MenuCard(18, 3, 2);
    private static final MenuCard FACTION_CARD = new MenuCard(21, 3, 2);
    private static final MenuCard LEVEL_CARD = new MenuCard(24, 3, 2);

    private final EconomyModule m_economy;
    private final ProgressionModule m_progression;
    private final FactionModule m_factions;
    private final BountyModule m_bounties;
    private final NestModule m_nests;
    private final Optional<Auctions> m_auctions;

    /**
     * Create the buttons.
     *
     * @param _economy     the boosters
     * @param _progression the quests and the levels
     * @param _factions    the faction of the player
     * @param _bounties    the bounties
     * @param _nests       the calendar of the nests
     * @param _auctions    the auctions, or nothing if their plugin is missing
     */
    public MainMenuEntries(EconomyModule _economy, ProgressionModule _progression, FactionModule _factions,
                           BountyModule _bounties, NestModule _nests, Optional<Auctions> _auctions)
    {
        this.m_economy = _economy;
        this.m_progression = _progression;
        this.m_factions = _factions;
        this.m_bounties = _bounties;
        this.m_nests = _nests;
        this.m_auctions = _auctions;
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
                MenuEntry.of(QUESTS_SLOT, QUESTS_CARD, HubMessage.MENU_QUESTS, Material.BELL,
                        player -> m_progression.questMenu().open(player, click -> _back.accept(click.player()))),
                MenuEntry.of(BOOSTERS_SLOT, BOOSTERS_CARD, HubMessage.MENU_BOOSTERS, Material.FIREWORK_ROCKET,
                        player -> m_economy.boosterMenu().openShop(player, click -> _back.accept(click.player()))),
                MenuEntry.of(NESTS_SLOT, NESTS_CARD, HubMessage.MENU_NESTS, Material.DEAD_FIRE_CORAL,
                        player -> m_nests.calendar().open(player, click -> _back.accept(click.player()))),
                MenuEntry.of(BOUNTIES_SLOT, BOUNTIES_CARD, HubMessage.MENU_BOUNTIES, Material.PLAYER_HEAD,
                        player -> m_bounties.menu().open(player, click -> _back.accept(click.player()))),
                MenuEntry.of(FACTION_SLOT, FACTION_CARD, HubMessage.MENU_FACTION, Material.NETHERITE_SWORD,
                        player -> m_factions.menu().open(player, click -> _back.accept(click.player()))),
                new MenuEntry(LEVEL_SLOT, LEVEL_CARD, HubMessage.MENU_LEVEL,
                        (player, name) -> NationBanner.of(m_progression.nations().nationOf(player), name),
                        player -> m_progression.levelMenu().open(player, click -> _back.accept(click.player())))));
        m_auctions.ifPresent(auctions -> entries.add(MenuEntry.of(AUCTIONS_SLOT, AUCTIONS_CARD, HubMessage.MENU_AUCTIONS,
                Material.EMERALD, auctions::open)));
        return entries;
    }
}
