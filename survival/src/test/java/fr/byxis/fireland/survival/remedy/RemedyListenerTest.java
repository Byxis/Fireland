package fr.byxis.fireland.survival.remedy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.PlayerCuredEvent;
import java.util.List;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RemedyListenerTest
{
    private SurvivalServer m_server;
    private PlayerMock m_anna;
    private PlayerMock m_boris;
    private RemedyListener m_listener;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_anna = m_server.join("Anna");
        m_boris = m_server.join("Boris");
        m_listener = new RemedyListener(m_server.items(),
                new Remedies(m_server.infections(), m_server.rules(), m_server.messages()), player -> true,
                m_server.messages());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void hold(String _remedy)
    {
        m_anna.getInventory().setItemInMainHand(SurvivalServer.item(_remedy, 5));
    }

    private int used()
    {
        return 5 - m_anna.getInventory().getItemInMainHand().getAmount();
    }

    private void click(EquipmentSlot _hand)
    {
        m_listener.onUse(new PlayerInteractEvent(m_anna, Action.RIGHT_CLICK_AIR, m_anna.getInventory().getItem(_hand), null,
                BlockFace.SELF, _hand));
    }

    private void clickOnBoris()
    {
        m_listener.onUseOnFriend(new PlayerInteractEntityEvent(m_anna, m_boris, EquipmentSlot.HAND));
        click(EquipmentSlot.HAND);
    }

    @ParameterizedTest
    @CsvSource({"antidote_syringe, PRIMARY, true", "antidote_syringe, BUBONIC, true", "antidote_syringe, KERATINIC, true",
        "antidote_syringe, NECROPHAGIC, true", "antidote_syringe, BRUTAL, true", "antidote_syringe, MYCELIAL, false",
        "antifungal_syringe, MYCELIAL, true", "antifungal_syringe, PRIMARY, false", "antifungal_syringe, BRUTAL, false"})
    void eachSyringeHealsItsInfections(String _syringe, InfectionKind _kind, boolean _isHealed)
    {
        m_server.infections().infect(m_anna, _kind);
        hold(_syringe);

        click(EquipmentSlot.HAND);

        assertEquals(_isHealed, m_server.infectionOf(m_anna).isEmpty());
        assertEquals(_isHealed ? 1 : 0, used());
        assertEquals(_isHealed, m_server.events().events().getLast() instanceof PlayerCuredEvent);
    }

    @ParameterizedTest
    @CsvSource({"antidote_syringe, PRIMARY, true", "antidote_syringe, MYCELIAL, false", "antifungal_syringe, MYCELIAL, true"})
    void theSameRulesApplyToAFriend(String _syringe, InfectionKind _kind, boolean _isHealed)
    {
        m_server.infections().infect(m_boris, _kind);
        hold(_syringe);

        clickOnBoris();

        assertEquals(_isHealed, m_server.infectionOf(m_boris).isEmpty());
        assertEquals(_isHealed ? 1 : 0, used());
    }

    @Test
    void anInfectedHealerComesFirstUnlessTheySneak()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_server.infections().infect(m_boris, InfectionKind.PRIMARY);
        hold("antidote_syringe");

        m_anna.setSneaking(true);
        clickOnBoris();
        assertEquals(Optional.empty(), m_server.infectionOf(m_boris));
        assertTrue(m_server.infectionOf(m_anna).isPresent());

        m_server.infections().infect(m_boris, InfectionKind.PRIMARY);
        m_anna.setCooldown(m_anna.getInventory().getItemInMainHand().getType(), 0);
        m_anna.setSneaking(false);
        clickOnBoris();

        assertEquals(Optional.empty(), m_server.infectionOf(m_anna));
        assertTrue(m_server.infectionOf(m_boris).isPresent());
    }

    @Test
    void aClickOnAFriendCountsOnce()
    {
        hold("combat_stimulant");

        clickOnBoris();

        assertEquals(1, used());
        assertTrue(m_boris.hasPotionEffect(PotionEffectType.SPEED));
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.SPEED));
    }

    @Test
    void theStimulantLastsTwoMinutesAndHealsForTenSeconds()
    {
        hold("combat_stimulant");

        click(EquipmentSlot.HAND);

        PotionEffect speed = m_anna.getPotionEffect(PotionEffectType.SPEED);
        PotionEffect regeneration = m_anna.getPotionEffect(PotionEffectType.REGENERATION);
        assertEquals(2 * 60 * 20, speed.getDuration());
        assertEquals(0, speed.getAmplifier());
        assertEquals(10 * 20, regeneration.getDuration());
        assertEquals(1, regeneration.getAmplifier());
    }

    @Test
    void aSpectatorUsesNothing()
    {
        m_anna.setGameMode(GameMode.SPECTATOR);
        hold("combat_stimulant");

        clickOnBoris();

        assertEquals(0, used());
        assertFalse(m_boris.hasPotionEffect(PotionEffectType.SPEED));
    }

    @Test
    void theOffHandDoesNotUseTheRemedyOfTheMainHand()
    {
        hold("combat_stimulant");

        click(EquipmentSlot.OFF_HAND);

        assertEquals(0, used());
    }

    @Test
    void aUselessVaccineIsKept()
    {
        hold("prototype_vaccine");
        click(EquipmentSlot.HAND);
        m_anna.setCooldown(m_anna.getInventory().getItemInMainHand().getType(), 0);
        SurvivalServer.read(m_anna);

        click(EquipmentSlot.HAND);

        assertEquals(1, used());
        assertEquals(List.of("remedy.useless"), SurvivalServer.read(m_anna));
    }

    @Test
    void aVaccineMakesAnInfectionWorse()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        hold("prototype_vaccine");

        click(EquipmentSlot.HAND);

        assertEquals(Optional.of(InfectionKind.BUBONIC), m_server.infectionOf(m_anna));
    }

    @Test
    void aSerumKillsAnInfectedPlayerAndNothingElse()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        hold("berserker_serum");

        click(EquipmentSlot.HAND);

        assertTrue(m_anna.isDead());
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.HASTE));
        assertFalse(m_server.infectionOf(m_anna).filter(InfectionKind.BRUTAL::equals).isPresent());
    }

    @ParameterizedTest
    @CsvSource({"0.24, true", "0.25, false"})
    void aSerumGivesStrengthOrTheBrutalInfection(double _dice, boolean _isWorking)
    {
        m_server.throwDice(_dice);
        hold("berserker_serum");

        click(EquipmentSlot.HAND);

        assertEquals(_isWorking, m_anna.hasPotionEffect(PotionEffectType.HASTE));
        assertEquals(_isWorking ? Optional.empty() : Optional.of(InfectionKind.BRUTAL), m_server.infectionOf(m_anna));
    }
}
