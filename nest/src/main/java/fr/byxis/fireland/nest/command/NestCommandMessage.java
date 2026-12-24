package fr.byxis.fireland.nest.command;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The answers of the command of the nests.
 */
public enum NestCommandMessage implements MessageKey
{
    /** No nest has this name. */
    UNKNOWN_NEST("unknown-nest"),
    /** The file has a mistake, so the nest stays closed. */
    BROKEN("broken"),
    /** The file misses something optional. */
    WARNING("warning"),
    /** A new nest or a new wave has a wrong name. */
    INVALID_NAME("invalid-name"),
    /** A new nest has the name of another one. */
    ALREADY_EXISTS("already-exists"),
    /** The file could not be read or written. */
    FILE_ERROR("file-error"),
    /** A change is saved. */
    SAVED("saved"),
    /** The nest is open. */
    OPENED("opened"),
    /** The nest is closed. */
    CLOSED("closed"),
    /** A group is inside, so the nest cannot be removed. */
    OCCUPIED("occupied"),
    /** Asks to confirm the removal. */
    REMOVE_CONFIRM("remove-confirm"),
    /** The nest is removed. */
    REMOVED("removed"),
    /** The files were read again. */
    RELOADED("reloaded"),
    /** A frame is now an entrance. */
    FRAME_MARKED("frame-marked"),
    /** There is no frame in front of the player. */
    NO_FRAME("no-frame"),
    /** No block has this name. */
    UNKNOWN_BLOCK("unknown-block"),
    /** A block is placed. */
    BLOCK_PLACED("block-placed"),
    /** The staff or the map gives the victory. */
    WON("won"),
    /** No expedition is in progress. */
    NO_EXPEDITION("no-expedition"),
    /** A side mission starts. */
    SIDE_MISSION("side-mission"),
    /** A side mission cannot start. */
    NO_SIDE_MISSION("no-side-mission"),
    /** The rooms are put back. */
    RESET("reset"),
    /** Nobody is inside. */
    INFO_FREE("info.free"),
    /** The group inside. */
    INFO_GROUP("info.group"),
    /** The chosen difficulty. */
    INFO_DIFFICULTY("info.difficulty"),
    /** The running waves. */
    INFO_WAVES("info.waves"),
    /** A player was added. */
    JOINED("joined"),
    /** A player was brought back. */
    KICKED("kicked"),
    /** The player is in no nest. */
    NOT_INSIDE("not-inside"),
    /** No wave has this name. */
    WAVE_UNKNOWN("wave.unknown"),
    /** The wave starts. */
    WAVE_STARTED("wave.started"),
    /** The wave is already running. */
    WAVE_RUNNING("wave.running"),
    /** The wave is stopped. */
    WAVE_STOPPED("wave.stopped"),
    /** The wave is not running. */
    WAVE_NOT_RUNNING("wave.not-running"),
    /** One wave of the list. */
    WAVE_LINE("wave.line");

    private final String m_path;

    NestCommandMessage(String _path)
    {
        this.m_path = "nest.command." + _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
