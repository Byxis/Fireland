package fr.byxis.fireland.survival.infection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InfectionsTest
{
    private SurvivalServer m_server;
    private PlayerMock m_anna;
    private PlayerMock m_boris;
    private InfectionTask m_task;
    private InfectionListener m_listener;
    private final List<String> m_spawned = new ArrayList<>();
    private final List<Double> m_screens = new ArrayList<>();

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_anna = m_server.join("Anna");
        m_boris = m_server.join("Boris");
        m_task = new InfectionTask(m_server.infections(), m_server.rules(), m_server.settings(), m_server.messages(),
                m_server::now, (player, intensity) -> m_screens.add(intensity));
        m_listener = new InfectionListener(m_server.infections(), m_server.settings(), new Zombies());
        m_server.get().getPluginManager().registerEvents(m_listener, MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void run()
    {
        m_task.run(List.of(m_anna, m_boris));
    }

    private void hit(Entity _attacker, PlayerMock _victim)
    {
        m_listener.onHit(new EntityDamageByEntityEvent(_attacker, _victim, DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.GENERIC).build(), 1));
    }

    private Entity zombie()
    {
        return m_anna.getWorld().spawnEntity(m_anna.getLocation(), EntityType.ZOMBIE);
    }

    private void onDeath(Consumer<PlayerDeathEvent> _check)
    {
        m_server.get().getPluginManager().assertEventFired(PlayerDeathEvent.class, event ->
        {
            _check.accept(event);
            return true;
        });
    }

    @Test
    void aHitOfACreatureInfectsWithoutArmor()
    {
        m_server.throwDice(0.32);

        hit(zombie(), m_anna);

        assertEquals(Optional.of(InfectionKind.PRIMARY), m_server.infectionOf(m_anna));
        assertTrue(m_anna.hasPotionEffect(PotionEffectType.INFESTED));
        assertInstanceOf(PlayerInfectedEvent.class, m_server.events().events().getFirst());
    }

    @Test
    void theArmorStopsTheSameHit()
    {
        m_server.throwDice(0.32);
        m_anna.getInventory().setChestplate(ItemStack.of(Material.IRON_CHESTPLATE));

        hit(zombie(), m_anna);

        assertEquals(Optional.empty(), m_server.infectionOf(m_anna));
    }

    @Test
    void bareHandsSpreadTheInfectionInBothDirections()
    {
        m_server.infections().infect(m_anna, InfectionKind.NECROPHAGIC);
        PlayerMock clara = m_server.join("Clara");

        hit(m_anna, m_boris);
        hit(clara, m_anna);

        assertEquals(Optional.of(InfectionKind.NECROPHAGIC), m_server.infectionOf(m_boris));
        assertEquals(Optional.of(InfectionKind.NECROPHAGIC), m_server.infectionOf(clara));
    }

    @Test
    void aWeaponDoesNotSpreadTheInfection()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_boris.getInventory().setItemInMainHand(ItemStack.of(Material.IRON_SWORD));

        hit(m_boris, m_anna);

        assertEquals(Optional.empty(), m_server.infectionOf(m_boris));
    }

    @Test
    void theStaffInCreativeCatchesNothing()
    {
        m_anna.setGameMode(GameMode.CREATIVE);

        hit(zombie(), m_anna);

        assertEquals(Optional.empty(), m_server.infectionOf(m_anna));
    }

    @Test
    void hurtsWithoutKillingBeforeTheEnd()
    {
        m_server.infections().infect(m_anna, InfectionKind.MYCELIAL);
        m_anna.setHealth(4);

        run();
        run();

        assertEquals(1, m_anna.getHealth());
        assertEquals(20, m_boris.getHealth());
        assertTrue(m_anna.hasPotionEffect(PotionEffectType.POISON));
        assertEquals(List.of(0.5, 0.5), m_screens);
    }

    @Test
    void warnsOnceEachMinute()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        SurvivalServer.read(m_anna);

        run();
        m_server.waitFor(Duration.ofSeconds(60));
        run();
        m_server.waitFor(Duration.ofSeconds(5));
        run();

        assertEquals(List.of("infection.warning.primary.1"), SurvivalServer.read(m_anna));
    }

    @Test
    void killsAtTheEndAndMakesACreatureAppear()
    {
        m_server.infections().infect(m_anna, InfectionKind.BRUTAL);
        m_server.waitFor(Duration.ofMinutes(2));

        run();

        assertTrue(m_anna.isDead());
        assertEquals(List.of("Malabar"), m_spawned);
        assertEquals(Optional.empty(), m_server.infectionOf(m_anna));
        onDeath(event -> assertEquals("death.fireland.infection",
                assertInstanceOf(TranslatableComponent.class, event.deathMessage()).key()));
    }

    @Test
    void theInfectionIsNotTheCauseOfAFall()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_anna.setLastDamageCause(new EntityDamageEvent(m_anna, DamageCause.FALL,
                DamageSource.builder(DamageType.FALL).build(), 1));

        assertFalse(m_server.infections().isKilling(m_anna));
        m_anna.setHealth(0);

        assertEquals(List.of("Infecte"), m_spawned);
        assertFalse(m_server.infections().isKilling(m_anna));
    }

    @Test
    void witheringIsTheInfection()
    {
        EntityDamageEvent withering = new EntityDamageEvent(m_anna, DamageCause.WITHER,
                DamageSource.builder(DamageType.WITHER).build(), 1);
        m_anna.setLastDamageCause(withering);

        assertFalse(m_server.infections().isKilling(m_anna));
        m_server.infections().infect(m_anna, InfectionKind.BRUTAL);

        assertTrue(m_server.infections().isKilling(m_anna));
    }

    @Test
    void aVaccineShowsTheTimeLeftUntilItsEnd()
    {
        m_server.infections().vaccinate(m_anna);
        assertEquals(10 * 60 * 20, m_anna.getPotionEffect(PotionEffectType.LUCK).getDuration());

        m_server.waitFor(Duration.ofMinutes(4));
        run();
        assertEquals(6 * 60 * 20, m_anna.getPotionEffect(PotionEffectType.LUCK).getDuration());

        m_server.waitFor(Duration.ofMinutes(6));
        run();
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.LUCK));
        assertFalse(m_boris.hasPotionEffect(PotionEffectType.LUCK));
    }

    @Test
    void theVaccinatedStateComesBackAfterARemoval()
    {
        m_server.infections().vaccinate(m_anna);
        m_anna.removePotionEffect(PotionEffectType.LUCK);

        run();

        assertTrue(m_anna.hasPotionEffect(PotionEffectType.LUCK));
    }

    @Test
    void aVaccineOnAnInfectedPlayerProtectsNothing()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);

        m_server.infections().vaccinate(m_anna);
        run();

        assertFalse(m_anna.hasPotionEffect(PotionEffectType.LUCK));
    }

    @Test
    void whoComesBackTooLateDoesNotDieAtOnce()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_server.waitFor(Duration.ofHours(1));

        m_listener.onJoin(new PlayerJoinEvent(m_anna, Component.empty()));
        run();
        assertFalse(m_anna.isDead());
        m_server.waitFor(Duration.ofMinutes(1));
        run();

        assertTrue(m_anna.isDead());
    }

    private final class Zombies implements Creatures
    {
        @Override
        public Optional<String> nameOf(Entity _entity)
        {
            return Optional.of("Infecte");
        }

        @Override
        public void spawn(String _name, Location _place)
        {
            m_spawned.add(_name);
        }
    }
}
