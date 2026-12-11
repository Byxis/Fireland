package fr.byxis.analytics;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The kinds of events tracked by the analytics.
 * The enum names are stored in the database: renaming a constant needs a migration of the stored rows,
 * as done by {@link AnalyticsRepository#initTable()} for the renamed types.
 * The constructor argument is the name of the matching PhatLoots loot table, defined outside the plugin.
 */
public enum LogType
{
    OPEN_DOMESTIC("Domestique"),
    OPEN_POLICE("Police"),
    OPEN_MILITARY("Militaire"),
    OPEN_MEDICAL("Medical"),
    OPEN_WEAPON("weaponcabinet"),
    OPEN_PYROTECHNICS("Coffre-Artificier"),
    OPEN_GARBAGE("garbage"),
    OPEN_TOOLBOX("caisseoutils"),
    OPEN_AMMO("caissemunition"),
    OPEN_CORPSE("corpse"),

    UNKNOWN_LOOT("Unknown"),

    PLAYER_KILL(null),
    PLAYER_DEATH(null);

    private static final Map<String, LogType> BY_PHAT_LOOT_NAME = new HashMap<>();

    static
    {
        for (LogType type : values())
        {
            if (type.m_phatLootName != null)
            {
                BY_PHAT_LOOT_NAME.put(type.m_phatLootName, type);
            }
        }
    }

    private final String m_phatLootName;

    LogType(String _phatLootName)
    {
        this.m_phatLootName = _phatLootName;
    }

    /**
     * Find the type matching a PhatLoots loot table.
     *
     * @param _name the name of the PhatLoots loot table
     * @return the matching type, or {@link #UNKNOWN_LOOT} if the table is not tracked
     */
    public static LogType fromPhatLootName(String _name)
    {
        return BY_PHAT_LOOT_NAME.getOrDefault(_name, UNKNOWN_LOOT);
    }

    /**
     * Find the type with this exact enum name, as stored in the database.
     * A name that is unknown, for example a type removed since it was logged, gives an empty result.
     *
     * @param _name the enum name
     * @return the matching type, or an empty optional
     */
    public static Optional<LogType> parse(String _name)
    {
        return Arrays.stream(values())
                .filter(type -> type.name().equals(_name))
                .findFirst();
    }

    /**
     * Tell whether this type is a loot chest opening.
     *
     * @return true for every type except kills and deaths
     */
    public boolean isLoot()
    {
        return this != PLAYER_KILL && this != PLAYER_DEATH;
    }

    /**
     * Resolve a filter used by the /stats command.
     * Accepts a type name (OPEN_POLICE...), or the groups ALL, LOOT, KILL and DEATH, in any case.
     *
     * @param _filter the filter typed by the admin
     * @return the matching types, or an empty set if the filter is unknown
     */
    public static Set<LogType> fromFilter(String _filter)
    {
        String filter = _filter.toUpperCase();
        Set<LogType> types = EnumSet.noneOf(LogType.class);
        switch (filter)
        {
            case "ALL" -> types.addAll(EnumSet.allOf(LogType.class));
            case "LOOT" -> Arrays.stream(values()).filter(LogType::isLoot).forEach(types::add);
            case "KILL" -> types.add(PLAYER_KILL);
            case "DEATH" -> types.add(PLAYER_DEATH);
            default -> parse(filter).ifPresent(types::add);
        }
        return types;
    }
}
