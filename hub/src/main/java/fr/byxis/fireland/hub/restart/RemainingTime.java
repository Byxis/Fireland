package fr.byxis.fireland.hub.restart;

import java.time.Duration;
import java.util.StringJoiner;

/**
 * Write a time left with units that are the same in French and in English.
 */
final class RemainingTime
{
    private RemainingTime()
    {
    }

    /**
     * Write a time, without the units that are zero.
     *
     * @param _time the time, where a second that started counts as a whole one
     * @return the text, such as {@code 1 h 30 min} or {@code 15 s}
     */
    static String format(Duration _time)
    {
        Duration rounded = _time.getNano() == 0 ? _time : Duration.ofSeconds(_time.getSeconds() + 1);
        StringJoiner text = new StringJoiner(" ");
        add(text, rounded.toHours(), "h");
        add(text, rounded.toMinutesPart(), "min");
        if (rounded.toSecondsPart() > 0 || rounded.isZero())
        {
            text.add(rounded.toSecondsPart() + " s");
        }
        return text.toString();
    }

    private static void add(StringJoiner _text, long _value, String _unit)
    {
        if (_value > 0)
        {
            _text.add(_value + " " + _unit);
        }
    }
}
