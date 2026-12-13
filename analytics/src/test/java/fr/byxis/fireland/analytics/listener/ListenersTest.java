package fr.byxis.fireland.analytics.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.PhatLoots;
import com.codisimus.plugins.phatloots.events.PlayerLootEvent;
import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.Facts;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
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
    private final DeathListener m_deaths = new DeathListener(m_playerFacts);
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
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject()).toList();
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

        assertEquals(List.of("DEATH player", "KILL null"), recorded());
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

        assertEquals(List.of("SESSION null"), recorded());
        assertEquals(new BigDecimal("1.50"), m_facts.getFirst().amount());
        assertEquals(50, m_facts.getFirst().position().x());
    }

    @Test
    void recordsAnyPhatLootByItsName()
    {
        PhatLoots.plugin = (PhatLoots) m_server.getPluginManager().loadPlugin(PhatLoots.class, new Object[0]);

        new LootListener(m_playerFacts).onLootTaken(new PlayerLootEvent(m_other, new PhatLoot("Garbage"), null, null));
        m_recorder.flush();

        assertEquals(List.of("LOOT_TAKEN Garbage"), recorded());
        assertEquals(m_other.getUniqueId(), m_facts.getFirst().player());
    }
}
