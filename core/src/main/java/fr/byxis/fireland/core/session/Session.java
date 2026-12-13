package fr.byxis.fireland.core.session;

import java.time.Instant;

/**
 * The state of one player in a store. Each change creates a new session, so no thread sees half of a change.
 *
 * @param data          the current data
 * @param saved         the data as the database knows it
 * @param isConnected   whether the player is in the world
 * @param expectedSince when the player started a connection that is not finished, or null if there is none
 * @param <T>           the type of the data
 */
record Session<T>(T data, T saved, boolean isConnected, Instant expectedSince)
{
    static <T> Session<T> loaded(T _data, Instant _now)
    {
        return new Session<>(_data, _data, false, _now);
    }

    Session<T> expect(Instant _now)
    {
        return new Session<>(data, saved, isConnected, _now);
    }

    Session<T> connect()
    {
        return new Session<>(data, saved, true, null);
    }

    Session<T> disconnect()
    {
        return new Session<>(data, saved, false, expectedSince);
    }

    Session<T> withData(T _data)
    {
        return new Session<>(_data, saved, isConnected, expectedSince);
    }

    Session<T> withSaved(T _saved)
    {
        return new Session<>(data, _saved, isConnected, expectedSince);
    }

    boolean isChanged()
    {
        return !data.equals(saved);
    }

    /**
     * Tell if the session can leave the memory.
     *
     * @param _oldestLogin a connection started before this date is abandoned
     * @return true if nobody uses the session and nothing is left to save
     */
    boolean isOver(Instant _oldestLogin)
    {
        boolean isExpected = expectedSince != null && expectedSince.isAfter(_oldestLogin);
        return !isConnected && !isExpected && !isChanged();
    }
}
