package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.PerkText;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.RoleName;
import fr.byxis.fireland.faction.bounty.BountyMessage;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerRefusal;
import fr.byxis.fireland.faction.zone.ZoneMessage;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import fr.byxis.fireland.hub.moderation.sheet.Area;
import fr.byxis.fireland.hub.moderation.sheet.SheetMessage;
import fr.byxis.fireland.hub.welcome.WelcomeAnswer;
import fr.byxis.fireland.hub.welcome.WelcomeOutcome;
import fr.byxis.fireland.items.ItemsMessage;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.command.NestCommandMessage;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.level.LevelRewards;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.NationRules;
import fr.byxis.fireland.progression.nation.RankName;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.InfectionWarning;
import fr.byxis.fireland.survival.stealth.Season;
import fr.byxis.fireland.trade.TradeMessage;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.player.shop.ShopMessage;
import fr.byxis.player.workshop.WorkshopMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MessageFilesTest
{
    private static YamlConfiguration read(Language _language) throws IOException
    {
        try (InputStream stream = MessageFilesTest.class.getClassLoader().getResourceAsStream(_language.fileName()))
        {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyLanguageHasTheSameTexts() throws IOException
    {
        assertEquals(read(Language.FRENCH).getKeys(true), read(Language.ENGLISH).getKeys(true));
    }

    private static MessageKey[] rankNames()
    {
        Stream<RankName> ranks = IntStream.rangeClosed(0, NationRules.HIGHEST_RANK).boxed()
                .flatMap(rank -> Stream.of(new RankName(Nation.STATE, rank), new RankName(Nation.OUTCASTS, rank)));
        return Stream.concat(ranks, Stream.of(new RankName(Nation.NEUTRAL, 0))).toArray(MessageKey[]::new);
    }

    private static MessageKey[] disconnections()
    {
        return Stream.of(WelcomeOutcome.values()).filter(outcome -> outcome != WelcomeOutcome.ADMITTED)
                .toArray(MessageKey[]::new);
    }

    private static MessageKey[] roleNames()
    {
        return Arrays.stream(Role.values()).map(RoleName::new).toArray(MessageKey[]::new);
    }

    private static MessageKey[] perkTexts()
    {
        return Arrays.stream(Perk.values())
                .flatMap(perk -> Arrays.stream(PerkText.Part.values()).map(part -> new PerkText(perk, part)))
                .toArray(MessageKey[]::new);
    }

    @ParameterizedTest
    @EnumSource
    void theInvitationOpensTheDiscord(Language _language) throws IOException
    {
        Component invitation = MiniMessage.miniMessage().deserialize(read(_language).getString("discord.invitation"));

        assertEquals(ClickEvent.openUrl("https://discord.gg/GagAyGEbNF"), invitation.clickEvent());
    }

    @Test
    void everyKeyHasAText() throws IOException
    {
        YamlConfiguration texts = read(Language.FRENCH);

        Stream.<MessageKey[]>of(CoreMessage.values(), AnalyticsMessage.values(),
                        CommonMessage.values(), EconomyMessage.values(), Reason.values(), ShopMessage.values(),
                        WorkshopMessage.values(), HubMessage.values(), MapZoneMessage.values(), SheetMessage.values(), Area.values(), ItemsMessage.values(), NestMessage.values(),
                        fr.byxis.fireland.nest.entry.Refusal.Reason.values(), Difficulty.values(),
                        NestCommandMessage.values(), Expedition.State.values(),
                        ProgressionMessage.values(), LevelRewards.Result.values(), rankNames(), SurvivalMessage.values(),
                        InfectionKind.values(), InfectionWarning.values(), Season.values(),
                        WorldMessage.values(),
                        FactionMessage.values(), Refusal.values(), BunkerMessage.values(), BunkerRefusal.values(),
                        ZoneMessage.values(), TradeMessage.values(), BountyMessage.values(), roleNames(), perkTexts(),
                        WelcomeAnswer.values(), disconnections())
                .flatMap(Stream::of)
                .forEach(key -> assertTrue(texts.isString(key.path()), key.path()));
    }
}
