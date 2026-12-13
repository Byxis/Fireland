package fr.byxis.fireland.analytics;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the analytics module.
 */
public enum AnalyticsMessage implements MessageKey
{
    /** Something went wrong. The details are in the console. */
    FAILED("stats.failed"),
    /** There is nothing to show. */
    NO_DATA("stats.no-data"),
    /** The period when no number of days was given. */
    PERIOD_ALWAYS("stats.period.always"),
    /** The period when a number of days was given. */
    PERIOD_DAYS("stats.period.days"),
    /** The typed world is not loaded. */
    UNKNOWN_WORLD("stats.unknown.world"),
    /** The typed layer has forbidden characters. */
    UNKNOWN_LAYER("stats.unknown.layer"),
    /** The typed type of fact does not exist. */
    UNKNOWN_TYPE("stats.unknown.type"),
    /** The title of the numbers of facts. */
    COUNT_TITLE("stats.count.title"),
    /** The number of facts of one type. */
    COUNT_LINE("stats.count.line"),
    /** How many facts are not written yet. */
    COUNT_PENDING("stats.count.pending"),
    /** The title of a ranking. */
    TOP_TITLE("stats.top.title"),
    /** One line of a ranking. */
    TOP_LINE("stats.top.line"),
    /** One line of a ranking whose facts have amounts. */
    TOP_LINE_AMOUNT("stats.top.line-amount"),
    /** What replaces a missing subject. */
    TOP_NO_SUBJECT("stats.top.no-subject"),
    /** The waiting facts are written. */
    FLUSH_DONE("stats.flush.done"),
    /** The map settings cannot be used. */
    MAP_SETTINGS_INVALID("stats.map.settings-invalid"),
    /** The map was never scanned. */
    MAP_MISSING("stats.map.missing"),
    /** The map was scanned with other settings. */
    MAP_OUTDATED("stats.map.outdated"),
    /** The lowest height is above the highest one. */
    SCAN_HEIGHTS("stats.scan.heights"),
    /** The map would be too large. */
    SCAN_TOO_LARGE("stats.scan.too-large"),
    /** Another scan is running. */
    SCAN_BUSY("stats.scan.busy"),
    /** The scan starts. */
    SCAN_STARTED("stats.scan.started"),
    /** The scan will be long. */
    SCAN_LARGE("stats.scan.large"),
    /** How much of the map is drawn. */
    SCAN_PROGRESS("stats.scan.progress"),
    /** The map is saved. */
    SCAN_DONE("stats.scan.done"),
    /** The map could not be saved. */
    SCAN_NOT_SAVED("stats.scan.not-saved"),
    /** The enlargement starts. */
    UPSCALE_STARTED("stats.upscale.started"),
    /** The enlarged map would be too large. */
    UPSCALE_TOO_LARGE("stats.upscale.too-large"),
    /** The enlarged map is saved. */
    UPSCALE_DONE("stats.upscale.done"),
    /** The heatmap is being drawn. */
    HEATMAP_STARTED("stats.heatmap.started"),
    /** The heatmap is saved. */
    HEATMAP_DONE("stats.heatmap.done"),
    /** The test must be run by a player in the world. */
    TEST_PLAYERS_ONLY("stats.test.players-only"),
    /** There is no chest around the player. */
    TEST_NO_CHEST("stats.test.no-chest"),
    /** How many chests the test uses. */
    TEST_FOUND("stats.test.found");

    private final String m_path;

    AnalyticsMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
