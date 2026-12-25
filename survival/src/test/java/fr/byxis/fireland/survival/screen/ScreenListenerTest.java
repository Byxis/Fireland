package fr.byxis.fireland.survival.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.survival.SurvivalServer;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ScreenListenerTest
{
    private static final String RINGING = "fireland:ear_ringing";

    private final List<String> m_shown = new ArrayList<>();
    private SurvivalServer m_server;
    private PlayerMock m_anna;
    private ScreenEffects m_effects;
    private ScreenListener m_listener;
    private boolean m_hasImages = true;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_anna = m_server.join("Anna");
        m_effects = new ScreenEffects((player, layer, image) ->
                m_shown.add(image.map(key -> key.value().replace("misc/", "")).orElse("nothing")), player -> m_hasImages,
                ScreenSettings.from(SurvivalServer.shippedFile("screen.yml")));
        m_listener = new ScreenListener(m_effects);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void hurt(DamageCause _cause, double _damage)
    {
        m_listener.onDamage(new EntityDamageEvent(m_anna, _cause, DamageSource.builder(DamageType.GENERIC).build(), _damage));
    }

    private void waitTicks(int _ticks)
    {
        for (int tick = 0; tick < _ticks; tick += (int) ScreenEffects.PERIOD_TICKS)
        {
            m_effects.run(List.of(m_anna));
        }
    }

    @ParameterizedTest
    @CsvSource({"5.9,", "6, blood_light_0", "9.9, blood_light_0", "10, blood_heavy_0"})
    void onlyABigWoundBleeds(double _damage, String _image)
    {
        hurt(DamageCause.PROJECTILE, _damage);

        assertEquals(_image == null ? List.of() : List.of(_image), m_shown);
    }

    @Test
    void theHitsOfOneSecondCountTogether()
    {
        for (int bullet = 0; bullet < 5; bullet++)
        {
            hurt(DamageCause.PROJECTILE, 2);
            waitTicks(4);
        }

        assertEquals(List.of("blood_light_0", "blood_heavy_0"), m_shown);
    }

    @Test
    void slowHitsDoNotBleed()
    {
        for (int hit = 0; hit < 5; hit++)
        {
            hurt(DamageCause.PROJECTILE, 5);
            waitTicks(20);
        }

        assertEquals(List.of(), m_shown);
    }

    @Test
    void aCloseExplosionBleedsAndRingsOnce()
    {
        hurt(DamageCause.ENTITY_EXPLOSION, 6);
        hurt(DamageCause.BLOCK_EXPLOSION, 6);

        assertEquals(List.of("blood_light_0", "flash_0", "blood_heavy_0"), m_shown);
        assertEquals(List.of(RINGING), m_anna.getHeardSounds().stream().map(heard -> heard.getSound()).toList());
    }

    @Test
    void aFarExplosionOnlyMakesAShortVeil()
    {
        hurt(DamageCause.ENTITY_EXPLOSION, 1);

        assertEquals(List.of("flash_3"), m_shown);
    }

    @Test
    void eachImageIsSentOnceThenTheScreenIsClear()
    {
        hurt(DamageCause.PROJECTILE, 6);

        waitTicks(100);

        assertEquals(List.of("blood_light_0", "blood_light_1", "blood_light_2", "blood_light_3", "nothing"), m_shown);
    }

    @Test
    void anotherWorldClearsTheScreenAtOnce()
    {
        hurt(DamageCause.PROJECTILE, 6);

        m_listener.onChangeWorld(new PlayerChangedWorldEvent(m_anna, m_anna.getWorld()));
        waitTicks(100);

        assertEquals(List.of("blood_light_0", "nothing"), m_shown);
    }

    @Test
    void aPlayerWithoutTheResourcePackSeesAndHearsNothing()
    {
        m_hasImages = false;

        hurt(DamageCause.ENTITY_EXPLOSION, 15);
        m_effects.breatheSpores(m_anna);

        assertEquals(List.of(), m_shown);
        assertEquals(List.of(), m_anna.getHeardSounds());
    }

    @Test
    void refusesALightEffectThatNeedsMoreDamageThanAHeavyOne()
    {
        assertThrows(IllegalArgumentException.class, () -> new ScreenSettings(10, 6, 1, 6));
        assertThrows(IllegalArgumentException.class, () -> new ScreenSettings(6, 10, 6, 1));
    }
}
