package fr.byxis.fireland.faction;

import fr.byxis.fireland.common.config.FileSection;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The prices and the limits of the factions, read from {@code factions.yml}.
 */
public final class FactionRules
{
    private static final String NAME = "factions.yml";
    private static final String CREATION_PRICE = "creation-price";
    private static final String PLAYER_LEVEL = "player-level";
    private static final String INVITATION = "invitation-minutes";
    private static final String BOUNTY = "bounty";
    private static final String DAYS = "days";
    private static final String FORMER_ALLY_DAYS = "former-ally-days";
    private static final String LEVELS = "levels";
    private static final String MEMBERS = "members";
    private static final String MONEY = "money";
    private static final String PERKS = "perks";
    private static final String PRICE = "price";
    private static final String LEVEL = "level";
    private static final String SKIN_PERMISSION = "skin-permission";

    private final int m_creationPrice;
    private final int m_playerLevel;
    private final Duration m_invitation;
    private final Duration m_bounty;
    private final Duration m_formerAlly;
    private final String m_skinPermission;
    private final List<FactionLevel> m_levels;
    private final Map<Perk, PerkOffer> m_perks;

    private FactionRules(FileSection _file)
    {
        _file.allowOnly(CREATION_PRICE, PLAYER_LEVEL, INVITATION, BOUNTY, SKIN_PERMISSION, LEVELS,
                PERKS);
        this.m_creationPrice = _file.number(CREATION_PRICE, 1);
        this.m_playerLevel = _file.number(PLAYER_LEVEL, 0);
        this.m_invitation = Duration.ofMinutes(_file.number(INVITATION, 1));
        FileSection bounty = _file.section(BOUNTY);
        bounty.allowOnly(DAYS, FORMER_ALLY_DAYS);
        this.m_bounty = Duration.ofDays(bounty.number(DAYS, 1));
        this.m_formerAlly = Duration.ofDays(bounty.number(FORMER_ALLY_DAYS, 0));
        this.m_skinPermission = _file.requiredText(SKIN_PERMISSION);
        this.m_levels = readLevels(_file.section(LEVELS));
        this.m_perks = readPerks(_file.section(PERKS));
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the rules
     * @throws IllegalStateException if a value is not valid
     */
    public static FactionRules load(Path _folder, ClassLoader _resources)
    {
        return new FactionRules(FileSection.load(_folder, NAME, _resources));
    }

    /**
     * Get what a player pays to create a faction.
     *
     * @return the money
     */
    public int creationPrice()
    {
        return m_creationPrice;
    }

    /**
     * Get the level that a player needs to create or to join a faction.
     *
     * @return the level
     */
    public int playerLevel()
    {
        return m_playerLevel;
    }

    /**
     * Get how long an invitation is valid.
     *
     * @return the duration
     */
    public Duration invitation()
    {
        return m_invitation;
    }

    /**
     * Get how long a bounty lasts after its last raise.
     *
     * @return the duration
     */
    public Duration bounty()
    {
        return m_bounty;
    }

    /**
     * Get how long two players who left each other still count as allies, for the bounties.
     *
     * @return the duration
     */
    public Duration formerAlly()
    {
        return m_formerAlly;
    }

    /**
     * Get the permission of the faction skins.
     *
     * @return the permission that the perk of the skins gives
     */
    public String skinPermission()
    {
        return m_skinPermission;
    }

    /**
     * Get what the level of a faction allows.
     *
     * @param _faction the faction
     * @return its level
     */
    public FactionLevel levelOf(Faction _faction)
    {
        return m_levels.get(Math.min(_faction.level(), m_levels.size() - 1));
    }

    /**
     * Get what a level allows.
     *
     * @param _number the level, from 0
     * @return the level, or empty if the file does not have it
     */
    public Optional<FactionLevel> level(int _number)
    {
        return _number < m_levels.size() ? Optional.of(m_levels.get(_number)) : Optional.empty();
    }

    /**
     * Get what the next level of a faction allows.
     *
     * @param _faction the faction
     * @return the next level, or empty at the last one
     */
    public Optional<FactionLevel> nextLevelOf(Faction _faction)
    {
        return level(_faction.level() + 1);
    }

    /**
     * Tell whether a faction has no place left.
     *
     * @param _faction the faction
     * @return true if nobody can join
     */
    public boolean isFull(Faction _faction)
    {
        return _faction.members().size() >= levelOf(_faction).members();
    }

    /**
     * Get what a perk asks.
     *
     * @param _perk the perk
     * @return the price and the level
     */
    public PerkOffer offer(Perk _perk)
    {
        return m_perks.get(_perk);
    }

    private static List<FactionLevel> readLevels(FileSection _levels)
    {
        List<FactionLevel> levels = new ArrayList<>();
        FactionLevel previous = new FactionLevel(0, 0);
        for (int number : _levels.numberedKeys(0, Short.MAX_VALUE))
        {
            String key = String.valueOf(number);
            _levels.check(number == levels.size(), key, "must follow the previous level");
            FileSection values = _levels.section(key);
            values.allowOnly(MEMBERS, MONEY);
            previous = new FactionLevel(values.number(MEMBERS, previous.members() + 1),
                    values.number(MONEY, previous.money() + 1));
            levels.add(previous);
        }
        return Collections.unmodifiableList(levels);
    }

    private Map<Perk, PerkOffer> readPerks(FileSection _perks)
    {
        _perks.allowOnly(Arrays.stream(Perk.values()).map(Perk::id).toArray(String[]::new));
        Map<Perk, PerkOffer> perks = new EnumMap<>(Perk.class);
        for (Perk perk : Perk.values())
        {
            FileSection values = _perks.section(perk.id());
            values.allowOnly(PRICE, LEVEL);
            int level = values.number(LEVEL, 0, m_levels.size() - 1);
            int price = values.number(PRICE, 0);
            values.check(price <= m_levels.get(level).money(), PRICE,
                    "must not exceed what the treasury holds at the level " + level);
            perks.put(perk, new PerkOffer(price, level));
        }
        return perks;
    }
}
