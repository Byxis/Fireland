package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Treasury;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * What the zones bring to their owners: money each midnight, then money and tokens at the end.
 */
class ZoneGains
{
    private final Zones m_zones;
    private final Factions m_factions;
    private final Treasury m_treasury;
    private final Tokens m_tokens;
    private final FactionTexts m_texts;

    /**
     * Create the gains.
     *
     * @param _zones    who holds the zones
     * @param _factions the factions
     * @param _treasury receives the money
     * @param _tokens   gives the tokens of the participants
     * @param _texts    tells the members
     */
    ZoneGains(Zones _zones, Factions _factions, Treasury _treasury, Tokens _tokens, FactionTexts _texts)
    {
        this.m_zones = _zones;
        this.m_factions = _factions;
        this.m_treasury = _treasury;
        this.m_tokens = _tokens;
        this.m_texts = _texts;
    }

    /**
     * Pay what a zone owes until now, also for the days when the server was off, and free it at its end.
     *
     * @param _zone the zone
     * @param _now  the date
     */
    void pay(Zone _zone, Instant _now)
    {
        m_zones.ownerOf(_zone.id()).ifPresent(owner ->
        {
            Instant end = owner.endsAt(_zone);
            boolean isOver = !_now.isBefore(end);
            LocalDate today = CaptureSchedule.dayOf(isOver ? end : _now);
            long days = ChronoUnit.DAYS.between(owner.paidOn(), today);
            if (days > 0)
            {
                giveMoney(_zone, owner, days * _zone.value(ZoneValue.DAILY_MONEY));
                m_zones.markPaid(_zone.id(), today);
            }
            if (isOver)
            {
                giveMoney(_zone, owner, _zone.value(ZoneValue.FINAL_MONEY));
                giveTokens(_zone, owner);
                m_zones.free(_zone.id(), end);
            }
        });
    }

    private void giveMoney(Zone _zone, Ownership _owner, long _amount)
    {
        if (_amount == 0)
        {
            return;
        }
        int given = m_treasury.give(_owner.faction(), Math.clamp(_amount, 0, Integer.MAX_VALUE));
        Faction faction = m_factions.find(_owner.faction()).orElseThrow();
        m_texts.tellMembers(faction, ZoneMessage.GAIN_RECEIVED, ZoneMessage.zone(_zone), number("money", given));
        if (given < _amount)
        {
            m_texts.tellMembers(faction, ZoneMessage.GAIN_LOST, number("money", _amount - given));
        }
    }

    private void giveTokens(Zone _zone, Ownership _owner)
    {
        int tokens = _zone.value(ZoneValue.FINAL_TOKENS);
        Faction faction = m_factions.find(_owner.faction()).orElseThrow();
        _owner.participants().stream().filter(faction.members()::containsKey)
                .forEach(player -> m_tokens.give(player, tokens, Reason.ZONE, _zone.id()));
        m_texts.tellMembers(faction, ZoneMessage.RELEASED, ZoneMessage.zone(_zone), number("tokens", tokens));
    }
}
