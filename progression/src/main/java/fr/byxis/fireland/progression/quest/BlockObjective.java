package fr.byxis.fireland.progression.quest;

import org.bukkit.Material;

/**
 * Open or touch different blocks of one kind.
 *
 * @param material the kind
 * @param target   how many
 */
public record BlockObjective(Material material, int target) implements Objective
{
    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.UseBlock use && use.material() == material ? 1 : 0;
    }
}
