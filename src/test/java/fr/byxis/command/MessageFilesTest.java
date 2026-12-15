package fr.byxis.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.items.ItemsMessage;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.player.shop.ShopMessage;
import fr.byxis.player.workshop.WorkshopMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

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

    @Test
    void everyKeyHasAText() throws IOException
    {
        YamlConfiguration texts = read(Language.FRENCH);

        Stream.<MessageKey[]>of(CoreMessage.values(), PluginMessage.values(), AnalyticsMessage.values(),
                        CommonMessage.values(), EconomyMessage.values(), Reason.values(), ShopMessage.values(),
                        WorkshopMessage.values(), ItemsMessage.values(), SurvivalMessage.values())
                .flatMap(Stream::of)
                .forEach(key -> assertTrue(texts.isString(key.path()), key.path()));
    }
}
