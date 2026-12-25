package fr.byxis.fireland.nest;

import java.time.Duration;

/**
 * Where a player stands with a nest, now.
 *
 * @param access   whether they can enter
 * @param entryIn  how long they still wait after a success before they enter again, zero if they do not wait
 * @param tokens   the tokens of a success, without the bonus of the difficulty
 * @param tokensIn how long before a success gives the tokens again, zero if it gives them now
 */
public record NestStatus(Access access, Duration entryIn, int tokens, Duration tokensIn)
{
    /**
     * What stops a player at the entrance. The first reason of this list wins.
     */
    public enum Access
    {
        /** The staff closed it, or it is not one of its days. */
        CLOSED,
        /** The player succeeded a short time ago. */
        WAITING,
        /** A group is inside. */
        OCCUPIED,
        /** Nothing. */
        FREE
    }
}
