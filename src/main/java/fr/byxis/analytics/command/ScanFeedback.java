package fr.byxis.analytics.command;

import fr.byxis.analytics.tool.ScanListener;
import java.time.Duration;
import org.bukkit.command.CommandSender;

/**
 * Tell the sender of /stats scan in chat how the scan progresses and how it ends.
 * A player who has left the server receives nothing.
 */
class ScanFeedback implements ScanListener
{
    private static final int STEP_PERCENT = 25;

    private final CommandSender m_sender;
    private final String m_fileName;
    private int m_nextPercent = STEP_PERCENT;

    /**
     * Create the feedback of one scan.
     *
     * @param _sender   the sender of the command
     * @param _fileName the name of the map file
     */
    ScanFeedback(CommandSender _sender, String _fileName)
    {
        this.m_sender = _sender;
        this.m_fileName = _fileName;
    }

    @Override
    public void onProgress(int _percent)
    {
        if (_percent < m_nextPercent || _percent >= 100)
        {
            return;
        }
        m_nextPercent = _percent - _percent % STEP_PERCENT + STEP_PERCENT;
        m_sender.sendMessage("§7Scan de " + m_fileName + " : " + _percent + " %");
    }

    @Override
    public void onCompleted(Duration _duration)
    {
        m_sender.sendMessage("§aScan terminé en " + _duration.toMinutes() + " min " + _duration.toSecondsPart()
                + " s : §e" + m_fileName);
    }

    @Override
    public void onSaveFailed()
    {
        m_sender.sendMessage("§cLe scan est terminé mais " + m_fileName + " n'a pas pu être enregistré, voir la console.");
    }
}
