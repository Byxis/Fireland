package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Something that happened to a player, kept to balance the game.
 *
 * <p>One fact that the database refuses would block all the ones written with it, so the limits of the table are applied
 * here.</p>
 *
 * @param type          the name of its {@link FactType}
 * @param subject       what it is about, for example the cause of a death, or null. A long subject is shortened
 * @param amount        a quantity, for example a price, or null
 * @param player        who it happened to
 * @param position      where it happened
 * @param occurredAt    when it happened
 * @param serverVersion the version of the plugin
 */
public record Fact(
        String type,
        @Nullable String subject,
        @Nullable BigDecimal amount,
        UUID player,
        FactPosition position,
        Instant occurredAt,
        String serverVersion)
{
    private static final int MAXIMUM_SUBJECT_LENGTH = 100;
    private static final BigDecimal AMOUNT_LIMIT = new BigDecimal("10000000000000");

    /**
     * Check the fact.
     *
     * @throws IllegalArgumentException if the amount has more than thirteen digits before the decimal point
     */
    public Fact
    {
        if (amount != null && amount.abs().compareTo(AMOUNT_LIMIT) >= 0)
        {
            throw new IllegalArgumentException("The amount is too large: " + amount);
        }
        if (subject != null && subject.length() > MAXIMUM_SUBJECT_LENGTH)
        {
            subject = subject.substring(0, MAXIMUM_SUBJECT_LENGTH);
        }
    }
}
