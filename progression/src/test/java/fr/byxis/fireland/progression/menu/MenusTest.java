package fr.byxis.fireland.progression.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.ProgressionServer;
import fr.byxis.fireland.progression.command.LevelCommand;
import fr.byxis.fireland.progression.command.QuestsCommand;
import fr.byxis.fireland.progression.level.LevelRewards;
import fr.byxis.fireland.progression.nation.NationDialog;
import fr.byxis.fireland.progression.nation.NationShop;
import fr.byxis.fireland.progression.quest.DailyQuests;
import fr.byxis.fireland.progression.quest.QuestProgress;
import fr.byxis.fireland.progression.quest.QuestTexts;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MenusTest
{
    private static final int NATION = 47;
    private static final int PREVIOUS = 51;
    private static final int NEXT = 52;
    private static final int BONUS = 31;
    private static final int FIRST_QUEST = 10;

    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private PlayerMock m_player;
    private PlayerMock m_admin;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        EconomyServer economy = m_server.economy();
        m_player = economy.join("Anna");
        m_admin = economy.join("Ben");
        economy.allow(m_admin, ProgressionPermission.LEVEL_MANAGE, ProgressionPermission.QUESTS_MANAGE);
        LevelRewards rewards = new LevelRewards(m_server.players(), m_server.levelFile(),
                id -> Optional.of(ItemStack.of(Material.STONE)), economy.wallet(), economy.tokens(),
                (player, permission) ->
                {
                });
        NationDialog dialog = new NationDialog(m_server.nations(), new NationShop(m_server.nations(),
                economy.wallet(), economy.tokens(), new TokenCashier(economy.tokens(), economy.messages()),
                economy.messages()), economy.messages());
        economy.register(new LevelCommand(economy.commandSupport(), m_server.levels(),
                new LevelMenu(m_server.levels(), rewards, m_server.nations(), dialog, economy.messages())));
        economy.register(new QuestsCommand(economy.commandSupport(), m_server.quests(),
                new QuestMenu(m_server.quests(), m_server.questFile(), QuestTexts.load(m_folder,
                        getClass().getClassLoader(), m_server.questFile().book()), economy.messages())));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void giveFinishedQuests()
    {
        List<QuestProgress> quests = Stream.of("crafting", "buying", "selling", "chests")
                .map(id -> new QuestProgress(id, 1, Set.of(), true)).toList();
        m_server.players().update(m_player.getUniqueId(), progress -> progress.withQuests(
                new DailyQuests(LocalDate.of(2026, 12, 14), quests, false)));
    }

    @Test
    void onlyTheStaffChangesALevel() throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_server.economy().run(m_player, "level set Anna 10"));
        assertThrows(CommandSyntaxException.class, () -> m_server.economy().run(m_admin, "level set Anna 101"));
        assertEquals(List.of("progression.level.changed"), m_server.economy().run(m_admin, "level set Anna 10"));
        m_server.economy().run(m_admin, "level add Anna 1000");

        assertTrue(m_server.levels().levelOf(m_player) > 10);
    }

    @Test
    void aClickTakesTheRewardOnce() throws CommandSyntaxException
    {
        m_server.levels().set(m_player, 2);
        m_server.economy().run(m_player, "level");
        assertEquals(List.of("progression.level.name", "progression.level.money", "progression.level.take"),
                EconomyServer.icon(m_player, 1));

        EconomyServer.click(m_player, 1, ClickType.LEFT);
        EconomyServer.click(m_player, 1, ClickType.LEFT);
        EconomyServer.click(m_player, 2, ClickType.LEFT);

        assertEquals(List.of("progression.reward.given", "progression.reward.already-taken",
                "progression.reward.too-low"), EconomyServer.read(m_player));
        assertEquals(20, m_server.economy().wallet().balance(m_player).intValue());
        assertEquals(List.of("progression.level.name", "progression.level.money", "progression.level.taken"),
                EconomyServer.icon(m_player, 1));
    }

    @Test
    void thePagesFollowEachOther() throws CommandSyntaxException
    {
        m_server.levels().set(m_player, 100);
        m_server.economy().run(m_player, "level");
        assertEquals(List.of("progression.level.previous"), EconomyServer.icon(m_player, PREVIOUS));
        assertEquals(10, EconomyServer.countIcons(m_player, "progression.level.name") - 1);

        EconomyServer.click(m_player, PREVIOUS, ClickType.LEFT);
        EconomyServer.click(m_player, PREVIOUS, ClickType.LEFT);
        assertEquals(List.of("progression.level.next"), EconomyServer.icon(m_player, NEXT));
        assertEquals("progression.nation.current", EconomyServer.icon(m_player, NATION).getFirst());
    }

    @Test
    void theResourcePackHasTheDrawings() throws CommandSyntaxException
    {
        for (int level : new int[]{1, 60, 100})
        {
            m_server.levels().set(m_player, level);
            m_server.economy().run(m_player, "level");
            assertEquals(Set.of(), ResourcePack.missingFor(m_player));
        }
        m_server.economy().run(m_player, "quests");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));
        giveFinishedQuests();
        m_server.economy().run(m_player, "quests");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));
    }

    @Test
    void theBonusIsTakenWithAClick() throws CommandSyntaxException
    {
        m_server.economy().run(m_player, "quests");
        assertEquals("progression.quest.bonus-locked", EconomyServer.icon(m_player, BONUS).getLast());

        giveFinishedQuests();
        m_server.economy().run(m_player, "quests");
        EconomyServer.click(m_player, BONUS, ClickType.LEFT);

        assertEquals(List.of("progression.quest.bonus-given"), EconomyServer.read(m_player));
        assertEquals("progression.quest.bonus-taken", EconomyServer.icon(m_player, BONUS).getLast());
    }

    @Test
    void theRewardNamesTheTokensOnlyWhenThereAreSome() throws CommandSyntaxException
    {
        giveFinishedQuests();

        m_server.economy().run(m_player, "quests");

        assertTrue(EconomyServer.icon(m_player, FIRST_QUEST).contains("progression.quest.reward-money"));
        assertTrue(EconomyServer.icon(m_player, BONUS).contains("progression.quest.reward"));
    }

    @Test
    void theStaffGivesNewQuests() throws CommandSyntaxException
    {
        giveFinishedQuests();

        assertEquals(List.of("progression.quest.reset"), m_server.economy().run(m_admin, "quests reset Anna"));
        assertTrue(m_server.quests().of(m_player).quests().stream().noneMatch(QuestProgress::isFinished));
    }
}
