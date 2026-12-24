package fr.byxis.fireland.survival.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import fr.byxis.fireland.survival.equipment.Durability;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.InfectionSettings;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MasksTest
{
    private final List<Player> m_smoke = new ArrayList<>();
    private SurvivalServer m_server;
    private PlayerMock m_anna;
    private PlayerInventory m_inventory;
    private MaskListener m_listener;
    private MaskTask m_task;
    private SporeTask m_spores;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_anna = m_server.join("Anna");
        m_inventory = m_anna.getInventory();
        Masks masks = new Masks(m_server.items(),
                InfectionSettings.from(SurvivalServer.shippedFile("infections.yml")).maskWear(), player -> false);
        m_listener = new MaskListener(masks, m_server.infections());
        m_task = new MaskTask(masks, m_server.infections());
        m_spores = new SporeTask(new SporeCloud(), masks, m_server.infections(), m_smoke::add, 1);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void click(EquipmentSlot _hand)
    {
        m_listener.onPutOn(new PlayerInteractEvent(m_anna, Action.RIGHT_CLICK_AIR, m_inventory.getItem(_hand), null,
                BlockFace.SELF, _hand));
    }

    private EntityDamageEvent poison()
    {
        EntityDamageEvent damage = new EntityDamageEvent(m_anna, EntityDamageEvent.DamageCause.POISON,
                DamageSource.builder(DamageType.MAGIC).build(), 1);
        m_listener.onPoison(damage);
        return damage;
    }

    private void placeBlossom()
    {
        Location place = m_anna.getLocation().add(3, 5, 0);
        place.getChunk().load();
        place.getBlock().setType(Material.SPORE_BLOSSOM);
    }

    @ParameterizedTest
    @EnumSource(names = {"HAND", "OFF_HAND"})
    void exchangesTheMaskAndTheHelmetWithAFullInventory(EquipmentSlot _hand)
    {
        for (int slot = 0; slot < 36; slot++)
        {
            m_inventory.setItem(slot, ItemStack.of(Material.STONE, 64));
        }
        m_inventory.setHelmet(ItemStack.of(Material.IRON_HELMET));
        m_inventory.setItem(_hand, SurvivalServer.item("gas_mask", 1));

        click(_hand);

        assertEquals(Material.BROWN_DYE, m_inventory.getHelmet().getType());
        assertEquals(Material.IRON_HELMET, m_inventory.getItem(_hand).getType());
    }

    @Test
    void aSpectatorPutsNoMaskOn()
    {
        m_anna.setGameMode(GameMode.SPECTATOR);
        m_inventory.setItemInMainHand(SurvivalServer.item("gas_mask", 1));

        click(EquipmentSlot.HAND);

        assertFalse(m_inventory.getItemInMainHand().isEmpty());
    }

    @Test
    void takesOneMaskOfAStack()
    {
        m_inventory.setHelmet(ItemStack.of(Material.IRON_HELMET));
        m_inventory.setItemInMainHand(SurvivalServer.item("gas_mask", 3));

        click(EquipmentSlot.HAND);

        assertEquals(1, m_inventory.getHelmet().getAmount());
        assertEquals(2, m_inventory.getItemInMainHand().getAmount());
        assertTrue(m_inventory.contains(Material.IRON_HELMET));
    }

    @Test
    void replacesOnlyAMaskThatIsWornOut()
    {
        ItemStack worn = SurvivalServer.item("gas_mask", 1);
        Durability.set(worn, 1);
        m_inventory.setHelmet(worn);
        m_inventory.setItemInMainHand(SurvivalServer.item("gas_mask", 1));

        click(EquipmentSlot.HAND);
        assertEquals(1, Durability.of(m_inventory.getHelmet()));
        Durability.set(worn, 0);
        m_inventory.setHelmet(worn);
        click(EquipmentSlot.HAND);

        assertEquals(Durability.FULL, Durability.of(m_inventory.getHelmet()));
    }

    @Test
    void aGasMaskStopsThePoisonAndWearsOut()
    {
        assertFalse(poison().isCancelled());
        m_inventory.setHelmet(SurvivalServer.item("gas_mask", 1));

        assertTrue(poison().isCancelled());
        assertEquals(99.8, Durability.of(m_inventory.getHelmet()), 1e-9);
    }

    @Test
    void aGasMaskDoesNotStopThePoisonOfAnInfection()
    {
        m_inventory.setHelmet(SurvivalServer.item("gas_mask", 1));
        m_server.infections().infect(m_anna, InfectionKind.MYCELIAL);

        assertFalse(poison().isCancelled());
    }

    @Test
    void theSporesHurtAndInfect()
    {
        placeBlossom();

        m_spores.run(List.of(m_anna));

        assertEquals(19, m_anna.getHealth());
        assertEquals(Optional.of(InfectionKind.MYCELIAL), m_server.infectionOf(m_anna));
    }

    @Test
    void theSmokeIsShownInTheSporesEvenToAnInfectedPlayer()
    {
        m_spores.run(List.of(m_anna));
        assertEquals(List.of(), m_smoke);
        placeBlossom();
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);

        m_spores.run(List.of(m_anna));

        assertEquals(List.of(m_anna), m_smoke);
        assertEquals(20, m_anna.getHealth());
    }

    @ParameterizedTest
    @CsvSource({"100, 20", "0, 19"})
    void aGasMaskHidesTheSmokeEvenWornOut(double _durability, double _health)
    {
        placeBlossom();
        ItemStack mask = SurvivalServer.item("gas_mask", 1);
        Durability.set(mask, _durability);
        m_inventory.setHelmet(mask);

        m_spores.run(List.of(m_anna));

        assertEquals(List.of(), m_smoke);
        assertEquals(_health, m_anna.getHealth());
    }

    @Test
    void aGasMaskWearsOutInTheSpores()
    {
        placeBlossom();
        m_inventory.setHelmet(SurvivalServer.item("gas_mask", 1));

        m_spores.run(List.of(m_anna));

        assertEquals(20, m_anna.getHealth());
        assertEquals(99.8, Durability.of(m_inventory.getHelmet()), 1e-9);
    }

    @Test
    void aNewGasMaskLasts500SecondsInTheSpores()
    {
        placeBlossom();
        m_inventory.setHelmet(SurvivalServer.item("gas_mask", 1));

        for (int second = 0; second < 499; second++)
        {
            m_spores.run(List.of(m_anna));
        }

        assertEquals(20, m_anna.getHealth());
        assertEquals(0.2, Durability.of(m_inventory.getHelmet()), 1e-9);
    }

    @Test
    void aNetheriteHelmetProtectsForever()
    {
        placeBlossom();
        m_inventory.setHelmet(ItemStack.of(Material.NETHERITE_HELMET));

        m_spores.run(List.of(m_anna));

        assertEquals(20, m_anna.getHealth());
        assertEquals(ItemStack.of(Material.NETHERITE_HELMET), m_inventory.getHelmet());
    }

    @Test
    void theGogglesGiveNightVisionUntilTheyAreRemoved()
    {
        m_inventory.setHelmet(SurvivalServer.item("night_vision_goggles", 1));

        m_task.run(List.of(m_anna));
        assertTrue(m_anna.hasPotionEffect(PotionEffectType.NIGHT_VISION));
        assertEquals(99.9, Durability.of(m_inventory.getHelmet()), 1e-9);
        m_inventory.setHelmet(null);
        m_task.run(List.of(m_anna));

        assertFalse(m_anna.hasPotionEffect(PotionEffectType.NIGHT_VISION));
    }

    @Test
    void keepsTheNightVisionThatComesFromElsewhere()
    {
        m_anna.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 6000, 2));

        m_task.run(List.of(m_anna));

        assertTrue(m_anna.hasPotionEffect(PotionEffectType.NIGHT_VISION));
    }

    @ParameterizedTest
    @CsvSource({"100, 0", "75.2, 0", "75, 1", "50, 2", "25, 3", "0.2, 3", "0, 4"})
    void theImageShowsHowWornOutTheGasMaskIs(double _durability, int _cracks)
    {
        assertEquals(Key.key("fireland", "misc/gas_mask_" + _cracks), MaskView.imageAt(_durability));
        assertTrue(Files.exists(Path.of("..", "resource-pack", "assets", "fireland", "textures", "misc",
                "gas_mask_" + _cracks + ".png")));
    }

    @Test
    void aPlayerWithoutTheResourcePackSeesNoGasMask()
    {
        m_inventory.setHelmet(SurvivalServer.item("gas_mask", 1));

        m_task.run(List.of(m_anna));

        assertFalse(m_inventory.getHelmet().hasData(DataComponentTypes.EQUIPPABLE));
    }
}
