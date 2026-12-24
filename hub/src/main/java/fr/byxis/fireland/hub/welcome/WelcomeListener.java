package fr.byxis.fireland.hub.welcome;

import com.destroystokyo.paper.ClientOption;
import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.hub.player.HubPlayers;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.translation.Translator;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Show the windows of the first connection, before the player enters the world. Paper asks it off the main thread, and only
 * this player waits for the answers.
 */
public class WelcomeListener implements Listener
{
    private final Welcome m_welcome;
    private final HubPlayers m_players;
    private final WelcomeDialogs m_dialogs;
    private final PendingAnswers m_answers;
    private final Duration m_timeToAnswer;
    private final InstantSource m_clock;
    private final Logger m_logger;

    /**
     * Create the listener.
     *
     * @param _welcome      the questions
     * @param _players      the answers of the players
     * @param _dialogs      the windows
     * @param _answers      the windows that wait for a click
     * @param _timeToAnswer the time to answer every window
     * @param _clock        the current time
     * @param _logger       the logger that reports an answer that was not written
     */
    public WelcomeListener(Welcome _welcome, HubPlayers _players, WelcomeDialogs _dialogs, PendingAnswers _answers,
                           Duration _timeToAnswer, InstantSource _clock, Logger _logger)
    {
        this.m_welcome = _welcome;
        this.m_players = _players;
        this.m_dialogs = _dialogs;
        this.m_answers = _answers;
        this.m_timeToAnswer = _timeToAnswer;
        this.m_clock = _clock;
        this.m_logger = _logger;
    }

    /**
     * Ask the questions, then let the player enter or disconnect them.
     *
     * @param _event the connection, which waits for the end of this method
     */
    @EventHandler
    public void onConfigure(AsyncPlayerConnectionConfigureEvent _event)
    {
        PlayerConfigurationConnection connection = _event.getConnection();
        UUID player = connection.getProfile().getId();
        Instant limit = m_clock.instant().plus(m_timeToAnswer);
        try
        {
            WelcomeOutcome outcome = m_welcome.ask(player, window -> show(connection, player, window, limit));
            if (outcome != WelcomeOutcome.ADMITTED)
            {
                disconnect(connection, languageOf(connection, player), outcome);
            }
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.SEVERE, "Could not ask the first questions to the player " + player, e);
            disconnect(connection, gameLanguageOf(connection), CoreMessage.SESSION_UNAVAILABLE);
        }
    }

    /**
     * Receive the click of a player on a window.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerCustomClickEvent _event)
    {
        if (_event.getCommonConnection() instanceof PlayerConfigurationConnection connection)
        {
            WelcomeDialogs.findAnswer(_event.getIdentifier())
                    .ifPresent(answer -> m_answers.receive(connection.getProfile().getId(), answer));
        }
    }

    /**
     * Stop waiting for a player who left during a window.
     *
     * @param _event the end of the connection
     */
    @EventHandler
    public void onClose(PlayerConnectionCloseEvent _event)
    {
        m_answers.cancel(_event.getPlayerUniqueId());
    }

    private Optional<WelcomeAnswer> show(PlayerConfigurationConnection _connection, UUID _player, WelcomeWindow _window,
                                         Instant _limit)
    {
        Dialog dialog = m_dialogs.create(_window, languageOf(_connection, _player));
        return m_answers.await(_player, _window, () ->
        {
            _connection.getAudience().showDialog(dialog);
            if (!_connection.isConnected())
            {
                m_answers.cancel(_player);
            }
        }, Duration.between(m_clock.instant(), _limit));
    }

    private void disconnect(PlayerConfigurationConnection _connection, Language _language, MessageKey _reason)
    {
        _connection.getAudience().closeDialog();
        _connection.disconnect(m_dialogs.text(_language, _reason));
    }

    private Language languageOf(PlayerConfigurationConnection _connection, UUID _player)
    {
        return m_players.read(_player).language().orElseGet(() -> gameLanguageOf(_connection));
    }

    private static Language gameLanguageOf(PlayerConfigurationConnection _connection)
    {
        Locale locale = Translator.parseLocale(_connection.getClientOption(ClientOption.LOCALE));
        return locale == null ? Language.ENGLISH : Language.of(locale);
    }
}
