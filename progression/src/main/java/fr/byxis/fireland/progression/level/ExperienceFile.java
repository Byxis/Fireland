package fr.byxis.fireland.progression.level;

import fr.byxis.fireland.progression.config.FileSection;
import fr.byxis.fireland.progression.nation.Nation;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The experience of every creature and action, read from {@code experience.yml}.
 */
public final class ExperienceFile
{
    private static final String NAME = "experience.yml";
    private static final String NATIONS = "nations";
    private static final String FAVORED = "favored";
    private static final String OTHER = "other";
    private static final String LEVELS = "levels";
    private static final String MAXIMUM = "maximum";
    private static final String CURVE = "curve";
    private static final String FIRST = "first";
    private static final String STEP = "step";
    private static final String CREATURES = "creatures";
    private static final String ACTIONS = "actions";
    private static final String POINTS = "points";
    private static final String NATION = "nation";

    private final NationShare m_share;
    private final ExperienceCurve m_curve;
    private final Map<String, ExperienceGain> m_creatures = new HashMap<>();
    private final Map<ExperienceAction, ExperienceGain> m_actions = new EnumMap<>(ExperienceAction.class);

    private ExperienceFile(FileSection _file)
    {
        _file.allowOnly(NATIONS, LEVELS, CREATURES, ACTIONS);
        FileSection nations = _file.section(NATIONS);
        nations.allowOnly(FAVORED, OTHER);
        this.m_share = new NationShare(nations.number(FAVORED, 0), nations.number(OTHER, 0));
        this.m_curve = readCurve(_file.section(LEVELS));

        FileSection creatures = _file.section(CREATURES);
        creatures.keys().forEach(type -> m_creatures.put(type, readGain(creatures.section(type))));
        FileSection actions = _file.section(ACTIONS);
        actions.allowOnly(Arrays.stream(ExperienceAction.values()).map(ExperienceAction::key).toArray(String[]::new));
        for (ExperienceAction action : ExperienceAction.values())
        {
            m_actions.put(action, readGain(actions.section(action.key())));
        }
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the experience
     * @throws IllegalStateException if a value is not valid
     */
    public static ExperienceFile load(Path _folder, ClassLoader _resources)
    {
        return new ExperienceFile(FileSection.load(_folder, NAME, _resources));
    }

    /**
     * Get the part of the points that each nation receives.
     *
     * @return the part
     */
    public NationShare share()
    {
        return m_share;
    }

    /**
     * Get the points of each level.
     *
     * @return the curve
     */
    public ExperienceCurve curve()
    {
        return m_curve;
    }

    /**
     * Get what the death of a creature gives.
     *
     * @param _type its name in MythicMobs
     * @return the points, or empty if the creature is not in the file
     */
    public Optional<ExperienceGain> creature(String _type)
    {
        return Optional.ofNullable(m_creatures.get(_type));
    }

    /**
     * Get what an action gives.
     *
     * @param _action the action
     * @return the points
     */
    public ExperienceGain action(ExperienceAction _action)
    {
        return m_actions.get(_action);
    }

    private static ExperienceCurve readCurve(FileSection _levels)
    {
        _levels.allowOnly(MAXIMUM, CURVE);
        int maximum = _levels.number(MAXIMUM, 1);
        FileSection curve = _levels.section(CURVE);
        Map<Integer, ExperienceCurve.Slope> slopes = new HashMap<>();
        for (int level : curve.numberedKeys(0, maximum - 1))
        {
            FileSection slope = curve.section(String.valueOf(level));
            slope.allowOnly(FIRST, STEP);
            slopes.put(level, new ExperienceCurve.Slope(slope.number(FIRST, 1), slope.number(STEP, 0)));
        }
        _levels.check(slopes.containsKey(0), CURVE, "must start at the level 0");
        return new ExperienceCurve(maximum, slopes);
    }

    private static ExperienceGain readGain(FileSection _gain)
    {
        _gain.allowOnly(POINTS, NATION);
        Nation favored = _gain.text(NATION).map(name -> readNation(_gain, name)).orElse(null);
        return new ExperienceGain(_gain.number(POINTS, 0), favored);
    }

    private static Nation readNation(FileSection _gain, String _name)
    {
        Optional<Nation> nation = Arrays.stream(Nation.values())
                .filter(value -> value.enemy().isPresent())
                .filter(value -> value.name().toLowerCase(Locale.ROOT).equals(_name))
                .findFirst();
        _gain.check(nation.isPresent(), NATION, "must be state or outcasts");
        return nation.orElseThrow();
    }
}
