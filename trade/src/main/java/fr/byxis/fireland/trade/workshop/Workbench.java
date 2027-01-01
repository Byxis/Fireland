package fr.byxis.fireland.trade.workshop;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * What one player has in the workshop. It lives in a session, so it is saved at the same moment as the inventory that
 * paid for it. Each change gives a new workbench.
 *
 * @param crafts  the items in progress, the first ready one first
 * @param recipes what the player knows, by identifier of recipe
 * @param manuals the manuals that they read
 */
public record Workbench(List<Craft> crafts, Map<String, RecipeProgress> recipes, Set<Manual> manuals)
{
    /** The workbench of a new player. */
    public static final Workbench EMPTY = new Workbench(List.of(), Map.of(), Set.of());

    /**
     * Create a workbench.
     */
    public Workbench
    {
        crafts = crafts.stream().sorted(Comparator.comparing(Craft::readyAt).thenComparing(Craft::id)).toList();
        recipes = Map.copyOf(recipes);
        manuals = Set.copyOf(manuals);
    }

    /**
     * Check that the player can start one more item.
     *
     * @param _limit how many items they can have in progress
     * @return whether the limit is not reached
     */
    public boolean hasRoom(int _limit)
    {
        return crafts.size() < _limit;
    }

    /**
     * Add an item in progress. Check the limit and the materials before.
     *
     * @param _craft the item
     * @return the new workbench
     */
    public Workbench start(Craft _craft)
    {
        return new Workbench(Stream.concat(crafts.stream(), Stream.of(_craft)).toList(), recipes, manuals);
    }

    /**
     * Find an item that the player can take.
     *
     * @param _id  the number of the item
     * @param _now the current date
     * @return the item, or nothing if it is not ready or was already taken
     */
    public Optional<Craft> findReady(UUID _id, Instant _now)
    {
        return find(_id).filter(craft -> craft.isReady(_now));
    }

    /**
     * Remove an item that the player takes. It counts for the learning of the recipe even if it breaks, because a failure
     * teaches something too.
     *
     * @param _id the number of the item
     * @return the new workbench
     * @throws NoSuchElementException if the item is not there any more
     */
    public Workbench finish(UUID _id)
    {
        String recipe = require(_id).recipe();
        return without(_id).withProgress(recipe, progress(recipe).countOne());
    }

    /**
     * Remove an item that cannot be finished, for example because its recipe does not exist any more.
     *
     * @param _id the number of the item
     * @return the new workbench
     * @throws NoSuchElementException if the item is not there any more
     */
    public Workbench cancel(UUID _id)
    {
        require(_id);
        return without(_id);
    }

    /**
     * Make an item ready sooner, and remove its risk to break.
     *
     * @param _id    the number of the item
     * @param _saved the time to remove
     * @return the new workbench
     * @throws NoSuchElementException if the item is not there any more
     */
    public Workbench protect(UUID _id, Duration _saved)
    {
        Craft craft = require(_id);
        return without(_id).start(craft.protect(_saved));
    }

    /**
     * Get what the player knows about a recipe.
     *
     * @param _recipe the identifier of the recipe
     * @return the progress
     */
    public RecipeProgress progress(String _recipe)
    {
        return recipes.getOrDefault(_recipe, RecipeProgress.NONE);
    }

    /**
     * Check that the player made enough items to learn a recipe.
     *
     * @param _recipe the recipe
     * @return false also when they already know it
     */
    public boolean canLearn(Recipe _recipe)
    {
        RecipeProgress progress = progress(_recipe.item());
        return !progress.isKnown() && progress.made() >= _recipe.category().itemsToLearn();
    }

    /**
     * Learn a recipe, whatever the player made.
     *
     * @param _recipe the identifier of the recipe
     * @return the new workbench
     */
    public Workbench learn(String _recipe)
    {
        return withProgress(_recipe, progress(_recipe).learn());
    }

    /**
     * Forget a recipe and the number of items made.
     *
     * @param _recipe the identifier of the recipe
     * @return the new workbench
     */
    public Workbench forget(String _recipe)
    {
        Map<String, RecipeProgress> others = new HashMap<>(recipes);
        others.remove(_recipe);
        return new Workbench(crafts, others, manuals);
    }

    /**
     * Read a manual.
     *
     * @param _manual the manual
     * @return the new workbench
     */
    public Workbench read(Manual _manual)
    {
        Set<Manual> read = new HashSet<>(manuals);
        read.add(_manual);
        return new Workbench(crafts, recipes, read);
    }

    /**
     * Get the places that the manuals read add to the ones of the rank.
     *
     * @return the number of places
     */
    public int manualSlots()
    {
        return manuals.stream().mapToInt(Manual::slots).sum();
    }

    private Optional<Craft> find(UUID _id)
    {
        return crafts.stream().filter(craft -> craft.id().equals(_id)).findFirst();
    }

    private Craft require(UUID _id)
    {
        return find(_id).orElseThrow(() -> new NoSuchElementException("The item " + _id + " is not in progress"));
    }

    private Workbench without(UUID _id)
    {
        return new Workbench(crafts.stream().filter(craft -> !craft.id().equals(_id)).toList(), recipes, manuals);
    }

    private Workbench withProgress(String _recipe, RecipeProgress _progress)
    {
        Map<String, RecipeProgress> changed = new HashMap<>(recipes);
        changed.put(_recipe, _progress);
        return new Workbench(crafts, changed, manuals);
    }
}
