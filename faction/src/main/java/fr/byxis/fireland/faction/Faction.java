package fr.byxis.fireland.faction;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A faction at one moment. It never changes: a change gives another faction with the same number.
 *
 * @param id              its number, which stays the same for ever
 * @param name            its name
 * @param color           the color of its name
 * @param level           its level, from 0
 * @param money           what the treasury holds
 * @param hasFriendlyFire whether the members can hurt each other
 * @param createdAt       when it was created
 * @param members         its players, with exactly one leader
 * @param perks           what the treasury bought
 */
public record Faction(int id, String name, FactionColor color, int level, int money, boolean hasFriendlyFire,
        Instant createdAt, Map<UUID, Member> members, Set<Perk> perks)
{
    /**
     * Create a faction.
     *
     * @throws IllegalArgumentException if it does not have exactly one leader
     */
    public Faction
    {
        members = Map.copyOf(members);
        perks = Set.copyOf(perks);
        long leaders = members.values().stream().filter(member -> member.role() == Role.LEADER).count();
        if (leaders != 1)
        {
            throw new IllegalArgumentException("The faction " + name + " has " + leaders + " leaders");
        }
    }

    /**
     * Create a new faction, with an empty treasury.
     *
     * @param _id     its number
     * @param _name   its name
     * @param _leader who creates it
     * @param _now    the date
     * @return the faction
     */
    public static Faction found(int _id, String _name, UUID _leader, Instant _now)
    {
        return new Faction(_id, _name, FactionColor.GRAY, 0, 0, true, _now,
                Map.of(_leader, new Member(Role.LEADER, _now)), Set.of());
    }

    /**
     * Get the player who decides.
     *
     * @return the leader
     */
    public UUID leader()
    {
        return members.entrySet().stream().filter(member -> member.getValue().role() == Role.LEADER)
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }

    /**
     * Get the players from the leader to the simple members, and from the oldest to the newest.
     *
     * @return the players
     */
    public List<UUID> sortedMembers()
    {
        Comparator<Member> order = Comparator.comparing(Member::role).reversed().thenComparing(Member::since);
        return members.entrySet().stream().sorted(Map.Entry.comparingByValue(order)).map(Map.Entry::getKey).toList();
    }

    /**
     * Get the role of a player.
     *
     * @param _player the player
     * @return the role, or empty if the player is not a member
     */
    public Optional<Role> roleOf(UUID _player)
    {
        return Optional.ofNullable(members.get(_player)).map(Member::role);
    }

    /**
     * Tell whether the treasury bought a perk.
     *
     * @param _perk the perk
     * @return true if it is owned
     */
    public boolean owns(Perk _perk)
    {
        return perks.contains(_perk);
    }

    /**
     * Change the name.
     *
     * @param _name the new name
     * @return the changed faction
     */
    Faction withName(String _name)
    {
        return new Faction(id, _name, color, level, money, hasFriendlyFire, createdAt, members, perks);
    }

    /**
     * Change the color.
     *
     * @param _color the new color
     * @return the changed faction
     */
    Faction withColor(FactionColor _color)
    {
        return new Faction(id, name, _color, level, money, hasFriendlyFire, createdAt, members, perks);
    }

    /**
     * Change the level.
     *
     * @param _level the new level
     * @return the changed faction
     */
    Faction withLevel(int _level)
    {
        return new Faction(id, name, color, _level, money, hasFriendlyFire, createdAt, members, perks);
    }

    /**
     * Change the money of the treasury.
     *
     * @param _money the new amount
     * @return the changed faction
     */
    Faction withMoney(int _money)
    {
        return new Faction(id, name, color, level, _money, hasFriendlyFire, createdAt, members, perks);
    }

    /**
     * Let the members hurt each other, or not.
     *
     * @param _hasFriendlyFire whether they can
     * @return the changed faction
     */
    Faction withFriendlyFire(boolean _hasFriendlyFire)
    {
        return new Faction(id, name, color, level, money, _hasFriendlyFire, createdAt, members, perks);
    }

    /**
     * Add a perk.
     *
     * @param _perk the perk
     * @return the changed faction
     */
    Faction withPerk(Perk _perk)
    {
        Set<Perk> changed = EnumSet.of(_perk);
        changed.addAll(perks);
        return new Faction(id, name, color, level, money, hasFriendlyFire, createdAt, members, changed);
    }

    /**
     * Add a player, or change the place of a member.
     *
     * @param _player the player
     * @param _member the new place
     * @return the changed faction
     */
    Faction withMember(UUID _player, Member _member)
    {
        Map<UUID, Member> changed = new HashMap<>(members);
        changed.put(_player, _member);
        return withMembers(changed);
    }

    /**
     * Remove a player.
     *
     * @param _player the player, who is not the leader
     * @return the changed faction
     */
    Faction withoutMember(UUID _player)
    {
        Map<UUID, Member> changed = new HashMap<>(members);
        changed.remove(_player);
        return withMembers(changed);
    }

    /**
     * Give the leadership to a member. The old leader becomes a moderator.
     *
     * @param _player the new leader
     * @return the changed faction
     */
    Faction withLeader(UUID _player)
    {
        Map<UUID, Member> changed = new HashMap<>(members);
        changed.computeIfPresent(leader(), (uuid, member) -> member.withRole(Role.MODERATOR));
        changed.computeIfPresent(_player, (uuid, member) -> member.withRole(Role.LEADER));
        return withMembers(changed);
    }

    private Faction withMembers(Map<UUID, Member> _members)
    {
        return new Faction(id, name, color, level, money, hasFriendlyFire, createdAt, _members, perks);
    }
}
