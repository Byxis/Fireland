package fr.byxis.fireland.economy.bank;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * What a player owns.
 *
 * @param player the player
 * @param pocket the money on them
 * @param bank   the money in their bank
 */
public record Wealth(UUID player, BigDecimal pocket, BigDecimal bank)
{
    /**
     * Add the pocket and the bank.
     *
     * @return the total
     */
    public BigDecimal total()
    {
        return pocket.add(bank);
    }
}
