package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class MenuIconTest
{
    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aLineWithoutAColorIsGray()
    {
        ItemStack icon = MenuIcon.of(Material.STONE, Component.text("Buy"), Component.text("Plain"),
                Component.text("Warning", NamedTextColor.RED));

        assertEquals(List.of(NamedTextColor.GRAY, NamedTextColor.RED),
                icon.lore().stream().map(Component::color).toList());
    }
}
