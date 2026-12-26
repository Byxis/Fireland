package fr.byxis.fireland.survival.remedy;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.InfectionRules;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * What each remedy does to the player who receives it.
 */
public class Remedies
{
    private static final int SECOND = 20;
    private static final List<PotionEffect> BERSERKER = List.of(
            effect(PotionEffectType.SPEED, 120 * SECOND, 5),
            effect(PotionEffectType.HASTE, 120 * SECOND, 5),
            effect(PotionEffectType.REGENERATION, 20 * SECOND, 5),
            effect(PotionEffectType.RESISTANCE, 40 * SECOND, 2),
            effect(PotionEffectType.WEAKNESS, 120 * SECOND, 2),
            effect(PotionEffectType.NAUSEA, 5 * SECOND, 1),
            effect(PotionEffectType.SLOWNESS, 300 * SECOND, 3),
            effect(PotionEffectType.MINING_FATIGUE, 300 * SECOND, 3),
            effect(PotionEffectType.NIGHT_VISION, 300 * SECOND, 3));
    private static final List<PotionEffect> STIMULANT = List.of(
            effect(PotionEffectType.SPEED, 120 * SECOND, 1),
            effect(PotionEffectType.REGENERATION, 10 * SECOND, 2));

    private final Infections m_infections;
    private final InfectionRules m_rules;
    private final Messages m_messages;

    /**
     * Create the service.
     *
     * @param _infections infects and heals the players
     * @param _rules      the rules of the serum
     * @param _messages   the texts
     */
    public Remedies(Infections _infections, InfectionRules _rules, Messages _messages)
    {
        this.m_infections = _infections;
        this.m_rules = _rules;
        this.m_messages = _messages;
    }

    private static PotionEffect effect(PotionEffectType _type, int _ticks, int _level)
    {
        return new PotionEffect(_type, _ticks, _level - 1, true, false);
    }

    /**
     * Tell if a remedy heals the infection of a player.
     *
     * @param _remedy the remedy
     * @param _player the player
     * @return true only for the right syringe on an infected player
     */
    public boolean isHealing(Remedy _remedy, Player _player)
    {
        return m_infections.find(_player.getUniqueId())
                .filter(infection -> _remedy == (infection.kind() == InfectionKind.MYCELIAL ? Remedy.ANTIFUNGAL : Remedy.ANTIDOTE))
                .isPresent();
    }

    /**
     * Tell if a remedy does something to a player, so that a useless one is not lost.
     *
     * @param _remedy the remedy
     * @param _player the player
     * @return whether to use it
     */
    public boolean isUseful(Remedy _remedy, Player _player)
    {
        return switch (_remedy)
        {
            case ANTIDOTE, ANTIFUNGAL -> isHealing(_remedy, _player);
            case VACCINE -> m_infections.canVaccinate(_player);
            case BERSERKER_SERUM, STIMULANT -> true;
        };
    }

    /**
     * Apply a remedy. Take the item first: a serum can kill, and the player would drop it.
     *
     * @param _remedy the remedy
     * @param _player the player who receives it
     */
    public void apply(Remedy _remedy, Player _player)
    {
        switch (_remedy)
        {
            case ANTIDOTE, ANTIFUNGAL ->
            {
                m_infections.cure(_player);
                m_messages.success(_player, SurvivalMessage.CURED);
            }
            case VACCINE -> m_infections.vaccinate(_player);
            case BERSERKER_SERUM -> applySerum(_player);
            case STIMULANT ->
            {
                _player.addPotionEffects(STIMULANT);
                m_messages.success(_player, SurvivalMessage.STIMULATED);
            }
        }
    }

    private void applySerum(Player _player)
    {
        if (m_infections.isInfected(_player.getUniqueId()))
        {
            m_messages.error(_player, SurvivalMessage.SERUM_FATAL);
            m_infections.kill(_player);
        }
        else if (m_rules.isSerumWorking())
        {
            _player.addPotionEffects(BERSERKER);
            m_messages.success(_player, SurvivalMessage.SERUM_WORKS);
        }
        else
        {
            m_messages.error(_player, SurvivalMessage.SERUM_FAILS);
            m_infections.infect(_player, InfectionKind.BRUTAL);
        }
    }
}
