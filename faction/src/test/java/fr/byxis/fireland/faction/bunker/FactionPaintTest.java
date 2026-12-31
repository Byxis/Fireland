package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.bukkit.DyeColor;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FactionPaintTest
{
    @ParameterizedTest
    @CsvSource({
            "minecraft:light_gray_wool, minecraft:blue_wool",
            "minecraft:red_wool, minecraft:blue_wool",
            "minecraft:light_gray_carpet, minecraft:blue_carpet",
            "minecraft:red_carpet, minecraft:blue_carpet",
            "minecraft:light_gray_banner, minecraft:blue_banner",
            "minecraft:light_gray_wall_banner, minecraft:blue_wall_banner"})
    void paintsTheLightGrayAndTheRedOfTheBuilders(String _block, String _painted)
    {
        assertEquals(Optional.of(_painted), FactionPaint.repaint(_block, DyeColor.BLUE));
    }

    @ParameterizedTest
    @CsvSource({
            "minecraft:white_wool",
            "minecraft:gray_carpet",
            "minecraft:light_gray_concrete",
            "minecraft:red_terracotta",
            "minecraft:red_stained_glass",
            "minecraft:redstone_block"})
    void leavesTheOtherBlocks(String _block)
    {
        assertEquals(Optional.empty(), FactionPaint.repaint(_block, DyeColor.BLUE));
    }
}
