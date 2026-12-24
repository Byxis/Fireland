package fr.byxis.fireland.servertests;

import fr.byxis.fireland.economy.token.TokensChangedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Stops the server without saving anything, now or right after the next payment.
 */
public class CrashSwitch implements Listener
{
    private final Runnable m_crash;
    private boolean m_isArmed;

    /**
     * Create the switch.
     *
     * @param _crash stops the server like a crash
     */
    public CrashSwitch(Runnable _crash)
    {
        this.m_crash = _crash;
    }

    /**
     * Crash now.
     */
    public void crash()
    {
        m_crash.run();
    }

    /**
     * Crash as soon as a player pays something with tokens, before anything else happens on the main thread.
     */
    public void crashAfterPayment()
    {
        m_isArmed = true;
    }

    /**
     * Crash if the switch is armed and if the tokens were taken.
     *
     * @param _event the change of tokens
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTokensChanged(TokensChangedEvent _event)
    {
        if (m_isArmed && _event.getAmount() < 0)
        {
            m_crash.run();
        }
    }
}
