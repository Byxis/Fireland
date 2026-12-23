package fr.byxis.fireland.hub.welcome;

import java.util.List;

/**
 * A window of the first connection, with the answers it offers.
 */
public enum WelcomeWindow
{
    /** The choice of the language. */
    LANGUAGE(WelcomeAnswer.FRENCH, WelcomeAnswer.ENGLISH),
    /** The rules of the server. */
    RULES(WelcomeAnswer.ACCEPT, WelcomeAnswer.REFUSE),
    /** The question about the minimum age. */
    AGE(WelcomeAnswer.OLD_ENOUGH, WelcomeAnswer.TOO_YOUNG),
    /** What happens to a player who is too young, before they confirm. */
    AGE_WARNING(WelcomeAnswer.BACK, WelcomeAnswer.CONFIRM);

    private final List<WelcomeAnswer> m_answers;

    WelcomeWindow(WelcomeAnswer... _answers)
    {
        this.m_answers = List.of(_answers);
    }

    /**
     * Get the buttons of the window.
     *
     * @return the possible answers, from left to right
     */
    public List<WelcomeAnswer> answers()
    {
        return m_answers;
    }
}
