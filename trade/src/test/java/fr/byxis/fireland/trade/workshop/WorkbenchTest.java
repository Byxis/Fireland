package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorkbenchTest
{
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);
    private static final Instant READY = Recipes.NOW.plus(Duration.ofMinutes(20));
    private static final Craft AK47 = Craft.start(Recipes.ak47(), Recipes.NOW, READY);

    @Test
    void acceptsItemsUntilTheLimit()
    {
        Workbench one = Workbench.EMPTY.start(AK47);
        Workbench two = one.start(Craft.start(Recipes.ak47(), Recipes.NOW, READY));

        assertTrue(Workbench.EMPTY.hasRoom(1));
        assertFalse(one.hasRoom(1));
        assertTrue(one.hasRoom(2));
        assertFalse(two.hasRoom(2));
        assertEquals(2, two.crafts().size());
    }

    @Test
    void givesAnItemOnlyWhenItIsReady()
    {
        Workbench workbench = Workbench.EMPTY.start(AK47);

        assertTrue(workbench.findReady(AK47.id(), READY.minusMillis(1)).isEmpty());
        assertEquals(Optional.of(AK47), workbench.findReady(AK47.id(), READY));
        assertTrue(workbench.findReady(UUID.randomUUID(), READY).isEmpty());
    }

    @Test
    void givesAnItemOnlyOnce()
    {
        Workbench taken = Workbench.EMPTY.start(AK47).finish(AK47.id());

        assertTrue(taken.findReady(AK47.id(), READY).isEmpty());
        assertEquals(new RecipeProgress(1, false), taken.progress("ak47"));
        assertThrows(NoSuchElementException.class, () -> taken.finish(AK47.id()));
    }

    @Test
    void removesTimeAndTheRiskWithAToken()
    {
        Workbench faster = Workbench.EMPTY.start(AK47).protect(AK47.id(), TEN_MINUTES);

        Craft craft = faster.crafts().getFirst();
        assertEquals(READY.minus(TEN_MINUTES), craft.readyAt());
        assertTrue(craft.isProtected());
        assertThrows(NoSuchElementException.class, () -> faster.protect(UUID.randomUUID(), TEN_MINUTES));
    }

    @Test
    void doesNotCountACancelledItem()
    {
        Workbench cancelled = Workbench.EMPTY.start(AK47).cancel(AK47.id());

        assertEquals(Workbench.EMPTY, cancelled);
        assertThrows(NoSuchElementException.class, () -> cancelled.cancel(AK47.id()));
    }

    @Test
    void learnsARecipeAtTheExactNumber()
    {
        Workbench almost = make(Recipes.CATEGORY_D.itemsToLearn() - 1);
        Workbench enough = make(Recipes.CATEGORY_D.itemsToLearn());

        assertFalse(almost.canLearn(Recipes.ak47()));
        assertTrue(enough.canLearn(Recipes.ak47()));
        assertFalse(enough.canLearn(Recipes.bandage()));
    }

    @Test
    void learnsARecipeOnlyOnceAndKeepsItsCount()
    {
        Workbench learned = make(Recipes.CATEGORY_D.itemsToLearn()).learn("ak47");

        assertFalse(learned.canLearn(Recipes.ak47()));
        assertEquals(new RecipeProgress(Recipes.CATEGORY_D.itemsToLearn(), true), learned.progress("ak47"));
    }

    @Test
    void letsTheStaffTeachAndForgetARecipe()
    {
        Workbench taught = Workbench.EMPTY.learn("ak47");

        assertEquals(new RecipeProgress(0, true), taught.progress("ak47"));
        assertEquals(Workbench.EMPTY, taught.forget("ak47"));
        assertEquals(RecipeProgress.NONE, Workbench.EMPTY.forget("ak47").progress("ak47"));
    }

    @Test
    void neverChangesTheOldState()
    {
        Workbench workbench = Workbench.EMPTY.start(AK47);

        workbench.finish(AK47.id());

        assertEquals(List.of(AK47), workbench.crafts());
        assertTrue(Workbench.EMPTY.crafts().isEmpty());
    }

    private static Workbench make(int _times)
    {
        Workbench workbench = Workbench.EMPTY;
        for (int i = 0; i < _times; i++)
        {
            Craft craft = Craft.start(Recipes.ak47(), Recipes.NOW, READY);
            workbench = workbench.start(craft).finish(craft.id());
        }
        return workbench;
    }
}
