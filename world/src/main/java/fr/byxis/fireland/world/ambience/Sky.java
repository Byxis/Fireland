package fr.byxis.fireland.world.ambience;

/**
 * What the sky of the main world looks like.
 */
public enum Sky
{
    /** The day, and the evening before the night. */
    DAY,
    /** An ordinary night. */
    NIGHT,
    /** A night of full moon, one out of eight, when the infected are stronger. */
    BLOOD_MOON;

    private static final long NIGHTFALL = 12_500;
    private static final long SUNRISE = 23_000;
    private static final long DAY_LENGTH = 24_000;
    private static final int MOON_CYCLE = 8;

    /**
     * Get the sky at a given time.
     *
     * @param _fullTime the ticks since the first day of the world
     * @return the sky
     */
    public static Sky at(long _fullTime)
    {
        long time = _fullTime % DAY_LENGTH;
        if (time < NIGHTFALL || time >= SUNRISE)
        {
            return DAY;
        }
        return _fullTime / DAY_LENGTH % MOON_CYCLE == 0 ? BLOOD_MOON : NIGHT;
    }

    /**
     * Tell if it is night, with or without a blood moon.
     *
     * @return false by day
     */
    public boolean isNight()
    {
        return this != DAY;
    }
}
