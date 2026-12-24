package fr.byxis.fireland.trade.skin;

import java.time.Instant;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What the shop of the skins sells now, and what it will sell next.
 *
 * @param skins    every skin, sorted by name
 * @param startsAt when the next rotation replaces the skins on sale, or null if it has no date yet
 */
public record SkinRotation(List<Skin> skins, @Nullable Instant startsAt)
{
    /**
     * Create the rotation.
     *
     * @param skins    every skin, sorted by name
     * @param startsAt when the next rotation replaces the skins on sale, or null if it has no date yet
     */
    public SkinRotation
    {
        skins = List.copyOf(skins);
    }

    /**
     * Count the skins that the players can buy.
     *
     * @return how many there are
     */
    public long countOnSale()
    {
        return skins.stream().filter(Skin::isOnSale).count();
    }

    /**
     * Count the skins of the next rotation.
     *
     * @return how many there are
     */
    public long countNext()
    {
        return skins.stream().filter(Skin::isNext).count();
    }
}
