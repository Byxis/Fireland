package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.place.BlockPlace;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.bukkit.Material;

/**
 * The quests and their bonus, read from {@code quests.yml}. A quest that the administrators remove does not come back.
 */
public final class QuestFile
{
    private static final String NAME = "quests.yml";
    private static final String BONUS = "bonus";
    private static final String QUESTS = "quests";
    private static final String OBJECTIVE = "objective";
    private static final String MONEY = "money";
    private static final String TOKENS = "tokens";
    private static final String NEXT = "next";
    private static final String AMOUNT = "amount";
    private static final String TYPE = "type";
    private static final String MATERIAL = "material";
    private static final String REGION = "region";
    private static final String WORLD = "world";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    private final QuestBonus m_bonus;
    private final QuestBook m_book;

    private QuestFile(FileSection _file)
    {
        _file.allowOnly(BONUS, QUESTS);
        FileSection bonus = _file.section(BONUS);
        bonus.allowOnly(MONEY, TOKENS);
        this.m_bonus = new QuestBonus(bonus.optionalNumber(MONEY), bonus.optionalNumber(TOKENS));
        FileSection quests = _file.section(QUESTS);
        Map<String, Quest> read = new HashMap<>();
        quests.keys().forEach(id -> read.put(id, readQuest(id, quests.section(id))));
        this.m_book = createBook(read);
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the quests
     * @throws IllegalStateException if a value is not valid
     */
    public static QuestFile load(Path _folder, ClassLoader _resources)
    {
        return new QuestFile(FileSection.loadAsWritten(_folder, NAME, _resources));
    }

    /**
     * Get what the quests of one day give together.
     *
     * @return the bonus
     */
    public QuestBonus bonus()
    {
        return m_bonus;
    }

    /**
     * Get every quest.
     *
     * @return the quests
     */
    public QuestBook book()
    {
        return m_book;
    }

    private static QuestBook createBook(Map<String, Quest> _quests)
    {
        try
        {
            return new QuestBook(_quests);
        }
        catch (IllegalArgumentException e)
        {
            throw new IllegalStateException(NAME + ": " + QUESTS + " are not valid. " + e.getMessage(), e);
        }
    }

    private static Quest readQuest(String _id, FileSection _quest)
    {
        Objective objective = readObjective(_quest);
        return new Quest(_id, objective, _quest.optionalNumber(MONEY), _quest.optionalNumber(TOKENS),
                _quest.text(NEXT).orElse(null));
    }

    private static Objective readObjective(FileSection _quest)
    {
        String kind = _quest.requiredText(OBJECTIVE);
        return switch (kind)
        {
            case "kill" ->
            {
                allowOnly(_quest, TYPE, AMOUNT);
                yield new KillObjective(_quest.requiredText(TYPE), readAmount(_quest));
            }
            case "block" ->
            {
                allowOnly(_quest, MATERIAL, AMOUNT);
                yield new BlockObjective(readBlock(_quest), readAmount(_quest));
            }
            case "place" ->
            {
                allowOnly(_quest, WORLD, X, Y, Z);
                yield new PlaceObjective(new BlockPlace(_quest.requiredText(WORLD), readPosition(_quest, X),
                        readPosition(_quest, Y), readPosition(_quest, Z)));
            }
            case "region" ->
            {
                allowOnly(_quest, REGION);
                yield new RegionObjective(_quest.requiredText(REGION));
            }
            case "craft" ->
            {
                allowOnly(_quest, AMOUNT);
                yield new CraftObjective(readAmount(_quest));
            }
            case "buy" ->
            {
                allowOnly(_quest, AMOUNT);
                yield new BuyObjective(readAmount(_quest));
            }
            case "sell" ->
            {
                allowOnly(_quest, AMOUNT);
                yield new SellObjective(readAmount(_quest));
            }
            default -> throw _quest.error(OBJECTIVE, "is unknown, " + kind);
        };
    }

    private static void allowOnly(FileSection _quest, String... _keys)
    {
        _quest.allowOnly(Stream.concat(Stream.of(OBJECTIVE, MONEY, TOKENS, NEXT), Stream.of(_keys))
                .toArray(String[]::new));
    }

    private static int readAmount(FileSection _quest)
    {
        return _quest.number(AMOUNT, 1);
    }

    private static int readPosition(FileSection _quest, String _axis)
    {
        return _quest.number(_axis, Integer.MIN_VALUE);
    }

    private static Material readBlock(FileSection _quest)
    {
        Material material = Material.getMaterial(_quest.requiredText(MATERIAL));
        if (material == null || !material.isBlock())
        {
            throw _quest.error(MATERIAL, "is not a block");
        }
        return material;
    }
}
