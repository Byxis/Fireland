package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneTaskTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;
    private PlayerMock m_bear;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
        m_bear = m_server.lead("Ben", "Ours");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void fiveMinutesInTheCircleCaptureTheZone()
    {
        m_server.move(m_wolf, 3);
        m_server.play(Duration.ofMinutes(5).minusSeconds(1));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
        m_server.play(Duration.ofSeconds(1));
        Ownership ownership = m_server.zones().ownerOf(ZoneServer.HARBOR).orElseThrow();
        assertEquals(m_server.factions().factionOf(m_wolf).id(), ownership.faction());
        assertEquals(Set.of(m_wolf.getUniqueId()), ownership.participants());
        assertEquals(List.of(m_wolf), m_server.rewarded());
    }

    @Test
    void onlyTheFightersOfAFactionWithThePerkCount()
    {
        PlayerMock stranger = m_server.join("Carl");
        PlayerMock beginner = m_server.join("Dora");
        m_server.factions().memberships().add(beginner.getUniqueId(), m_server.factions().factionOf(m_wolf));
        m_server.factions().setLevel(beginner, 9);
        m_wolf.setGameMode(GameMode.SPECTATOR);
        m_bear.setHealth(0);
        List.of(m_wolf, m_bear, stranger, beginner).forEach(player -> m_server.move(player, 1));
        m_server.play(Duration.ofMinutes(6));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
        assertTrue(EconomyServer.read(beginner).contains("zone.level.too-low"));
    }

    @Test
    void theZoneIsProtectedForAnHourThenTheOwnerHasTheAdvantage()
    {
        m_server.own(m_wolf);
        m_server.move(m_bear, 0);
        m_server.play(Duration.ofMinutes(59));
        assertEquals(m_server.factions().factionOf(m_wolf).id(), owner());
        assertEquals(Map.of(), m_server.bars().textsOf(m_bear));
        m_server.play(Duration.ofMinutes(1).plusSeconds(270 / 2 + 298));
        assertEquals(m_server.factions().factionOf(m_wolf).id(), owner());
        m_server.play(Duration.ofSeconds(1));
        assertEquals(m_server.factions().factionOf(m_bear).id(), owner());
    }

    @Test
    void aCaptureGoesOnAfterTheClosingButNoneStarts()
    {
        m_server.factions().wait(Duration.ofMinutes(87));
        m_server.move(m_wolf, 2);
        m_server.play(Duration.ofMinutes(5));
        assertEquals(m_server.factions().factionOf(m_wolf).id(), owner());

        m_server.play(Duration.ofSeconds(1));
        m_server.zones().free(ZoneServer.HARBOR, m_server.now());
        m_server.play(Duration.ofMinutes(6));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
    }

    @Test
    void thePlayersAroundTheZoneSeeItsPoints()
    {
        m_server.move(m_wolf, 40);
        m_server.play(Duration.ofSeconds(1));
        assertEquals("zone.bar.available", bar(m_wolf));
        m_server.move(m_wolf, 0);
        m_server.play(Duration.ofSeconds(2));
        assertEquals("zone.bar.points", bar(m_wolf));
        assertEquals(Map.of(), m_server.bars().textsOf(m_bear));
        m_server.move(m_wolf, 100);
        m_server.play(Duration.ofSeconds(1));
        assertEquals(Map.of(), m_server.bars().textsOf(m_wolf));
    }

    @Test
    void everyoneLearnsThatACaptureBeganAndTheNearOnesThatItFails()
    {
        m_server.move(m_wolf, 0);
        m_server.play(Duration.ofSeconds(20));
        assertEquals(List.of("zone.attacked"), news(m_bear));
        assertEquals(List.of("zone.attacked"), news(m_wolf));
        m_server.move(m_wolf, 20);
        m_server.play(Duration.ofSeconds(5));
        assertEquals(List.of("zone.losing"), news(m_wolf));
        assertEquals(List.of(), news(m_bear));
    }

    @Test
    void theNearOnesHearTheZoneOfAnotherFactionBeingUncaptured()
    {
        m_server.own(m_wolf);
        m_server.play(Duration.ofHours(1));
        m_server.move(m_bear, 0);
        m_server.play(Duration.ofSeconds(1));
        m_bear.clearSounds();
        m_server.play(Duration.ofSeconds(1));

        m_bear.assertSoundHeard(Sound.sound(Key.key("block.note_block.bass"), Sound.Source.AMBIENT, 1, 1));
        assertEquals(List.of(), m_wolf.getHeardSounds());
    }

    @Test
    void aDeletedZoneDisappears()
    {
        m_server.move(m_wolf, 0);
        m_server.play(Duration.ofSeconds(2));
        m_server.file().remove(ZoneServer.HARBOR);
        m_server.play(Duration.ofSeconds(1));
        assertEquals(Map.of(), m_server.bars().textsOf(m_wolf));
    }

    private int owner()
    {
        return m_server.zones().ownerOf(ZoneServer.HARBOR).orElseThrow().faction();
    }

    private String bar(PlayerMock _player)
    {
        return PlainTextComponentSerializer.plainText().serialize(m_server.bars().textsOf(_player).get(ZoneServer.HARBOR));
    }

    private static List<String> news(PlayerMock _player)
    {
        return EconomyServer.read(_player).stream().filter(text -> text.startsWith("zone")).toList();
    }
}
