package fr.byxis.fireland.analytics.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.PhatLoots;
import com.codisimus.plugins.phatloots.events.PlayerLootEvent;
import com.codisimus.plugins.phatloots.loot.LootBundle;
import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.FactTotals;
import fr.byxis.fireland.analytics.fact.Facts;
import fr.byxis.fireland.analytics.fact.ItemNames;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class ListenersTest
{
    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final PlayerFacts m_playerFacts =
            new PlayerFacts(m_recorder, Clock.fixed(Facts.NOW, ZoneOffset.UTC), "6.0");
    private final ItemNames m_items = new ItemNames(
            item -> item.getType() == Material.IRON_HOE ? Optional.of("ak47") : Optional.empty());
    private final DeathListener m_deaths = new DeathListener(m_playerFacts, m_items);
    private ServerMock m_server;
    private WorldMock m_world;
    private PlayerMock m_victim;
    private PlayerMock m_other;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
        m_victim = m_server.addPlayer("Victim");
        m_other = m_server.addPlayer("Other");
        m_victim.teleport(new Location(m_world, 10.9, 64, -20.5));
        m_other.teleport(new Location(m_world, 50, 70, 50));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void die(DamageSource _source)
    {
        m_deaths.onPlayerDeath(new PlayerDeathEvent(m_victim, _source, List.of(), 0, Component.empty(), true));
        m_recorder.flush();
    }

    private static DamageSource attack(DamageType _type, Entity _attacker)
    {
        return DamageSource.builder(_type).withCausingEntity(_attacker).withDirectEntity(_attacker).build();
    }

    private List<String> recorded()
    {
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject()).toList();
    }

    private List<String> recordedAmounts()
    {
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).sorted().toList();
    }

    @Test
    void recordsWhereAndWhenAPlayerDied()
    {
        die(DamageSource.builder(DamageType.FALL).build());

        assertEquals(List.of("DEATH fall"), recorded());
        Fact death = m_facts.getFirst();
        assertEquals(m_victim.getUniqueId(), death.player());
        assertEquals(new FactPosition("world", 10, 64, -21), death.position());
        assertEquals(Facts.NOW, death.occurredAt());
        assertEquals("6.0", death.serverVersion());
    }

    @Test
    void namesTheCreatureThatKilledThePlayer()
    {
        die(attack(DamageType.MOB_ATTACK, m_world.spawnEntity(m_victim.getLocation(), EntityType.ZOMBIE)));

        assertEquals(List.of("DEATH zombie"), recorded());
    }

    @Test
    void recordsAKillAtThePlaceOfTheKiller()
    {
        m_victim.setKiller(m_other);

        die(DamageSource.builder(DamageType.FALL).build());

        assertEquals(List.of("DEATH player", "KILL hand"), recorded());
        assertEquals(m_other.getUniqueId(), m_facts.getLast().player());
        assertEquals(50, m_facts.getLast().position().x());
    }

    @Test
    void recordsNoKillWhenPlayersKillThemselves()
    {
        m_victim.setKiller(m_victim);

        die(attack(DamageType.PLAYER_EXPLOSION, m_victim));

        assertEquals(List.of("DEATH player_explosion"), recorded());
    }

    @Test
    void recordsTheMinutesOfASession()
    {
        long login = m_other.getLastLogin();
        SessionListener sessions = new SessionListener(m_playerFacts,
                Clock.fixed(Instant.ofEpochMilli(login + 90_000), ZoneOffset.UTC));

        sessions.onQuit(new PlayerQuitEvent(m_other, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        m_recorder.flush();

        assertEquals(List.of("SESSION " + m_other.locale().toLanguageTag()), recorded());
        assertEquals(new BigDecimal("1.50"), m_facts.getFirst().amount());
        assertEquals(50, m_facts.getFirst().position().x());
    }

    @Test
    void recordsAnyPhatLootByItsName()
    {
        PhatLoots.plugin = (PhatLoots) m_server.getPluginManager().loadPlugin(PhatLoots.class, new Object[0]);

        new LootListener(m_playerFacts, m_items).onLootTaken(new PlayerLootEvent(m_other, new PhatLoot("Garbage"), null,
                new LootBundle(List.of(ItemStack.of(Material.IRON_HOE), ItemStack.of(Material.BREAD, 3)))));
        m_recorder.flush();

        assertEquals(List.of("LOOT_TAKEN Garbage", "LOOT_ITEM ak47", "LOOT_ITEM bread"), recorded());
        assertEquals(new BigDecimal(3), m_facts.getLast().amount());
        assertEquals(m_other.getUniqueId(), m_facts.getFirst().player());
    }

    @Test
    void namesTheWeaponOfAKill()
    {
        m_victim.setKiller(m_other);
        m_other.getInventory().setItemInMainHand(ItemStack.of(Material.IRON_HOE));

        die(DamageSource.builder(DamageType.FALL).build());

        assertEquals(List.of("DEATH player", "KILL ak47"), recorded());
    }

    @Test
    void recordsAFirstJoin()
    {
        SessionListener sessions = new SessionListener(m_playerFacts, Clock.systemUTC());

        sessions.onJoin(new PlayerJoinEvent(m_server.addPlayer("Newcomer"), Component.empty()));

        assertEquals(List.of("FIRST_JOIN null"), recorded());
    }

    @Test
    void recordsWhatPlayersEat()
    {
        new ConsumptionListener(m_playerFacts, m_items).onConsume(
                new PlayerItemConsumeEvent(m_other, ItemStack.of(Material.COOKED_BEEF), EquipmentSlot.HAND));

        assertEquals(List.of("ITEM_CONSUMED cooked_beef"), recorded());
    }

    @Test
    void addsUpTheHitsOfEachWeapon()
    {
        FactTotals totals = new FactTotals(m_playerFacts);
        CombatListener combat = new CombatListener(totals, m_items);

        combat.hit(m_other, "ak47", 4.5, true);
        combat.hit(m_other, "ak47", 3, false);
        totals.record();

        assertEquals(List.of("WEAPON_DAMAGE ak47 7.50", "WEAPON_HEADSHOT ak47 1", "WEAPON_HIT ak47 2"), recordedAmounts());
    }

    @Test
    void recordsThePlaceOfThePlayersWhoPlay()
    {
        m_victim.setGameMode(GameMode.SPECTATOR);

        new Samplers(m_playerFacts, () -> 20).recordPresence(m_server.getOnlinePlayers());

        assertEquals(List.of("PRESENCE null"), recorded());
        assertEquals(m_other.getUniqueId(), m_facts.getFirst().player());
    }

    @Test
    void recordsThePlayersAndTheTicksOfTheServer()
    {
        new Samplers(m_playerFacts, () -> 19.876).recordServer(m_server.getOnlinePlayers(), m_world.getSpawnLocation());

        assertEquals(List.of("SERVER_PLAYERS null 2", "SERVER_TPS null 19.88"), recordedAmounts());
        assertEquals(PlayerFacts.SERVER, m_facts.getFirst().player());
    }
}
