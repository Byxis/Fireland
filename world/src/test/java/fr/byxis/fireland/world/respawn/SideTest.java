package fr.byxis.fireland.world.respawn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SideTest
{
    @ParameterizedTest
    @CsvSource({"STATE, STATE, true", "STATE, NEUTRAL, true", "STATE, OUTCASTS, false", "OUTCASTS, OUTCASTS, true",
        "OUTCASTS, NEUTRAL, true", "OUTCASTS, STATE, false", "NEUTRAL, STATE, true", "NEUTRAL, OUTCASTS, true",
        "NEUTRAL, NEUTRAL, true"})
    void onlyTheZoneOfTheEnemyIsRefused(Side _player, Side _zone, boolean _expected)
    {
        assertEquals(_expected, _player.canEnter(_zone));
    }
}
