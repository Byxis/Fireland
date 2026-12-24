package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Arrays;
import java.util.Optional;

/**
 * What an infected player feels, minute after minute.
 */
public enum InfectionWarning implements MessageKey
{
    /** The primary infection after one minute. */
    PRIMARY_1(InfectionKind.PRIMARY, 1),
    /** The primary infection after two minutes. */
    PRIMARY_2(InfectionKind.PRIMARY, 2),
    /** The primary infection after three minutes. */
    PRIMARY_3(InfectionKind.PRIMARY, 3),
    /** The primary infection after four minutes. */
    PRIMARY_4(InfectionKind.PRIMARY, 4),
    /** The bubonic infection after one minute. */
    BUBONIC_1(InfectionKind.BUBONIC, 1),
    /** The bubonic infection after two minutes. */
    BUBONIC_2(InfectionKind.BUBONIC, 2),
    /** The bubonic infection after three minutes. */
    BUBONIC_3(InfectionKind.BUBONIC, 3),
    /** The bubonic infection after four minutes. */
    BUBONIC_4(InfectionKind.BUBONIC, 4),
    /** The keratinic infection after one minute. */
    KERATINIC_1(InfectionKind.KERATINIC, 1),
    /** The keratinic infection after two minutes. */
    KERATINIC_2(InfectionKind.KERATINIC, 2),
    /** The keratinic infection after three minutes. */
    KERATINIC_3(InfectionKind.KERATINIC, 3),
    /** The necrophagic infection after one minute. */
    NECROPHAGIC_1(InfectionKind.NECROPHAGIC, 1),
    /** The necrophagic infection after two minutes. */
    NECROPHAGIC_2(InfectionKind.NECROPHAGIC, 2),
    /** The mycelial infection at its start. */
    MYCELIAL_0(InfectionKind.MYCELIAL, 0),
    /** The mycelial infection after one minute. */
    MYCELIAL_1(InfectionKind.MYCELIAL, 1),
    /** The mycelial infection after two minutes. */
    MYCELIAL_2(InfectionKind.MYCELIAL, 2),
    /** The mycelial infection after three minutes. */
    MYCELIAL_3(InfectionKind.MYCELIAL, 3),
    /** The brutal infection at its start. */
    BRUTAL_0(InfectionKind.BRUTAL, 0),
    /** The brutal infection after one minute. */
    BRUTAL_1(InfectionKind.BRUTAL, 1);

    private final InfectionKind m_kind;
    private final long m_minute;

    InfectionWarning(InfectionKind _kind, long _minute)
    {
        this.m_kind = _kind;
        this.m_minute = _minute;
    }

    /**
     * Find the warning of a moment.
     *
     * @param _kind   the infection
     * @param _minute the number of minutes since its start
     * @return the warning, or empty if there is none at this minute
     */
    public static Optional<InfectionWarning> at(InfectionKind _kind, long _minute)
    {
        return Arrays.stream(values()).filter(warning -> warning.m_kind == _kind && warning.m_minute == _minute)
                .findFirst();
    }

    @Override
    public String path()
    {
        return "infection.warning." + m_kind.id() + "." + m_minute;
    }
}
