package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneEntrancesTest
{
    private static final String ENTER = "minecraft:gun.hud.enter_area";
    private static final String LEAVE = "minecraft:gun.hud.leaving_area";
    private static final int INSIDE = 40;
    private static final int OUTSIDE = 100;

    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_player;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_player = m_server.lead("Anna", "Loups");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void comingBackWithinAMinuteIsSilent()
    {
        visit();
        visit();

        assertEquals(List.of(ENTER, LEAVE), heard());
    }

    @Test
    void theZoneIsAnnouncedAgainAfterAMinute()
    {
        visit();
        m_server.play(Duration.ofSeconds(58));
        visit();

        assertEquals(List.of(ENTER, LEAVE, ENTER, LEAVE), heard());
    }

    @Test
    void eachPlayerHasTheirOwnMinute()
    {
        PlayerMock other = m_server.lead("Ben", "Ours");
        visit();
        m_server.move(other, INSIDE);
        m_server.play(Duration.ofSeconds(1));

        assertEquals(List.of(ENTER), heard(other));
    }

    private void visit()
    {
        m_server.move(m_player, INSIDE);
        m_server.play(Duration.ofSeconds(1));
        m_server.move(m_player, OUTSIDE);
        m_server.play(Duration.ofSeconds(1));
    }

    private List<String> heard()
    {
        return heard(m_player);
    }

    private static List<String> heard(PlayerMock _player)
    {
        return _player.getHeardSounds().stream().map(audible -> audible.getSound())
                .filter(sound -> sound.equals(ENTER) || sound.equals(LEAVE)).toList();
    }
}
