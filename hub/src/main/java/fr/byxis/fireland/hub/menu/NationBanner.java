package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.progression.nation.Nation;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

/**
 * Draw the banner of a nation.
 */
public final class NationBanner
{
    private NationBanner()
    {
    }

    /**
     * Create the banner.
     *
     * @param _nation the nation
     * @param _name   the name to show
     * @return the banner
     */
    public static ItemStack of(Nation _nation, Component _name)
    {
        ItemStack banner = MenuIcon.of(_nation == Nation.OUTCASTS ? Material.BLACK_BANNER : Material.WHITE_BANNER, _name);
        banner.editMeta(BannerMeta.class, meta -> meta.setPatterns(patternsOf(_nation)));
        return banner;
    }

    private static List<Pattern> patternsOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> List.of(new Pattern(DyeColor.LIGHT_BLUE, PatternType.GRADIENT),
                    new Pattern(DyeColor.WHITE, PatternType.CURLY_BORDER),
                    new Pattern(DyeColor.WHITE, PatternType.CROSS),
                    new Pattern(DyeColor.LIGHT_BLUE, PatternType.CIRCLE),
                    new Pattern(DyeColor.LIGHT_BLUE, PatternType.FLOWER),
                    new Pattern(DyeColor.WHITE, PatternType.TRIANGLE_TOP));
            case OUTCASTS -> List.of(new Pattern(DyeColor.LIGHT_GRAY, PatternType.SMALL_STRIPES),
                    new Pattern(DyeColor.GRAY, PatternType.FLOWER),
                    new Pattern(DyeColor.BLACK, PatternType.CURLY_BORDER),
                    new Pattern(DyeColor.BLACK, PatternType.TRIANGLE_TOP),
                    new Pattern(DyeColor.LIGHT_GRAY, PatternType.SKULL),
                    new Pattern(DyeColor.BLACK, PatternType.CREEPER));
            case NEUTRAL -> List.of();
        };
    }
}
