package fr.byxis.fireland.survival.injury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.CustomItemProvider;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MorphineListenerTest
{
    private static final int AMOUNT = 5;
    private static final String MORPHINE = "morphine_syringe";

    private InjuryFixture m_fixture;
    private PlayerMock m_anna;
    private PlayerMock m_boris;
    private MorphineListener m_listener;

    @BeforeEach
    void setUp()
    {
        m_fixture = new InjuryFixture();
        m_anna = m_fixture.join("Anna");
        m_boris = m_fixture.join("Boris");
        ItemCatalog items = new ItemCatalog(Map.of(MORPHINE, ItemCategory.MEDICINE), List.of(new CustomItemProvider(
                Map.of(MORPHINE, new CustomItem(Material.WHEAT_SEEDS, 0, 64, Component.text(MORPHINE), List.of())),
                Logger.getLogger("test"))));
        m_listener = new MorphineListener(items, m_fixture.injuries(), m_fixture.messages());
        m_anna.getInventory().setItemInMainHand(items.create(MORPHINE, AMOUNT).orElseThrow());
    }

    @AfterEach
    void tearDown()
    {
        m_fixture.close();
    }

    private void breakLeg(PlayerMock _player)
    {
        m_fixture.injuries().breakLeg(_player);
        InjuryFixture.read(_player);
    }

    private int used()
    {
        return AMOUNT - m_anna.getInventory().getItemInMainHand().getAmount();
    }

    private PlayerInteractEvent click(EquipmentSlot _hand, Action _action)
    {
        PlayerInteractEvent event = new PlayerInteractEvent(m_anna, _action, m_anna.getInventory().getItem(_hand), null,
                BlockFace.SELF, _hand);
        m_listener.onUse(event);
        return event;
    }

    private void clickOn(Player _friend)
    {
        m_listener.onUseOnFriend(new PlayerInteractEntityEvent(m_anna, _friend, EquipmentSlot.HAND));
        click(EquipmentSlot.HAND, Action.RIGHT_CLICK_AIR);
    }

    @Test
    void healsOneselfWithoutPlantingTheSyringe()
    {
        breakLeg(m_anna);

        PlayerInteractEvent event = click(EquipmentSlot.HAND, Action.RIGHT_CLICK_AIR);

        assertFalse(m_fixture.isLegBroken(m_anna));
        assertEquals(1, used());
        assertEquals(Event.Result.DENY, event.useItemInHand());
        assertEquals(List.of("injury.healed"), InjuryFixture.read(m_anna));
    }

    @Test
    void keepsTheMorphineWhenNoLegIsBroken()
    {
        click(EquipmentSlot.HAND, Action.RIGHT_CLICK_AIR);

        assertEquals(0, used());
        assertEquals(List.of("injury.not-broken"), InjuryFixture.read(m_anna));
    }

    @Test
    void healsAFriendAndCountsTheTwoClicksOfTheGameOnce()
    {
        breakLeg(m_boris);

        clickOn(m_boris);

        assertFalse(m_fixture.isLegBroken(m_boris));
        assertEquals(1, used());
        assertEquals(List.of("injury.friend-healed"), InjuryFixture.read(m_anna));
        assertEquals(List.of("injury.healed-by-friend"), InjuryFixture.read(m_boris));
    }

    @Test
    void anInjuredHealerComesFirst()
    {
        breakLeg(m_anna);
        breakLeg(m_boris);

        clickOn(m_boris);

        assertFalse(m_fixture.isLegBroken(m_anna));
        assertTrue(m_fixture.isLegBroken(m_boris));
    }

    @Test
    void anInjuredHealerWhoSneaksHealsTheFriend()
    {
        breakLeg(m_anna);
        breakLeg(m_boris);
        m_anna.setSneaking(true);

        clickOn(m_boris);

        assertTrue(m_fixture.isLegBroken(m_anna));
        assertFalse(m_fixture.isLegBroken(m_boris));
        assertEquals(1, used());
    }

    @Test
    void theOtherHandAndTheLeftClickDoNothing()
    {
        breakLeg(m_anna);

        click(EquipmentSlot.OFF_HAND, Action.RIGHT_CLICK_AIR);
        click(EquipmentSlot.HAND, Action.LEFT_CLICK_AIR);

        assertTrue(m_fixture.isLegBroken(m_anna));
    }

    @Test
    void ordinarySeedsDoNothing()
    {
        breakLeg(m_anna);
        m_anna.getInventory().setItemInMainHand(ItemStack.of(Material.WHEAT_SEEDS, AMOUNT));

        PlayerInteractEvent event = click(EquipmentSlot.HAND, Action.RIGHT_CLICK_AIR);

        assertTrue(m_fixture.isLegBroken(m_anna));
        assertEquals(Event.Result.DEFAULT, event.useItemInHand());
    }

    @Test
    void creativeKeepsTheMorphine()
    {
        breakLeg(m_boris);
        m_anna.setGameMode(GameMode.CREATIVE);

        clickOn(m_boris);

        assertFalse(m_fixture.isLegBroken(m_boris));
        assertEquals(0, used());
    }

    @Test
    void aSpectatorUsesNothing()
    {
        breakLeg(m_anna);
        breakLeg(m_boris);
        m_anna.setGameMode(GameMode.SPECTATOR);

        clickOn(m_boris);

        assertTrue(m_fixture.isLegBroken(m_anna));
        assertTrue(m_fixture.isLegBroken(m_boris));
        assertEquals(0, used());
    }

    @Test
    void aCharacterOfAnotherPluginIsLeftAlone()
    {
        PlayerMock character = m_fixture.server().addPlayer("Guard");

        m_listener.onUseOnFriend(new PlayerInteractEntityEvent(m_anna, character, EquipmentSlot.HAND));

        assertEquals(0, used());
        assertEquals(List.of(), InjuryFixture.read(m_anna));
    }
}
