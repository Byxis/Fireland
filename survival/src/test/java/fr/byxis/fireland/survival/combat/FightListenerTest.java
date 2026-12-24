package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerQuitEvent.QuitReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FightListenerTest
{
    private static final Duration LENGTH = Duration.ofSeconds(30);
    private static final Fight ALLOWED = new Fight(false, false, 10, 10);

    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");
    private final Combats m_combats = new Combats(LENGTH, () -> m_now);
    private Fight m_fight = ALLOWED;
    private ServerMock m_server;
    private PlayerMock m_attacker;
    private PlayerMock m_victim;
    private CombatTask m_task;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_attacker = m_server.addPlayer("Anna");
        m_victim = m_server.addPlayer("Ben");
        m_attacker.setGameMode(GameMode.SURVIVAL);
        m_victim.setGameMode(GameMode.SURVIVAL);
        Messages messages = TestMessages.create();
        CombatBars bars = new CombatBars(messages, LENGTH);
        m_task = new CombatTask(m_combats, bars, messages);
        m_server.getPluginManager().registerEvents(new FightListener(m_combats, new FightReferee(new FightRules(10),
                (attacker, victim) -> m_fight, new RefusalNotices(messages, () -> m_now)), bars, messages,
                m_events), MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private boolean hit(Entity _direct, Entity _author, PlayerMock _victim)
    {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(_direct, _victim, DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK).withDirectEntity(_direct).withCausingEntity(_author).build(), 1);
        m_server.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    private boolean hit()
    {
        return hit(m_attacker, m_attacker, m_victim);
    }

    private void quit(PlayerMock _player, QuitReason _reason)
    {
        m_server.getPluginManager().callEvent(new PlayerQuitEvent(_player, Component.empty(), _reason));
    }

    private boolean isFighting(PlayerMock _player)
    {
        return m_combats.isFighting(_player.getUniqueId());
    }

    private static List<String> messages(PlayerMock _player)
    {
        List<String> texts = new ArrayList<>();
        for (Component text = _player.nextComponentMessage(); text != null; text = _player.nextComponentMessage())
        {
            texts.add(PlainTextComponentSerializer.plainText().serialize(text).replace("prefix", ""));
        }
        return texts;
    }

    @Test
    void aHitPutsBothPlayersInCombat()
    {
        assertTrue(hit());

        assertTrue(isFighting(m_attacker));
        assertTrue(isFighting(m_victim));
        assertEquals(List.of("combat.started"), messages(m_attacker));
        assertEquals(List.of("combat.started"), messages(m_victim));
        assertEquals(List.of(m_attacker, m_victim), m_events.events().stream()
                .map(event -> ((CombatStartedEvent) event).getPlayer()).toList());
    }

    @Test
    void aSecondHitSaysNothing()
    {
        hit();
        messages(m_victim);

        hit();

        assertEquals(List.of(), messages(m_victim));
        assertEquals(2, m_events.events().size());
    }

    @ParameterizedTest
    @EnumSource(value = EntityType.class, names = {"ARROW", "TNT"})
    void whatAPlayerSentCountsAsTheirHit(EntityType _type)
    {
        assertTrue(hit(m_attacker.getWorld().spawnEntity(m_attacker.getLocation(), _type), m_attacker, m_victim));

        assertTrue(isFighting(m_attacker));
        assertTrue(isFighting(m_victim));
    }

    @ParameterizedTest
    @EnumSource(value = EntityType.class, names = {"ARROW", "TNT"})
    void whatAPlayerSentIsRefusedLikeTheirHit(EntityType _type)
    {
        m_fight = new Fight(false, true, 10, 10);

        assertFalse(hit(m_attacker.getWorld().spawnEntity(m_attacker.getLocation(), _type), m_attacker, m_victim));

        assertFalse(isFighting(m_attacker));
        assertFalse(isFighting(m_victim));
    }

    @Test
    void aMonsterPutsNobodyInCombat()
    {
        Entity zombie = m_victim.getWorld().spawnEntity(m_victim.getLocation(), EntityType.ZOMBIE);

        assertTrue(hit(zombie, zombie, m_victim));

        assertFalse(isFighting(m_victim));
    }

    @Test
    void aPlayerMayHurtThemselves()
    {
        m_fight = new Fight(true, true, 1, 1);

        assertTrue(hit(m_victim, m_victim, m_victim));

        assertFalse(isFighting(m_victim));
    }

    @Test
    void anAttackerInCreativeModeIsNotInCombat()
    {
        m_attacker.setGameMode(GameMode.CREATIVE);

        hit();

        assertFalse(isFighting(m_attacker));
        assertTrue(isFighting(m_victim));
    }

    @Test
    void theReasonIsToldOnceInAWhile()
    {
        m_fight = new Fight(false, false, 10, 9);

        assertFalse(hit());
        hit();
        assertEquals(List.of("combat.victim-level"), messages(m_attacker));

        m_now = m_now.plus(RefusalNotices.SILENCE);
        hit();
        assertEquals(List.of("combat.victim-level"), messages(m_attacker));
        assertEquals(List.of(), messages(m_victim));
    }

    @Test
    void anotherReasonIsToldAtOnce()
    {
        m_fight = new Fight(false, false, 10, 9);
        hit();
        m_fight = new Fight(false, false, 9, 10);
        hit();

        assertEquals(List.of("combat.victim-level", "combat.attacker-level"), messages(m_attacker));
    }

    @Test
    void anAllyIsProtectedInSilence()
    {
        m_fight = new Fight(false, true, 10, 10);

        assertFalse(hit());

        assertEquals(List.of(), messages(m_attacker));
    }

    @Test
    void aDeathEndsTheCombat()
    {
        hit();

        m_victim.setHealth(0);

        assertFalse(isFighting(m_victim));
        assertTrue(isFighting(m_attacker));
    }

    @ParameterizedTest
    @EnumSource(value = QuitReason.class, names = "KICKED", mode = EnumSource.Mode.EXCLUDE)
    void leavingDuringACombatKills(QuitReason _reason)
    {
        hit();
        messages(m_attacker);

        quit(m_victim, _reason);

        assertTrue(m_victim.isDead());
        assertFalse(isFighting(m_victim));
        assertTrue(messages(m_attacker).contains("combat.fled"));
    }

    @Test
    void theLastAttackerKillsWhoLeavesLongAfterTheHit()
    {
        hit();
        m_victim.setKiller(null);
        m_now = m_now.plusSeconds(20);

        quit(m_victim, QuitReason.DISCONNECTED);

        assertTrue(m_victim.isDead());
        assertEquals(m_attacker, m_victim.getKiller());
    }

    @Test
    void nobodyKillsWhoLeavesAfterTheAttacker()
    {
        hit();
        m_victim.setKiller(null);
        m_attacker.disconnect();

        quit(m_victim, QuitReason.DISCONNECTED);

        assertTrue(m_victim.isDead());
        assertNull(m_victim.getKiller());
    }

    @Test
    void anAttackerWhoLeavesUntouchedHasNoKiller()
    {
        hit();

        quit(m_attacker, QuitReason.DISCONNECTED);

        assertTrue(m_attacker.isDead());
        assertNull(m_attacker.getKiller());
    }

    @Test
    void aKickDoesNotKillButTheCombatGoesOn()
    {
        hit();

        quit(m_victim, QuitReason.KICKED);

        assertFalse(m_victim.isDead());
        assertTrue(isFighting(m_victim));
    }

    @Test
    void leavingAfterTheCombatDoesNotKill()
    {
        hit();
        m_now = m_now.plus(LENGTH);

        quit(m_victim, QuitReason.DISCONNECTED);

        assertFalse(m_victim.isDead());
    }

    @Test
    void theBarFollowsTheCombat()
    {
        hit();
        assertEquals(1, m_victim.getBossBars().size());
        assertEquals(1, m_victim.getBossBars().iterator().next().progress());

        m_now = m_now.plusSeconds(15);
        m_task.run(m_server.getOnlinePlayers());
        assertEquals(1, m_victim.getBossBars().size());
        assertEquals(0.5f, m_victim.getBossBars().iterator().next().progress());

        messages(m_victim);
        m_now = m_now.plusSeconds(15);
        m_task.run(m_server.getOnlinePlayers());
        assertEquals(0, m_victim.getBossBars().size());
        assertEquals(List.of("combat.ended"), messages(m_victim));
    }
}
