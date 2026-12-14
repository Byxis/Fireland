package fr.byxis.fireland.economy.booster;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * A booster that a player offered to the server.
 *
 * @param id        its number, zero as long as it is not stored
 * @param buyer     who offered it
 * @param level     what it brings
 * @param hours     how long it lasts
 * @param price     the tokens that were paid, zero if the staff created it
 * @param invoice   the invoice of the payment, or null if the staff created it
 * @param follows   the first booster that this one extends, or null if it extends none
 * @param state     where it is in its life
 * @param boughtAt  when it was bought
 * @param startedAt when it started, or null
 * @param endsAt    when it ends, or null as long as it waits
 */
public record Booster(long id, UUID buyer, BoosterLevel level, int hours, int price, @Nullable Long invoice,
        @Nullable Long follows, State state, Instant boughtAt, @Nullable Instant startedAt, @Nullable Instant endsAt)
{
    /**
     * Create a booster that waits for its turn.
     *
     * @param _buyer    who offers it
     * @param _level    what it brings
     * @param _hours    how long it lasts
     * @param _payment  the price and the invoice, or null if the staff creates it
     * @param _follows  the first booster that this one extends, or null
     * @param _boughtAt the current date
     * @return the booster, not stored yet
     */
    static Booster waiting(UUID _buyer, BoosterLevel _level, int _hours, @Nullable Payment _payment,
            @Nullable Long _follows, Instant _boughtAt)
    {
        return new Booster(0, _buyer, _level, _hours, _payment == null ? 0 : _payment.price(),
                _payment == null ? null : _payment.invoice(), _follows, State.WAITING, _boughtAt, null, null);
    }

    Booster withId(long _id)
    {
        return new Booster(_id, buyer, level, hours, price, invoice, follows, state, boughtAt, startedAt, endsAt);
    }

    Booster started(Instant _now)
    {
        return new Booster(id, buyer, level, hours, price, invoice, follows, State.ACTIVE, boughtAt, _now,
                _now.plus(Duration.ofHours(hours)));
    }

    Booster withState(State _state)
    {
        return new Booster(id, buyer, level, hours, price, invoice, follows, _state, boughtAt, startedAt, endsAt);
    }

    /**
     * Get the place in the line. A booster that extends another one shares its place.
     *
     * @return the number of the first booster of the group
     */
    long place()
    {
        return follows == null ? id : follows;
    }

    /**
     * Tell whether this booster is active.
     *
     * @return true from its start to its end
     */
    public boolean isActive()
    {
        return state == State.ACTIVE;
    }

    /**
     * The proof that a booster was paid.
     *
     * @param price   the tokens
     * @param invoice the number of the invoice
     */
    public record Payment(int price, long invoice)
    {
    }

    /**
     * Where a booster is in its life.
     */
    public enum State
    {
        /** In the line. */
        WAITING,
        /** It brings its bonus. */
        ACTIVE,
        /** It is over. */
        ENDED,
        /** Its buyer gave it up before it started. */
        CANCELLED
    }
}
