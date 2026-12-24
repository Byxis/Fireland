package fr.byxis.fireland.economy.booster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codisimus.plugins.phatloots.events.PreMobDropLootEvent;
import com.codisimus.plugins.phatloots.events.PrePlayerLootEvent;
import fr.byxis.fireland.economy.EconomyServer;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BoosterEffectsTest
{
    private final Deque<Integer> m_dice = new ArrayDeque<>();
    private EconomyServer m_server;
    private PlayerMock m_player;
    private Boosters m_boosters;
    private CreatureMoneyListener m_creatures;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_server.get().addSimpleWorld("world");
        m_player = m_server.join("Anna");
        m_boosters = new Boosters(new BoosterRepository(m_server.database().get()), m_server.background(),
                m_server.tokens(), m_server.events(), Clock.systemUTC(), EconomyServer.logger());
        RandomGenerator random = new RandomGenerator()
        {
            @Override
            public long nextLong()
            {
                throw new UnsupportedOperationException();
            }

            @Override
            public int nextInt(int _bound)
            {
                return m_dice.remove();
            }
        };
        m_creatures = new CreatureMoneyListener(m_boosters, m_server.wallet(), m_server.messages(), random);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void start(int _level)
    {
        m_boosters.add(m_player.getUniqueId(), new BoosterLevel(_level), 1, null, booster ->
        {
        }, () ->
        {
        });
    }

    private void kill(LivingEntity _victim)
    {
        _victim.setKiller(m_player);
        m_creatures.onDeath(new EntityDeathEvent(_victim, DamageSource.builder(DamageType.GENERIC).build(), List.of()));
    }

    private LivingEntity zombie()
    {
        return spawn(EntityType.ZOMBIE);
    }

    private LivingEntity spawn(EntityType _type)
    {
        return (LivingEntity) m_player.getWorld().spawnEntity(m_player.getLocation(), _type);
    }

    @Test
    void givesMoneyForSomeMonstersDuringABooster()
    {
        kill(zombie());
        start(3);
        m_dice.addAll(List.of(1, 0, 2, 5, 0, 0));
        kill(zombie());
        kill(zombie());
        kill(zombie());
        kill(zombie());
        kill(m_server.join("Ben"));

        assertEquals(List.of("3 BOOSTER", "1 BOOSTER"), m_server.wallet().changes());
        assertEquals(List.of("booster.creature", "booster.creature"), EconomyServer.read(m_player));
    }

    @Test
    void givesNothingForAPeacefulCreature()
    {
        start(3);
        m_dice.addAll(List.of(0, 2));
        kill(spawn(EntityType.COW));

        assertEquals(List.of(), m_server.wallet().changes());
        assertEquals(List.of(), EconomyServer.read(m_player));
    }

    @Test
    void addsTheBonusOfTheLevelToTheLoots()
    {
        LootBonusListener listener = new LootBonusListener(m_boosters, List.of(1.0, 2.0, 3.0));
        PrePlayerLootEvent chest = new PrePlayerLootEvent(m_player, null, null, 4);
        listener.onChest(chest);
        assertEquals(4, chest.getLootingBonus());

        start(2);
        listener.onChest(chest);
        assertEquals(6, chest.getLootingBonus());
        PreMobDropLootEvent creature = new PreMobDropLootEvent(zombie(), m_player, 0);
        listener.onCreature(creature);
        assertEquals(2, creature.getLootingBonus());
    }

    @Test
    void refusesWrongSettings()
    {
        assertThrows(IllegalArgumentException.class, () -> new LootBonusListener(m_boosters, List.of(1.0)));
        assertThrows(IllegalArgumentException.class, () -> new LootBonusListener(m_boosters, List.of(1.0, 2.0, -1.0)));
        assertThrows(IllegalArgumentException.class, () -> new BoosterLevel(4));
    }
}
