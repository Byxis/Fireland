package fr.byxis.fireland.hub.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.player.PlayerRepository;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.RankName;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ProfileMenuTest
{
    private static final int HEAD = 10;
    private static final int LEVEL = 13;
    private static final int NATION = 15;
    private static final int FACTION = 22;
    private static final int LAST = 24;
    private static final int BACK = 36;
    private static final int LIST_BACK = 45;

    private final List<String> m_actions = new ArrayList<>();
    private final List<Survivor> m_survivors = new ArrayList<>();
    private boolean m_canOffer = true;
    private boolean m_isOnline = true;
    private PlayerMock m_anna;
    private PlayerMock m_ben;
    private ProfileMenu m_menu;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        server.getPluginManager().registerEvents(new MenuListener(Runnable::run, player -> false),
                MockBukkit.createMockPlugin());
        m_anna = server.addPlayer("Anna");
        m_ben = server.addPlayer("Ben");
        m_menu = new ProfileMenu(TestMessages.create(), source(), new ProfileActions(
                (player, back) -> m_actions.add("levels"),
                (player, then) -> m_actions.add("nation"),
                (player, back) -> m_actions.add("faction"),
                (player, target) -> m_canOffer,
                (player, target, back) -> m_actions.add("offer")));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void theOwnProfileLeadsToTheOtherMenus()
    {
        open(m_anna);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals(Material.PLAYER_HEAD, item(HEAD).getType());
        click(LEVEL);
        click(FACTION);
        click(NATION);

        assertEquals(List.of("levels", "faction", "nation"), m_actions);
    }

    @Test
    void theListLeadsToAProfileAndBack()
    {
        m_survivors.add(new Survivor(m_ben.getUniqueId(), "Ben", true, 50, Optional.of("Wolves")));
        open(m_anna);
        click(LAST);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        click(0);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals(Material.CROSSBOW, item(LAST).getType());
        click(LAST);
        click(BACK);
        assertEquals(Material.PLAYER_HEAD, item(0).getType());
        click(LIST_BACK);
        assertEquals(Material.SPYGLASS, item(LAST).getType());

        assertEquals(List.of("offer"), m_actions);
    }

    @Test
    void theProfileOfAnotherSurvivorOnlyAllowsABounty()
    {
        open(m_ben);
        click(LEVEL);
        click(FACTION);
        click(NATION);
        assertEquals(List.of(), m_actions);
        click(HEAD);

        assertEquals(List.of("offer"), m_actions);
    }

    @Test
    void noBountyIsOfferedWhenItIsRefusedOrTheTargetIsAway()
    {
        m_canOffer = false;
        open(m_ben);
        click(HEAD);
        assertEquals(null, item(LAST));

        m_canOffer = true;
        m_isOnline = false;
        open(m_ben);
        click(HEAD);

        assertEquals(List.of(), m_actions);
    }

    @Test
    void theBountyIsWrittenUnderItsTileToo()
    {
        open(m_ben);
        assertEquals(2, written("350$"));

        m_canOffer = false;
        open(m_ben);
        assertEquals(1, written("350$"));
    }

    @Test
    void theCommandShowsOnlyTheSurvivorsOfTheList() throws CommandSyntaxException
    {
        PlayerDirectory directory = new PlayerDirectory(new PlayerRepository(null)
        {
            @Override
            public List<KnownPlayer> findAll()
            {
                return List.of(new KnownPlayer(m_anna.getUniqueId(), "Anna"),
                        new KnownPlayer(m_ben.getUniqueId(), "Ben"));
            }
        });
        CommandRunner commands = new CommandRunner(new ProfileCommand(
                new CommandSupport(TestMessages.create(), directory), m_menu, source()));
        m_anna.addAttachment(MockBukkit.createMockPlugin(), HubPermission.PROFILE_OPEN.path(), true);

        assertEquals(List.of("command.not-connected"), commands.run(m_anna, "profile Ben"));
        m_survivors.add(new Survivor(m_ben.getUniqueId(), "Ben", true, 0, Optional.empty()));
        assertEquals(List.of(), commands.run(m_anna, "profile Ben"));
        assertEquals(Material.CROSSBOW, item(LAST).getType());
        assertEquals(List.of(), commands.run(m_anna, "profile"));
        assertEquals(Material.SPYGLASS, item(LAST).getType());
    }

    private ProfileSource source()
    {
        return new ProfileSource()
        {
            @Override
            public void read(Player _reader, UUID _player, Consumer<Profile> _answer)
            {
                _answer.accept(new Profile(_player, "Somebody", m_isOnline, 12, Nation.STATE,
                        new RankName(Nation.STATE, 1), Optional.empty(), Optional.of(Instant.EPOCH),
                        Optional.of("A very long faction"), 350, Optional.of(Instant.EPOCH)));
            }

            @Override
            public List<Survivor> survivors(Player _reader)
            {
                return List.copyOf(m_survivors);
            }
        };
    }

    private void open(PlayerMock _target)
    {
        m_menu.open(m_anna, _target.getUniqueId(), Optional.empty());
    }

    private int written(String _text)
    {
        return ResourcePack.writtenOn(m_anna).split(Pattern.quote(_text), -1).length - 1;
    }

    private ItemStack item(int _slot)
    {
        return m_anna.getOpenInventory().getTopInventory().getItem(_slot);
    }

    private void click(int _slot)
    {
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, _slot);
    }
}
