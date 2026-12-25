package fr.byxis.fireland.notebook;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.notebook.page.PageChange;
import fr.byxis.fireland.notebook.page.PageTexts;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Tells a player that something new is in their notebook: a line above the hotbar, or a title for a complete page.
 */
public class NotebookAnnouncer
{
    private static final float PENCIL_PITCH = 1.4f;

    private final Messages m_messages;
    private final PageTexts m_texts;

    /**
     * Create the announcer.
     *
     * @param _messages the texts
     * @param _texts    the titles of the pages
     */
    public NotebookAnnouncer(Messages _messages, PageTexts _texts)
    {
        this.m_messages = _messages;
        this.m_texts = _texts;
    }

    /**
     * Announce the changed pages. Only one line fits above the hotbar, so a new page comes before a filled one.
     *
     * @param _player  the player
     * @param _changes what changed, never empty
     */
    public void announce(Player _player, List<PageChange> _changes)
    {
        find(_changes, PageChange.Kind.COMPLETED).ifPresent(change -> showComplete(_player, change));
        find(_changes, PageChange.Kind.DISCOVERED, PageChange.Kind.FILLED).ifPresent(change -> write(_player,
                change.kind() == PageChange.Kind.DISCOVERED ? NotebookMessage.NEW_PAGE : NotebookMessage.PAGE_FILLED,
                titleOf(_player, change)));
    }

    /**
     * Announce a paper that belongs to no page the player knows.
     *
     * @param _player the player
     */
    public void announcePaper(Player _player)
    {
        write(_player, NotebookMessage.PAPER_KEPT, Component.empty());
    }

    private static Optional<PageChange> find(List<PageChange> _changes, PageChange.Kind... _kinds)
    {
        return Arrays.stream(_kinds)
                .flatMap(kind -> _changes.stream().filter(change -> change.kind() == kind)).findFirst();
    }

    private void showComplete(Player _player, PageChange _change)
    {
        _player.showTitle(Title.title(titleOf(_player, _change),
                m_messages.text(_player, NotebookMessage.PAGE_COMPLETE)));
        _player.playSound(_player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1, 1);
    }

    private void write(Player _player, MessageKey _text, Component _page)
    {
        _player.sendActionBar(m_messages.text(_player, _text, Placeholder.component("page", _page)));
        _player.playSound(_player.getLocation(), Sound.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 1, PENCIL_PITCH);
    }

    private Component titleOf(Player _player, PageChange _change)
    {
        return Component.text(m_texts.of(_change.page(), m_messages.languageOf(_player)).title());
    }
}
