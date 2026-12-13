package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import java.util.Arrays;
import org.bukkit.permissions.Permissible;

/**
 * A rank of the server, which multiplies the slots of the bank at every level. Only the best rank of a player counts.
 */
public enum BankRank
{
    /** The players without a rank. */
    NONE(null, EconomyMessage.BANK_RANK_NONE),
    /** The first rank. */
    MERCENARY(EconomyPermission.BANK_BONUS_1, EconomyMessage.BANK_RANK_MERCENARY),
    /** The second rank. */
    STRATEGIST(EconomyPermission.BANK_BONUS_2, EconomyMessage.BANK_RANK_STRATEGIST),
    /** The best rank. */
    VETERAN(EconomyPermission.BANK_BONUS_3, EconomyMessage.BANK_RANK_VETERAN);

    private final EconomyPermission m_permission;
    private final MessageKey m_title;

    BankRank(EconomyPermission _permission, MessageKey _title)
    {
        this.m_permission = _permission;
        this.m_title = _title;
    }

    /**
     * Find the best rank of a player.
     *
     * @param _player the player
     * @return the rank
     */
    public static BankRank of(Permissible _player)
    {
        return Arrays.stream(values())
                .filter(rank -> rank.m_permission != null && rank.m_permission.isGivenTo(_player))
                .reduce(NONE, (worse, better) -> better);
    }

    /**
     * Count the slots of a bank with this rank.
     *
     * @param _level the level of the bank
     * @return the slots, in all the chests
     */
    public int slots(BankLevel _level)
    {
        return _level.slots() * (ordinal() + 1);
    }

    /**
     * Get the text that names this rank.
     *
     * @return the text
     */
    public MessageKey title()
    {
        return m_title;
    }
}
