package fr.byxis.fireland.notebook;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.notebook.page.PageChange;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/**
 * The notebooks of the connected players. Use it on the main thread.
 */
public class Notebooks
{
    private final SessionStore<Progress> m_players;
    private final Pages m_pages;
    private final NotebookAnnouncer m_announcer;

    /**
     * Create the service.
     *
     * @param _players   what each player did
     * @param _pages     the pages
     * @param _announcer tells the players what is new
     */
    public Notebooks(SessionStore<Progress> _players, Pages _pages, NotebookAnnouncer _announcer)
    {
        this.m_players = _players;
        this.m_pages = _pages;
        this.m_announcer = _announcer;
    }

    /**
     * Keep a creature for the player who killed it.
     *
     * @param _player   the killer
     * @param _creature the name in MythicMobs
     */
    public void recordKill(Player _player, String _creature)
    {
        m_pages.killFact(_creature).ifPresent(fact -> record(_player, fact));
    }

    /**
     * Keep a won nest, and its boss, for a member of the group.
     *
     * @param _player the member
     * @param _nest   the name of the file of the nest
     */
    public void recordVictory(Player _player, String _nest)
    {
        m_pages.victoryFacts(_nest).forEach(fact -> record(_player, fact));
    }

    /**
     * Keep a fact, and tell the player what it writes in the notebook. Nothing is kept in creative and spectator mode.
     *
     * @param _player the player
     * @param _fact   what happened
     */
    public void record(Player _player, Fact _fact)
    {
        UUID id = _player.getUniqueId();
        if (_player.getGameMode() == GameMode.CREATIVE || _player.getGameMode() == GameMode.SPECTATOR
                || !m_pages.isUseful(_fact))
        {
            return;
        }
        m_players.find(id).filter(before -> !before.with(_fact).equals(before)).ifPresent(before ->
        {
            Progress after = m_players.update(id, progress -> progress.with(_fact));
            List<PageChange> changes = m_pages.changes(before, after);
            if (!changes.isEmpty())
            {
                m_players.update(id, progress -> progress.withNews(changes.stream().map(change -> change.page().name()).toList()));
                m_announcer.announce(_player, changes);
            }
            else if (_fact.kind() == Fact.Kind.NOTE)
            {
                m_announcer.announcePaper(_player);
            }
        });
    }

    /**
     * Forget what was new for a player, who has just seen it.
     *
     * @param _player the player
     */
    public void markSeen(Player _player)
    {
        UUID id = _player.getUniqueId();
        m_players.find(id).filter(progress -> !progress.news().isEmpty())
                .ifPresent(progress -> m_players.update(id, Progress::withoutNews));
    }

    /**
     * Get what a player did.
     *
     * @param _player the player
     * @return the progress, or the one of a new player if it is not loaded
     */
    public Progress progressOf(Player _player)
    {
        return m_players.find(_player.getUniqueId()).orElse(Progress.START);
    }
}
