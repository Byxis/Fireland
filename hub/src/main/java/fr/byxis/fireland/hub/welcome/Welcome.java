package fr.byxis.fireland.hub.welcome;

import fr.byxis.fireland.hub.language.LanguageChoice;
import fr.byxis.fireland.hub.player.AgeAnswer;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.HubPlayers;
import fr.byxis.fireland.hub.player.RulesAcceptance;
import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * The questions of the first connection, apart from the game: which window comes next, and what each answer changes.
 */
public class Welcome
{
    private final HubPlayers m_players;
    private final int m_rulesVersion;
    private final InstantSource m_clock;

    /**
     * Create the questions.
     *
     * @param _players      the answers of the players
     * @param _rulesVersion the version of the rules that everyone must accept
     * @param _clock        the current time
     */
    public Welcome(HubPlayers _players, int _rulesVersion, InstantSource _clock)
    {
        this.m_players = _players;
        this.m_rulesVersion = _rulesVersion;
        this.m_clock = _clock;
    }

    /**
     * Ask a player every question without answer. Each answer is written at once. This blocks until the end, so call it
     * off the main thread.
     *
     * @param _player the player
     * @param _screen shows a window and waits for its answer, or for nothing when the player left or took too long
     * @return whether the player enters the world, or why not
     */
    public WelcomeOutcome ask(UUID _player, Function<WelcomeWindow, Optional<WelcomeAnswer>> _screen)
    {
        Optional<WelcomeWindow> window = findNext(m_players.read(_player));
        while (window.isPresent())
        {
            Optional<WelcomeAnswer> answer = _screen.apply(window.get());
            if (answer.isEmpty())
            {
                return WelcomeOutcome.TOO_LATE;
            }
            if (answer.get() == WelcomeAnswer.REFUSE)
            {
                return WelcomeOutcome.RULES_REFUSED;
            }
            window = answer.get() == WelcomeAnswer.TOO_YOUNG
                    ? Optional.of(WelcomeWindow.AGE_WARNING) : findNext(record(_player, answer.get()));
        }
        return m_players.read(_player).isBlocked() ? WelcomeOutcome.BLOCKED : WelcomeOutcome.ADMITTED;
    }

    private Optional<WelcomeWindow> findNext(HubPlayer _player)
    {
        if (_player.isBlocked())
        {
            return Optional.empty();
        }
        if (_player.languageChoice() == null)
        {
            return Optional.of(WelcomeWindow.LANGUAGE);
        }
        if (_player.rules() == null || _player.rules().version() < m_rulesVersion)
        {
            return Optional.of(WelcomeWindow.RULES);
        }
        return _player.age() == null ? Optional.of(WelcomeWindow.AGE) : Optional.empty();
    }

    private HubPlayer record(UUID _player, WelcomeAnswer _answer)
    {
        return switch (_answer)
        {
            case FRENCH -> m_players.change(_player, player -> player.withLanguage(LanguageChoice.FRENCH));
            case ENGLISH -> m_players.change(_player, player -> player.withLanguage(LanguageChoice.ENGLISH));
            case ACCEPT ->
            {
                RulesAcceptance rules = new RulesAcceptance(m_rulesVersion, m_clock.instant());
                yield m_players.change(_player, player -> player.withRules(rules));
            }
            case OLD_ENOUGH -> answerAge(_player, true);
            case CONFIRM -> answerAge(_player, false);
            case REFUSE, TOO_YOUNG, BACK -> m_players.read(_player);
        };
    }

    private HubPlayer answerAge(UUID _player, boolean _isOldEnough)
    {
        AgeAnswer age = new AgeAnswer(_isOldEnough, m_clock.instant());
        return m_players.change(_player, player -> player.withAge(age));
    }
}
