package fr.byxis.fireland.survival;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the survival module.
 */
public enum SurvivalMessage implements MessageKey
{
    /** The gauge is empty. */
    THIRSTY("thirst.thirsty"),
    /** A bottle was purified for free. */
    PURIFIED("thirst.purified"),
    /** The next free purification is ready. */
    PURIFICATION_READY("thirst.purification-ready"),
    /** The staff changed the thirst of a player. */
    THIRST_CHANGED("thirst.changed"),
    /** The player enters combat. */
    COMBAT_STARTED("combat.started"),
    /** The time left in combat. */
    COMBAT_BAR("combat.bar"),
    /** The player is no longer in combat. */
    COMBAT_ENDED("combat.ended"),
    /** A player left the server during a combat, and died. */
    COMBAT_FLED("combat.fled"),
    /** The level of the attacker is too low to fight. */
    COMBAT_ATTACKER_LEVEL("combat.attacker-level"),
    /** The level of the victim is too low to fight. */
    COMBAT_VICTIM_LEVEL("combat.victim-level");

    private final String m_path;

    SurvivalMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
