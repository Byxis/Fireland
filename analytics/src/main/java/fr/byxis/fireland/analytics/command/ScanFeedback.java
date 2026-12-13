package fr.byxis.fireland.analytics.command;

import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.analytics.map.ScanListener;
import fr.byxis.fireland.core.message.Messages;
import java.time.Duration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * Tell the sender of /stats scan how the scan progresses and how it ends.
 * A player who has left the server receives nothing.
 */
class ScanFeedback implements ScanListener
{
    private static final int STEP_PERCENT = 25;
    private static final int COMPLETE = 100;

    private final CommandSender m_sender;
    private final Messages m_messages;
    private final TagResolver m_file;
    private int m_nextPercent = STEP_PERCENT;

    ScanFeedback(CommandSender _sender, Messages _messages, String _fileName)
    {
        this.m_sender = _sender;
        this.m_messages = _messages;
        this.m_file = Placeholder.unparsed("file", _fileName);
    }

    @Override
    public void onProgress(int _percent)
    {
        if (_percent < m_nextPercent || _percent >= COMPLETE)
        {
            return;
        }
        m_nextPercent = _percent - _percent % STEP_PERCENT + STEP_PERCENT;
        m_messages.info(m_sender, AnalyticsMessage.SCAN_PROGRESS, m_file,
                Placeholder.unparsed("percent", Integer.toString(_percent)));
    }

    @Override
    public void onCompleted(Duration _duration)
    {
        m_messages.success(m_sender, AnalyticsMessage.SCAN_DONE, m_file,
                Placeholder.unparsed("minutes", Long.toString(_duration.toMinutes())),
                Placeholder.unparsed("seconds", Integer.toString(_duration.toSecondsPart())));
    }

    @Override
    public void onSaveFailed()
    {
        m_messages.error(m_sender, AnalyticsMessage.SCAN_NOT_SAVED, m_file);
    }
}
