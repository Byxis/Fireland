package fr.byxis.fireland.faction.bunker;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.DyeColor;

/**
 * Tell which blocks of a schematic take the color of the faction: the wool, the carpets and the banners that the builders
 * made light gray or red.
 */
final class FactionPaint
{
    private static final Pattern PAINTABLE = Pattern.compile("minecraft:(?:light_gray|red)_(wool|carpet|wall_banner|banner)");

    private FactionPaint()
    {
    }

    /**
     * Find the block that replaces another one.
     *
     * @param _block the identifier of the block of the schematic, such as {@code minecraft:red_wool}
     * @param _color the color of the faction
     * @return the block of this color, or empty if the block stays as it is
     */
    static Optional<String> repaint(String _block, DyeColor _color)
    {
        Matcher block = PAINTABLE.matcher(_block);
        return block.matches()
                ? Optional.of("minecraft:" + _color.name().toLowerCase(Locale.ROOT) + "_" + block.group(1))
                : Optional.empty();
    }
}
