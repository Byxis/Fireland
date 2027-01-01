package fr.byxis.fireland.world.envoy;

import java.util.Optional;

class MemoryEnvoyStore implements EnvoyStore
{
    private Optional<SavedDrop> m_drop = Optional.empty();

    @Override
    public Optional<SavedDrop> find()
    {
        return m_drop;
    }

    @Override
    public void replace(Optional<SavedDrop> _drop)
    {
        m_drop = _drop;
    }
}
