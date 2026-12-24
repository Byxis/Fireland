package fr.byxis.fireland.survival.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ScreenViewTest
{
    private ScreenView m_view;

    @BeforeEach
    void setUp()
    {
        m_view = new ScreenView();
    }

    private static Stream<Key> images()
    {
        return Stream.concat(ScreenView.smokeImages().stream(),
                Arrays.stream(ScreenAnimation.values()).flatMap(animation -> animation.images().stream()));
    }

    private void assertShows(ScreenLayer _layer, String _image, long _now)
    {
        assertEquals(Optional.ofNullable(_image).map(ScreenAnimation::image), m_view.imageOf(_layer, _now));
    }

    @ParameterizedTest
    @MethodSource("images")
    void everyImageIsInTheResourcePack(Key _image)
    {
        assertTrue(Files.exists(Path.of("..", "resource-pack", "assets", _image.namespace(), "textures",
                _image.value() + ".png")));
    }

    @ParameterizedTest
    @CsvSource({"0, blood_heavy_0", "15, blood_heavy_0", "16, blood_heavy_1", "63, blood_heavy_3", "64,"})
    void theBloodFades(long _age, String _image)
    {
        m_view.wound(true, 100);

        assertShows(ScreenLayer.BACK, _image, 100 + _age);
    }

    @Test
    void aLightWoundDoesNotHideAHeavyOne()
    {
        m_view.wound(true, 0);
        m_view.wound(false, 20);
        assertShows(ScreenLayer.BACK, "blood_heavy_1", 20);

        m_view.wound(false, 64);
        assertShows(ScreenLayer.BACK, "blood_light_0", 64);

        m_view.wound(true, 70);
        assertShows(ScreenLayer.BACK, "blood_heavy_0", 70);
    }

    @Test
    void severalExplosionsMakeOneVeil()
    {
        assertTrue(m_view.shock(false, 0));
        assertShows(ScreenLayer.FRONT, "flash_3", 0);
        assertFalse(m_view.shock(true, 79));
        assertShows(ScreenLayer.FRONT, null, 79);

        assertTrue(m_view.shock(true, 80));
        assertShows(ScreenLayer.FRONT, "flash_0", 80);
    }

    @Test
    void theSmokeMovesWhileThePlayerBreathesAndFadesAfter()
    {
        m_view.breatheSpores(0);
        assertShows(ScreenLayer.BACK, "spores_0", 0);
        m_view.breatheSpores(20);
        assertShows(ScreenLayer.BACK, "spores_3", 20);
        assertShows(ScreenLayer.BACK, "spores_4", 24);
        assertShows(ScreenLayer.BACK, "spores_1", 32);

        assertShows(ScreenLayer.BACK, "spores_0", 40);
        assertShows(ScreenLayer.BACK, null, 50);
    }

    @Test
    void theBloodHidesTheSmoke()
    {
        m_view.breatheSpores(0);
        m_view.wound(false, 0);

        assertShows(ScreenLayer.BACK, "blood_light_0", 0);
    }

    @Test
    void isOverWhenAnotherExplosionCanShake()
    {
        m_view.shock(false, 0);

        assertFalse(m_view.isOver(79));
        assertTrue(m_view.isOver(80));
    }
}
