package fr.byxis.fireland.notebook.book;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestStatus;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.notebook.NotebookMessage;
import fr.byxis.fireland.notebook.page.NestPage;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

/**
 * Writes what a survivor would note about a nest. The sentences are always in the same order: the boss, the tokens, then the entrance.
 */
final class NestWriter
{
    private static final TextColor PENCIL = TextColor.color(0x685D4D);

    private final Messages m_messages;
    private final NestTexts m_times;
    private final BiFunction<UUID, String, Optional<NestStatus>> m_statuses;

    NestWriter(Messages _messages, BiFunction<UUID, String, Optional<NestStatus>> _statuses)
    {
        this.m_messages = _messages;
        this.m_times = new NestTexts(_messages);
        this.m_statuses = _statuses;
    }

    /**
     * Write a nest in the summary. Its name is crossed out while the player cannot enter again.
     *
     * @param _player the reader
     * @param _page   the page of the nest
     * @param _title  its title
     * @param _style  how the pages look
     * @return the title, with the time to wait if there is one
     */
    Component summary(Player _player, NestPage _page, String _title, BookStyle _style)
    {
        Component title = Component.text(_title);
        Optional<NestStatus> status = statusOf(_player, _page);
        if (status.isEmpty())
        {
            return title;
        }
        if (status.get().access() == NestStatus.Access.WAITING)
        {
            return Component.textOfChildren(title.color(PENCIL).decorate(TextDecoration.STRIKETHROUGH), Component.space(),
                    m_messages.text(_player, NotebookMessage.SUMMARY_WAIT, m_times.time(_player, status.get().entryIn())));
        }
        if (status.get().tokens() > 0 && status.get().tokensIn().isPositive())
        {
            return Component.textOfChildren(title, Component.space(), m_messages.text(_player, NotebookMessage.SUMMARY_TOKENS,
                    token(_style), m_times.time(_player, status.get().tokensIn())));
        }
        return title;
    }

    /**
     * Write the sentences of a page. A nest that cannot be read is closed.
     *
     * @param _player   the reader
     * @param _page     the page of the nest
     * @param _progress what they did
     * @param _style    how the pages look
     * @return one line for each sentence
     */
    List<Component> page(Player _player, NestPage _page, Progress _progress, BookStyle _style)
    {
        boolean isWon = _page.isComplete(_progress);
        List<Component> lines = new ArrayList<>();
        lines.add(m_messages.text(_player, isWon ? NotebookMessage.BOSS_BEATEN : NotebookMessage.BOSS_UNKNOWN));
        Optional<NestStatus> status = statusOf(_player, _page);
        status.filter(nest -> nest.tokens() > 0).ifPresent(nest -> lines.add(m_messages.text(_player, tokensOf(nest, isWon),
                Placeholders.number("tokens", nest.tokens()), token(_style), m_times.time(_player, nest.tokensIn()))));
        lines.add(status.map(nest -> m_messages.text(_player, accessOf(nest), m_times.time(_player, nest.entryIn())))
                .orElseGet(() -> m_messages.text(_player, NotebookMessage.NEST_CLOSED)));
        return lines;
    }

    private Optional<NestStatus> statusOf(Player _player, NestPage _page)
    {
        return m_statuses.apply(_player.getUniqueId(), _page.nest());
    }

    private static TagResolver token(BookStyle _style)
    {
        return Placeholder.component("token", _style.token());
    }

    private static NotebookMessage tokensOf(NestStatus _status, boolean _isWon)
    {
        if (_status.tokensIn().isPositive())
        {
            return NotebookMessage.TOKENS_LATER;
        }
        return _isWon ? NotebookMessage.TOKENS_AGAIN : NotebookMessage.TOKENS_TO_WIN;
    }

    private static NotebookMessage accessOf(NestStatus _status)
    {
        return switch (_status.access())
        {
            case CLOSED -> NotebookMessage.NEST_CLOSED;
            case WAITING -> NotebookMessage.NEST_WAITING;
            case OCCUPIED -> NotebookMessage.NEST_OCCUPIED;
            case FREE -> NotebookMessage.NEST_FREE;
        };
    }
}
