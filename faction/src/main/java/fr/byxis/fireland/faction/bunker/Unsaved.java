package fr.byxis.fireland.faction.bunker;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * What changed since the last save. Call it on the main thread.
 *
 * @param <K> what names a value
 * @param <V> the values, which never change once they are given
 */
class Unsaved<K, V>
{
    private final Map<K, Optional<V>> m_changes = new HashMap<>();

    /**
     * Remember a new value.
     *
     * @param _key   its name
     * @param _value the value
     */
    void put(K _key, V _value)
    {
        m_changes.put(_key, Optional.of(_value));
    }

    /**
     * Remember that a value does not exist any more.
     *
     * @param _key its name
     */
    void remove(K _key)
    {
        m_changes.put(_key, Optional.empty());
    }

    /**
     * Get what must be saved.
     *
     * @return the new values, empty for the ones that are removed
     */
    Map<K, Optional<V>> changes()
    {
        return Map.copyOf(m_changes);
    }

    /**
     * Forget what is saved, except what changed again in the meantime.
     *
     * @param _changes what was saved
     */
    void markSaved(Map<K, Optional<V>> _changes)
    {
        _changes.forEach(m_changes::remove);
    }
}
