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
    COMBAT_VICTIM_LEVEL("combat.victim-level"),
    /** One firearm too many goes to the rest of the inventory. */
    TOO_MANY_FIREARMS("combat.too-many-firearms"),
    /** The battery of the lamp is empty. */
    LAMP_EMPTY("equipment.lamp-empty"),
    /** No parachute opens here. */
    PARACHUTE_FORBIDDEN("equipment.parachute-forbidden"),
    /** The parachute was used too many times. */
    PARACHUTE_BROKEN("equipment.parachute-broken"),
    /** Where the player is. */
    COMPASS_OWN_POSITION("equipment.compass-own-position"),
    /** Where a member of the faction is. */
    COMPASS_POSITION("equipment.compass-position"),
    /** The player caught an infection. */
    INFECTED("infection.infected"),
    /** The large title of a new infection. */
    INFECTED_TITLE("infection.infected-title"),
    /** The vaccine made the infection worse. */
    INFECTION_WORSE("infection.worse"),
    /** The infection kills the player. */
    INFECTION_FATAL("infection.fatal"),
    /** The infection is healed. */
    CURED("infection.cured"),
    /** The vaccine protects the player. */
    IMMUNE("infection.immune"),
    /** The staff infected a player. */
    INFECTION_GIVEN("infection.given"),
    /** The staff healed a player. */
    INFECTION_REMOVED("infection.removed"),
    /** The staff wanted to heal a healthy player. */
    NOT_INFECTED("infection.not-infected"),
    /** The remedy would do nothing, so it is kept. */
    REMEDY_USELESS("remedy.useless"),
    /** The player used a remedy on a friend. */
    REMEDY_GIVEN("remedy.given"),
    /** A friend used a remedy on the player. */
    REMEDY_RECEIVED("remedy.received"),
    /** The stimulant works. */
    STIMULATED("remedy.stimulated"),
    /** The serum gives its strength. */
    SERUM_WORKS("remedy.serum-works"),
    /** The serum infects the player. */
    SERUM_FAILS("remedy.serum-fails"),
    /** The serum kills an infected player. */
    SERUM_FATAL("remedy.serum-fatal"),
    /** A fall broke the leg of the player. */
    LEG_BROKEN("injury.leg-broken"),
    /** The morphine would do nothing, so it is kept. */
    LEG_NOT_BROKEN("injury.not-broken"),
    /** The player healed their own leg. */
    LEG_HEALED("injury.healed"),
    /** The player healed the leg of a friend. */
    FRIEND_HEALED("injury.friend-healed"),
    /** A friend healed the leg of the player. */
    HEALED_BY_FRIEND("injury.healed-by-friend"),
    /** The staff asked for the season. */
    SEASON_CURRENT("season.current"),
    /** The staff changed the season. */
    SEASON_CHANGED("season.changed"),
    /** The player carries more than one backpack, without their belt. */
    BACKPACK_TOO_MANY("backpack.too-many"),
    /** The player carries more than one belt. */
    BACKPACK_TOO_MANY_BELTS("backpack.too-many-belts"),
    /** A backpack cannot go in another one. */
    BACKPACK_INSIDE_ANOTHER("backpack.inside-another"),
    /** A belt only accepts ammunition. */
    BACKPACK_AMMUNITION_ONLY("backpack.ammunition-only"),
    /** A filled backpack cannot go in this inventory. */
    BACKPACK_FILLED("backpack.filled"),
    /** The content could not be read. */
    BACKPACK_UNAVAILABLE("backpack.unavailable"),
    /** How many backpacks a player carries. */
    BACKPACK_COUNT("backpack.count"),
    /** The reader may not look into the backpacks. */
    BACKPACK_REFUSED("backpack.refused"),
    /** The player carries no backpack. */
    BACKPACK_NONE("backpack.none"),
    /** The backpack was never opened, so it is empty. */
    BACKPACK_NEVER_OPENED("backpack.never-opened"),
    /** The health of the player who was clicked. */
    HEALTH("vitals.health");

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
