package fr.byxis.fireland.nest;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.definition.Nest;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.format.TextStyle;
import java.util.Locale;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * The texts that several classes of this module show.
 */
public class NestTexts
{
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int MINUTES_PER_HOUR = 60;
    private static final int HOURS_PER_DAY = 24;
    /** Below two hours or two days, the smaller unit says more. */
    private static final int SMALLEST_AMOUNT = 2;

    private final Messages m_messages;

    /**
     * Create the texts.
     *
     * @param _messages the files of texts
     */
    public NestTexts(Messages _messages)
    {
        this.m_messages = _messages;
    }

    /**
     * Get a text without prefix.
     *
     * @param _player who reads it
     * @param _key    the text
     * @param _values the values to insert
     * @return the text, in the language of the player
     */
    public Component of(Audience _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }

    /**
     * Insert the name of a nest.
     *
     * @param _player who reads it
     * @param _nest   the nest
     * @return the placeholder {@code nest}
     */
    public TagResolver name(Audience _player, Nest _nest)
    {
        return Placeholder.unparsed("nest", _nest.name().in(m_messages.languageOf(_player)));
    }

    /**
     * Get the name of a day.
     *
     * @param _player who reads it
     * @param _day    the day
     * @return the full name, in the language of the player
     */
    public String day(Audience _player, DayOfWeek _day)
    {
        return _day.getDisplayName(TextStyle.FULL, Locale.of(m_messages.languageOf(_player).code()));
    }

    /**
     * Insert a duration with a single unit, rounded up, so nobody comes back too early.
     *
     * @param _player   who reads it
     * @param _duration the duration
     * @return the placeholder {@code time}
     */
    public TagResolver time(Audience _player, Duration _duration)
    {
        long minutes = Math.ceilDiv(_duration.toSeconds(), SECONDS_PER_MINUTE);
        long hours = Math.ceilDiv(minutes, MINUTES_PER_HOUR);
        long days = Math.ceilDiv(hours, HOURS_PER_DAY);
        Component text = hours <= SMALLEST_AMOUNT ? amount(_player, NestMessage.TIME_MINUTES, minutes)
                : days <= SMALLEST_AMOUNT ? amount(_player, NestMessage.TIME_HOURS, hours)
                : amount(_player, NestMessage.TIME_DAYS, days);
        return Placeholder.component("time", text);
    }

    private Component amount(Audience _player, NestMessage _unit, long _amount)
    {
        return of(_player, _unit, Placeholders.number("amount", _amount));
    }
}
