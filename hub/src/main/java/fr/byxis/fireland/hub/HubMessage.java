package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the hub module.
 */
public enum HubMessage implements MessageKey
{
    /** The link of the Discord server. */
    DISCORD_INVITATION("discord.invitation"),
    /** The title of the main menu. */
    MENU_TITLE("main-menu.title"),
    /** The button of the daily quests. */
    MENU_QUESTS("main-menu.quests"),
    /** The button of the boosters. */
    MENU_BOOSTERS("main-menu.boosters"),
    /** The button of the auctions. */
    MENU_AUCTIONS("main-menu.auctions"),
    /** The button of the nests. */
    MENU_NESTS("main-menu.nests"),
    /** The button of the list of the survivors. */
    MENU_SURVIVORS("main-menu.survivors"),
    /** The button of the faction. */
    MENU_FACTION("main-menu.faction"),
    /** The button of the levels. */
    MENU_LEVEL("main-menu.level"),
    /** The title of the own profile. */
    PROFILE_TITLE("profile.title"),
    /** The title of the profile of another survivor. */
    PROFILE_OTHER_TITLE("profile.other-title"),
    /** The name of a survivor. */
    PROFILE_NAME("profile.name"),
    /** The level of a survivor. */
    PROFILE_LEVEL("profile.level"),
    /** The level, written on the card. */
    PROFILE_CARD_LEVEL("profile.card-level"),
    /** The state, written on the profile. */
    PROFILE_CARD_STATE("profile.card-nation.state"),
    /** The outcasts, written on the profile. */
    PROFILE_CARD_OUTCASTS("profile.card-nation.outcasts"),
    /** The neutrals, written on the profile. */
    PROFILE_CARD_NEUTRAL("profile.card-nation.neutral"),
    /** The nation of a survivor. */
    PROFILE_NATION("profile.nation"),
    /** The rank of a survivor in the nation. */
    PROFILE_RANK("profile.rank"),
    /** The faction of a survivor. */
    PROFILE_FACTION("profile.faction"),
    /** The survivor has no faction. */
    PROFILE_NO_FACTION("profile.no-faction"),
    /** When the survivor came. */
    PROFILE_JOINED("profile.joined"),
    /** The money offered for a survivor. */
    PROFILE_BOUNTY("profile.bounty"),
    /** When the bounty ends. */
    PROFILE_BOUNTY_END("profile.bounty-end"),
    /** The survivor is away. */
    PROFILE_OFFLINE("profile.offline"),
    /** The button of a bounty. */
    PROFILE_OFFER("profile.offer"),
    /** The click opens the rewards. */
    PROFILE_OPEN_LEVELS("profile.open-levels"),
    /** The click changes the nation. */
    PROFILE_CHOOSE_NATION("profile.choose-nation"),
    /** The click opens the faction. */
    PROFILE_OPEN_FACTION("profile.open-faction"),
    /** The button of the other survivors. */
    PROFILE_SURVIVORS("profile.survivors"),
    /** The profile cannot be read. */
    PROFILE_UNAVAILABLE("profile.unavailable"),
    /** The title of the list of the survivors. */
    SURVIVORS_TITLE("survivors.title"),
    /** Nobody is in the list. */
    SURVIVORS_EMPTY("survivors.empty"),
    /** The title of the sidebar. */
    SIDEBAR_TITLE("sidebar.title"),
    /** The line of the money and the tokens. */
    SIDEBAR_MONEY("sidebar.money"),
    /** The line of the bank. */
    SIDEBAR_BANK("sidebar.bank"),
    /** The line of the health. */
    SIDEBAR_STATE("sidebar.state"),
    /** The player is infected. */
    SIDEBAR_INFECTED("sidebar.infected"),
    /** A vaccine protects the player, with the time left. */
    SIDEBAR_VACCINATED("sidebar.vaccinated"),
    /** The player is thirsty. */
    SIDEBAR_THIRSTY("sidebar.thirsty"),
    /** The player is hungry. */
    SIDEBAR_HUNGRY("sidebar.hungry"),
    /** The player suffers from nothing. */
    SIDEBAR_HEALTHY("sidebar.healthy"),
    /** The line of the stealth. */
    SIDEBAR_STEALTH("sidebar.stealth"),
    /** The player has a bounty. */
    SIDEBAR_WANTED("sidebar.wanted"),
    /** The line of the rank and the level. */
    SIDEBAR_LEVEL("sidebar.level"),
    /** The sidebar is shown again. */
    SIDEBAR_SHOWN("sidebar.shown"),
    /** The sidebar is hidden. */
    SIDEBAR_HIDDEN("sidebar.hidden"),
    /** The title of the choice of the language. */
    WELCOME_LANGUAGE_TITLE("welcome.language.title"),
    /** The choice of the language. */
    WELCOME_LANGUAGE("welcome.language.text"),
    /** The title of the rules. */
    WELCOME_RULES_TITLE("welcome.rules.title"),
    /** The title of the question about the age. */
    WELCOME_AGE_TITLE("welcome.age.title"),
    /** The question about the age. */
    WELCOME_AGE("welcome.age.text"),
    /** What happens to a player who is too young. */
    WELCOME_AGE_WARNING("welcome.age.warning"),
    /** The staff unblocked a player. */
    AGE_UNBLOCKED("age.unblocked"),
    /** The player to unblock is not blocked. */
    AGE_NOT_BLOCKED("age.not-blocked"),
    /** The database cannot be used. */
    AGE_UNAVAILABLE("age.unavailable"),
    /** The player chose a language. */
    LANGUAGE_CHANGED("language.changed"),
    /** The game of the player decides the language again. */
    LANGUAGE_AUTOMATIC("language.automatic"),
    /** The server restarts in some time. */
    RESTART_ANNOUNCED("restart.announced"),
    /** The title of the bar that shows the time left. */
    RESTART_BAR("restart.bar"),
    /** The planned restart is cancelled. */
    RESTART_CANCELLED("restart.cancelled"),
    /** There is no restart to cancel. */
    RESTART_NOT_PLANNED("restart.not-planned"),
    /** Why the players are disconnected at the end. */
    RESTART_KICK("restart.kick"),
    /** The night vision is on. */
    VISION_ON("staff.vision.enabled"),
    /** The night vision is off. */
    VISION_OFF("staff.vision.disabled"),
    /** The speed of the flight changed. */
    FLY_CHANGED("staff.fly.changed"),
    /** The player cannot fly. */
    FLY_NOT_ALLOWED("staff.fly.not-allowed"),
    /** The item has a new name. */
    RENAME_DONE("staff.rename.done"),
    /** The item has its original name again. */
    RENAME_RESET("staff.rename.reset"),
    /** There is no item to rename. */
    RENAME_EMPTY_HAND("staff.rename.empty-hand"),
    /** The items are grouped. */
    STACK_DONE("staff.stack.done"),
    /** There is nothing to group. */
    STACK_NOTHING("staff.stack.nothing"),
    /** The moderator is in the staff mode. */
    STAFF_MODE_ENTERED("staff.mode.entered"),
    /** The moderator is back in the game. */
    STAFF_MODE_LEFT("staff.mode.left"),
    /** The line above the hotbar of a moderator who watches nobody. */
    STAFF_BAR_MODE("staff.bar.mode"),
    /** The line above the hotbar of a moderator who watches a player. */
    STAFF_BAR_WATCHING("staff.bar.watching"),
    /** The part of the line about the combat. */
    STAFF_BAR_COMBAT("staff.bar.combat"),
    /** The watched player holds nothing. */
    STAFF_BAR_EMPTY_HAND("staff.bar.empty-hand"),
    /** The moderator watches a player. */
    STAFF_MODE_WATCHING("staff.mode.watching"),
    /** The watched player disconnected. */
    STAFF_MODE_WATCHED_LEFT("staff.mode.watched-left"),
    /** A moderator cannot watch themselves. */
    STAFF_MODE_SELF("staff.mode.self"),
    /** The moderator is not in the staff mode. */
    STAFF_MODE_OUTSIDE("staff.mode.outside"),
    /** The moderator is dead. */
    STAFF_MODE_DEAD("staff.mode.dead"),
    /** Another plugin keeps the game mode of the moderator. */
    STAFF_MODE_REFUSED("staff.mode.refused"),
    /** The place to come back to does not exist any more. */
    STAFF_MODE_PLACE_LOST("staff.mode.place-lost"),
    /** The game refuses every way back. */
    STAFF_MODE_STUCK("staff.mode.stuck"),
    /** The game mode cannot change during the staff mode. */
    STAFF_MODE_GAME_MODE("staff.mode.game-mode"),
    /** The builder is in the build mode. */
    BUILD_ENTERED("build.entered"),
    /** The builder is back in the game. */
    BUILD_LEFT("build.left"),
    /** The builder is already in the build mode. */
    BUILD_ALREADY("build.already"),
    /** The builder is not in the build mode. */
    BUILD_OUTSIDE("build.outside"),
    /** The world of the builders does not exist. */
    BUILD_NO_WORLD("build.no-world"),
    /** Another plugin refuses the entrance. */
    BUILD_REFUSED("build.refused"),
    /** Nobody builds during a combat. */
    BUILD_COMBAT("build.combat"),
    /** Nobody builds from a nest or a bunker. */
    BUILD_CLOSED_PLACE("build.closed-place"),
    /** Nobody builds during a trip. */
    BUILD_TRIP("build.trip"),
    /** The staff mode must end first. */
    BUILD_STAFF_MODE("build.staff-mode"),
    /** The inventory put aside cannot be read. */
    BUILD_INVENTORY_LOST("build.inventory-lost"),
    /** The game refuses every way back. */
    BUILD_STUCK("build.stuck"),
    /** This needs to leave the build mode. */
    BUILD_LEAVE_FIRST("build.leave-first"),
    /** This world needs the build mode. */
    BUILD_ENTER_FIRST("build.enter-first"),
    /** A command of the game is refused in the build mode. */
    BUILD_COMMAND("build.command"),
    /** An ender chest stays closed in the build mode. */
    BUILD_ENDER_CHEST("build.ender-chest"),
    /** The real map is closed to the builders. */
    MAP_CLOSED("map.closed"),
    /** The maintenance starts. */
    MAP_OPENED("map.opened"),
    /** The maintenance ends. */
    MAP_CLOSED_AGAIN("map.closed-again"),
    /** The real map is already open. */
    MAP_ALREADY_OPEN("map.already-open"),
    /** The real map is already closed. */
    MAP_ALREADY_CLOSED("map.already-closed"),
    /** Somebody plays, so the map stays closed. */
    MAP_PLAYERS("map.players"),
    /** A reviewer connects during a maintenance. */
    MAP_STILL_OPEN("map.still-open"),
    /** The state of a zone that the builders work on. */
    ZONE_BUILDING("map-zone.state.building"),
    /** The state of a zone that waits for a reviewer. */
    ZONE_SUBMITTED("map-zone.state.submitted"),
    /** The state of a zone that a reviewer refused. */
    ZONE_REFUSED("map-zone.state.refused"),
    /** The state of a zone that waits for the next update. */
    ZONE_APPROVED("map-zone.state.approved"),
    /** The name of a zone is wrong. */
    ZONE_NAME("map-zone.name"),
    /** A zone already has this name. */
    ZONE_EXISTS("map-zone.exists"),
    /** No zone has this name. */
    ZONE_UNKNOWN("map-zone.unknown"),
    /** The builder must select two corners first. */
    ZONE_NO_SELECTION("map-zone.no-selection"),
    /** The selection is too large for a zone. */
    ZONE_TOO_LARGE("map-zone.too-large"),
    /** Another zone is already there. */
    ZONE_OVERLAPS("map-zone.overlaps"),
    /** A zone is created. */
    ZONE_CREATED("map-zone.created"),
    /** A zone has new limits. */
    ZONE_RESIZED("map-zone.resized"),
    /** A zone is being read. */
    ZONE_BUSY("map-zone.busy"),
    /** The comparison with the real map starts. */
    ZONE_CHECKING("map-zone.checking"),
    /** What an update of the zone changes. */
    ZONE_CHECKED("map-zone.checked"),
    /** Blocks near the zone are not in it. */
    ZONE_AROUND("map-zone.around"),
    /** A zone is submitted. */
    ZONE_SENT("map-zone.sent"),
    /** A zone waits for a reviewer. */
    ZONE_TO_REVIEW("map-zone.to-review"),
    /** Only a submitted zone is reviewed. */
    ZONE_NOT_SUBMITTED("map-zone.not-submitted"),
    /** The approval starts. */
    ZONE_FREEZING("map-zone.freezing"),
    /** A zone is approved. */
    ZONE_FROZEN("map-zone.frozen"),
    /** Somebody built in the zone during the copy. */
    ZONE_USED("map-zone.used"),
    /** A zone is refused. */
    ZONE_GIVEN_BACK("map-zone.given-back"),
    /** A zone is deleted. */
    ZONE_DELETED("map-zone.deleted"),
    /** The builder reads why their zone is refused. */
    ZONE_TO_CHANGE("map-zone.to-change"),
    /** A zone could not be read or written. */
    ZONE_FAILED("map-zone.failed"),
    /** The zone where the builder stands. */
    ZONE_BAR("map-zone.bar"),
    /** The builder is outside any zone. */
    ZONE_BAR_OUTSIDE("map-zone.bar-outside"),
    /** A note of a builder is written. */
    NOTE_ADDED("build.note.added"),
    /** A note of a builder is removed. */
    NOTE_REMOVED("build.note.removed"),
    /** No note is near the builder. */
    NOTE_NONE("build.note.none"),
    /** The builder must confirm the loss of the work. */
    ZONE_REFRESH_ASK("map-zone.refresh-ask"),
    /** The copy of the real map starts. */
    ZONE_REFRESHING("map-zone.refreshing"),
    /** A zone is the same as the real map. */
    ZONE_REFRESHED("map-zone.refreshed"),
    /** The name of an update is wrong. */
    UPDATE_NAME("map.update.name"),
    /** An update already has this name. */
    UPDATE_EXISTS("map.update.exists"),
    /** No zone is approved. */
    UPDATE_EMPTY("map.update.empty"),
    /** An update waits for the next start. */
    UPDATE_PLANNED("map.update.planned"),
    /** Something already waits for the next start. */
    UPDATE_ALREADY("map.update.already"),
    /** Nothing waits for the next start. */
    UPDATE_NONE("map.update.none"),
    /** The next start does nothing. */
    UPDATE_CANCELED("map.update.canceled"),
    /** The update has begun, so it must end. */
    UPDATE_BEGUN("map.update.begun"),
    /** There is no update to undo. */
    UPDATE_NO_UNDO("map.update.no-undo"),
    /** The return waits for the next start. */
    UPDATE_UNDO_PLANNED("map.update.undo-planned"),
    /** A player connects while the map changes. */
    UPDATE_WAIT("map.update.wait"),
    /** A reviewer connects after an update. */
    UPDATE_DONE("map.update.done"),
    /** A reviewer connects after an update that failed. */
    UPDATE_FAILED("map.update.failed"),
    /** There is no schematic with this name. */
    IMPORT_MISSING("map.import.missing"),
    /** The import starts. */
    IMPORT_READING("map.import.reading"),
    /** A build is in the world of the builders. */
    IMPORT_DONE("map.import.done"),
    /** A zone would break something of the game. */
    ZONE_PROBLEM("map-zone.problem"),
    /** There are too many problems for the chat. */
    ZONE_MORE_PROBLEMS("map-zone.more-problems"),
    /** A zone with a problem is not approved. */
    ZONE_BLOCKED("map-zone.blocked"),
    /** A zone loses loot chests. */
    ZONE_CONFIRM("map-zone.confirm"),
    /** Zones stayed out of an update. */
    UPDATE_LEFT_OUT("map.update.left-out"),
    /** The name of an arrival. */
    LANDMARK_ARRIVAL("landmark.arrival"),
    /** The name of a heliport. */
    LANDMARK_HELIPORT("landmark.heliport"),
    /** The name of the mast of a capture zone. */
    LANDMARK_MAST("landmark.mast"),
    /** The name of the arrival of a capture zone. */
    LANDMARK_CAPTURE_ARRIVAL("landmark.capture-arrival"),
    /** The name of a note. */
    LANDMARK_NOTE("landmark.note"),
    /** The name of the entrance of a nest. */
    LANDMARK_NEST("landmark.nest"),
    /** The name of a reader without a door. */
    LANDMARK_DOOR("landmark.door"),
    /** The name of a container with items. */
    LANDMARK_CONTAINER("landmark.container"),
    /** The name of a loot chest. */
    LANDMARK_LOOT("landmark.loot");

    private final String m_path;

    HubMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
