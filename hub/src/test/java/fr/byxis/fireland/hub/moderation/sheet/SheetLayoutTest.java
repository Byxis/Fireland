package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SheetLayoutTest
{
    @ParameterizedTest
    @CsvSource({"0, 9", "26, 35", "27, 0", "35, 8", "36, 39", "39, 36", "40, 40"})
    void showsTheInventoryInTheOrderOfTheGame(int _slot, int _inventorySlot)
    {
        assertEquals(_inventorySlot, SheetLayout.inventorySlot(_slot).orElseThrow());
    }

    @Test
    void showsEachSlotOnce()
    {
        assertEquals(SheetLayout.INVENTORY_SIZE, IntStream.range(0, SheetLayout.INVENTORY_SIZE)
                .map(slot -> SheetLayout.inventorySlot(slot).orElseThrow()).distinct().count());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 41, 53})
    void theOtherSlotsAreButtons(int _slot)
    {
        assertTrue(SheetLayout.inventorySlot(_slot).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"0, 64", "40, 64", "36, 0", "38, 0", "39, 1"})
    void aSlotOfTheArmorOnlyAcceptsItsPiece(int _inventorySlot, int _limit)
    {
        ItemStack hat = ItemStack.of(Material.STONE);
        hat.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD));

        assertEquals(_limit, SheetLayout.limitOf(_inventorySlot, hat));
    }
}
