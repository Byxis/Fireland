package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import org.jetbrains.annotations.Nullable;

/**
 * One line of a ranking: the facts of one type that have the same subject.
 *
 * @param subject the subject, or null for the facts without any
 * @param count   how many facts there are
 * @param players how many different players they concern
 * @param total   the sum of their amounts, or null if they have none
 * @param average the average of their amounts, or null if they have none
 */
public record SubjectRank(
        @Nullable String subject,
        long count,
        long players,
        @Nullable BigDecimal total,
        @Nullable BigDecimal average)
{
}
