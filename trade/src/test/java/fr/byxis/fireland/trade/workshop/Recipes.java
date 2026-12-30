package fr.byxis.fireland.trade.workshop;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * The recipes and the players that the tests share.
 */
final class Recipes
{
    static final Instant NOW = Instant.parse("2026-12-13T20:00:00Z");
    static final UUID ANNA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID BORIS = UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final RecipeCategory CATEGORY_D = new RecipeCategory("D", 5, Duration.ofMinutes(5), 40);

    private Recipes()
    {
    }

    static Recipe bandage()
    {
        return new Recipe("bandage", "plan_bandage", CATEGORY_D, Map.of("scrap", 10, "medicine", 2), Duration.ofMinutes(5));
    }

    static Recipe ak47()
    {
        return new Recipe("ak47", "plan_ak47", CATEGORY_D, Map.of("scrap", 60), Duration.ofMinutes(20));
    }
}
