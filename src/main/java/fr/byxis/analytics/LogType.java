package fr.byxis.analytics;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public enum LogType
{
    OPEN_DOMESTIQUE("Domestique"),
    OPEN_POLICE("Police"),
    OPEN_MILITAIRE("Militaire"),
    OPEN_MEDICAL("Medical"),
    OPEN_WEAPON("weaponcabinet"),
    OPEN_ARTIFICIER("Coffre-Artificier"),
    OPEN_GARBAGE("garbage"),
    OPEN_TOOLBOX("caisseoutils"),
    OPEN_AMMO("caissemunition"),
    OPEN_CORPSE("corpse"),

    UNKNOWN_LOOT("Unknown"),

    PLAYER_KILL(null),
    PLAYER_DEATH(null);

    private static final Map<String, LogType> BY_NAME = new HashMap<>();

    static
    {
        for (LogType type : values())
        {
            if (type.m_phatLootName != null)
            {
                BY_NAME.put(type.m_phatLootName, type);
            }
        }
    }

    private final String m_phatLootName;

    LogType(String _phatLootName)
    {
        this.m_phatLootName = _phatLootName;
    }

    public static LogType fromPhatLootName(String _name)
    {
        return BY_NAME.getOrDefault(_name, UNKNOWN_LOOT);
    }

    public boolean isLoot()
    {
        return this != PLAYER_KILL && this != PLAYER_DEATH;
    }

    /**
     * Resolve a filter used by the /stats command.
     * Accepts a LogType name (OPEN_POLICE...), or the groups ALL, LOOT, KILL and DEATH.
     *
     * @return the matching types, or an empty set if the filter is unknown
     */
    public static Set<LogType> fromFilter(String _filter)
    {
        Set<LogType> types = EnumSet.noneOf(LogType.class);
        switch (_filter.toUpperCase())
        {
            case "ALL" -> types.addAll(EnumSet.allOf(LogType.class));
            case "LOOT" ->
            {
                for (LogType type : values())
                {
                    if (type.isLoot())
                    {
                        types.add(type);
                    }
                }
            }
            case "KILL" -> types.add(PLAYER_KILL);
            case "DEATH" -> types.add(PLAYER_DEATH);
            default ->
            {
                for (LogType type : values())
                {
                    if (type.name().equalsIgnoreCase(_filter))
                    {
                        types.add(type);
                    }
                }
            }
        }
        return types;
    }
}
