package fr.byxis.fireland.notebook.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestName;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Signals;
import fr.byxis.fireland.nest.expedition.ExpeditionStartedEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionWonEvent;
import fr.byxis.fireland.nest.reward.GivenReward;
import fr.byxis.fireland.notebook.NotebookServer;
import fr.byxis.fireland.notebook.ReaderPlayer;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.world.note.NoteReadEvent;
import io.papermc.paper.math.Position;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRecipeBookSettingsChangeEvent;
import org.bukkit.event.player.PlayerRecipeBookSettingsChangeEvent.RecipeBookType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ListenersTest
{
    private final List<String> m_closed = new ArrayList<>();
    @TempDir
    private Path m_folder;
    private NotebookServer m_server;
    private ReaderPlayer m_player;

    @BeforeEach
    void setUp() throws SQLException, IOException
    {
        m_server = new NotebookServer(m_folder);
        m_player = m_server.player();
        m_server.register(new FactListener(m_server.notebooks()));
        m_server.register(new RecipeButtonListener(m_server.plugin(), player -> m_closed.add(player.getName()),
                m_server.opener()::open));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private boolean knows(Fact.Kind _kind, String _name)
    {
        return m_server.notebooks().progressOf(m_player).knows(new Fact(_kind, _name));
    }

    private void click(RecipeBookType _panel, boolean _isOpen)
    {
        m_server.get().getPluginManager().callEvent(
                new PlayerRecipeBookSettingsChangeEvent(m_player, _panel, _isOpen, false));
        m_server.get().getScheduler().performOneTick();
    }

    @Test
    void keepsANote()
    {
        new NoteReadEvent(m_player, "plant-1").callEvent();

        assertTrue(knows(Fact.Kind.NOTE, "plant-1"));
    }

    @Test
    void keepsAnEffect()
    {
        m_player.addPotionEffect(new PotionEffect(PotionEffectType.INFESTED, 20, 0));

        assertTrue(knows(Fact.Kind.EFFECT, "infested"));
    }

    @Test
    void keepsADeedThatAGuideWaitsFor()
    {
        new PlayerDeedEvent(m_player, Deed.FIRED_SILENCED_SHOT).callEvent();

        assertFalse(knows(Fact.Kind.DEED, "fired-silenced-shot"));

        new PlayerDeedEvent(m_player, Deed.USED_ANTIDOTE).callEvent();

        assertTrue(knows(Fact.Kind.DEED, "used-antidote"));
    }

    @Test
    void keepsAWonNestByItsIdentifier()
    {
        new ExpeditionWonEvent(nest(), Difficulty.ESCAPE, Set.of(m_player.getUniqueId()), Duration.ofMinutes(20),
                Map.of(m_player.getUniqueId(), new GivenReward(18, 500, null, null))).callEvent();

        assertTrue(knows(Fact.Kind.NEST, "centrale"));
        assertFalse(knows(Fact.Kind.NEST_STARTED, "centrale"));
    }

    @Test
    void keepsANestAtTheStartOfTheExpedition()
    {
        new ExpeditionStartedEvent(nest(), Difficulty.ESCAPE, Set.of(m_player.getUniqueId())).callEvent();

        assertTrue(knows(Fact.Kind.NEST_STARTED, "centrale"));
        assertFalse(knows(Fact.Kind.NEST, "centrale"));
    }

    @Test
    void theButtonOpensTheNotebookInPlaceOfTheRecipes()
    {
        click(RecipeBookType.CRAFTING, true);

        assertEquals(List.of("Anna"), m_closed);
        assertEquals(1, m_player.books().size());
    }

    @Test
    void theButtonAlsoWorksWhenTheGameBelievesThatItCloses()
    {
        click(RecipeBookType.CRAFTING, false);

        assertEquals(1, m_player.books().size());
    }

    @Test
    void theOtherPanelsAreLeftAlone()
    {
        click(RecipeBookType.FURNACE, true);

        assertTrue(m_closed.isEmpty());
        assertTrue(m_player.books().isEmpty());
    }

    @Test
    void closesThePanelLeftOpenDuringTheLastVisit()
    {
        m_server.get().getPluginManager().callEvent(new PlayerJoinEvent(m_player, Component.empty()));

        assertEquals(List.of("Anna"), m_closed);
    }

    private static Nest nest()
    {
        return new Nest("centrale", new NestName("Centrale", "Power plant"), Material.STONE, 6, true,
                null, List.of(), new NestReward(18, 500, null, null), null,
                Position.fine(0, 0, 0), new Entrance("world", Position.fine(0, 0, 0)),
                new Signals(Position.block(0, 0, 0), Position.block(0, 0, 0), null, List.of()), Map.of());
    }
}
