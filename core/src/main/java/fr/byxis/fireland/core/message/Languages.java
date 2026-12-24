package fr.byxis.fireland.core.message;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;

/**
 * The language of each reader: the one they chose, or else the one of their game.
 */
public class Languages
{
    private volatile Function<UUID, Optional<Language>> m_choices = player -> Optional.empty();

    /**
     * Follow the choices of the players. Until this call, everyone reads in the language of their game.
     *
     * @param _choices gives the language that a player chose, or nothing. Any thread can ask it
     */
    public void follow(Function<UUID, Optional<Language>> _choices)
    {
        m_choices = _choices;
    }

    /**
     * Find the language of a reader.
     *
     * @param _reader the reader
     * @return the language, which is French for a reader without any, like the console
     */
    public Language of(Audience _reader)
    {
        return _reader.get(Identity.UUID).flatMap(m_choices)
                .orElseGet(() -> Language.of(_reader.getOrDefault(Identity.LOCALE, Locale.FRENCH)));
    }
}
