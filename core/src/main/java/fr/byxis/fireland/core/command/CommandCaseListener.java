package fr.byxis.fireland.core.command;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

/**
 * Accept the commands that are typed with capital letters.
 */
public class CommandCaseListener implements Listener
{
    private final CommandCase m_case;

    /**
     * Create the listener.
     *
     * @param _case what corrects the commands
     */
    public CommandCaseListener(CommandCase _case)
    {
        this.m_case = _case;
    }

    /**
     * Correct the command before the other plugins read it.
     *
     * @param _event the typed command
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent _event)
    {
        String line = _event.getMessage().substring(1);
        String corrected = m_case.correct(line);
        if (!corrected.equals(line))
        {
            _event.setMessage("/" + corrected);
        }
    }
}
