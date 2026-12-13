package fr.byxis.fireland.analytics.map;

import java.time.Duration;

/**
 * Follow a map scan. All the methods are called on the main thread.
 */
public interface ScanListener
{
    /**
     * Called regularly while the world is being drawn.
     *
     * @param _percent the part of the map already drawn, from 0 to 100
     */
    void onProgress(int _percent);

    /**
     * Called once the map is saved.
     *
     * @param _duration how long the scan took
     */
    void onCompleted(Duration _duration);

    /**
     * Called if the map was drawn but its file could not be written. The reason is in the console.
     */
    void onSaveFailed();
}
