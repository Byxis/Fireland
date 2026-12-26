package fr.byxis.fireland.hub.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.stealth.Stealth;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class SidebarTextTest
{
    private static final SidebarContent.Money MONEY = new SidebarContent.Money(new BigDecimal("99.60"), Optional.of(12), 500);
    private static final SidebarContent.Body HEALTHY = new SidebarContent.Body(Optional.empty(), Duration.ZERO, false, 20);
    private static final Stealth STEALTH = new Stealth(66.7, false, false, true);

    private static List<Component> write(SidebarContent.Money _money, SidebarContent.Body _body, boolean _isWanted)
    {
        return write(_money, _body, STEALTH, _isWanted);
    }

    private static List<Component> write(SidebarContent.Money _money, SidebarContent.Body _body, Stealth _stealth,
                                         boolean _isWanted)
    {
        YamlConfiguration texts = new YamlConfiguration();
        texts.set("sidebar.money", "<money>$ | <tokens>");
        texts.set("sidebar.bank", "<money>$");
        texts.set("sidebar.state", "<state>");
        texts.set("sidebar.infected", "infection <infection>");
        texts.set("sidebar.vaccinated", "vaccinated (<time>)");
        texts.set("sidebar.thirsty", "thirsty");
        texts.set("sidebar.hungry", "hungry");
        texts.set("sidebar.healthy", "healthy");
        texts.set("sidebar.stealth", "<score>");
        texts.set("sidebar.wanted", " wanted");
        texts.set("sidebar.level", "<rank> <level>");
        texts.set("rank", "Soldier");
        texts.set("infection.kind.primary", "Primary");
        return new SidebarText(TestMessages.create(texts))
                .lines(new SidebarContent(_money, _body, _stealth, _isWanted, () -> "rank", 7), Language.FRENCH);
    }

    private static String plain(Component _line)
    {
        return PlainTextComponentSerializer.plainText().serialize(_line);
    }

    @Test
    void writesEveryValue()
    {
        assertEquals(List.of("-", "", "99$ | 12", "500$", "healthy", "67%", "Soldier 7", "", "-"),
                write(MONEY, HEALTHY, false).stream().map(SidebarTextTest::plain).toList());
    }

    @Test
    void showsAQuestionMarkForUnknownTokens()
    {
        assertEquals("0$ | ?", plain(write(new SidebarContent.Money(BigDecimal.ZERO, Optional.empty(), 0), HEALTHY, false).get(2)));
    }

    private static Stream<Arguments> states()
    {
        return Stream.of(
                Arguments.of("infection Primary", new SidebarContent.Body(Optional.of(InfectionKind.PRIMARY), Duration.ZERO, false, 7)),
                Arguments.of("thirsty", new SidebarContent.Body(Optional.empty(), Duration.ZERO, true, 7)),
                Arguments.of("hungry", new SidebarContent.Body(Optional.empty(), Duration.ZERO, false, 6)),
                Arguments.of("vaccinated (9:05)", new SidebarContent.Body(Optional.empty(), Duration.ofSeconds(545), false, 7)),
                Arguments.of("vaccinated (0:59), thirsty",
                        new SidebarContent.Body(Optional.empty(), Duration.ofSeconds(59), true, 7)),
                Arguments.of("infection Primary, thirsty, hungry",
                        new SidebarContent.Body(Optional.of(InfectionKind.PRIMARY), Duration.ZERO, true, 0)));
    }

    @ParameterizedTest
    @MethodSource("states")
    void joinsTheStatesOfTheBody(String _expected, SidebarContent.Body _body)
    {
        assertEquals(_expected, plain(write(MONEY, _body, false).get(4)));
    }

    @ParameterizedTest
    @CsvSource({"true, true, true, §4", "false, true, true, §2", "false, false, true, §e", "false, false, false, §7"})
    void colorsWhatChangesTheStealthTheMost(boolean _hasFired, boolean _isCamouflaged, boolean _hasLamp, String _color)
    {
        Component line = write(MONEY, HEALTHY, new Stealth(50, _hasFired, _isCamouflaged, _hasLamp), false).get(5);

        assertEquals(_color + "50%", LegacyComponentSerializer.legacySection().serialize(line));
    }

    @Test
    void colorsTheStealthAndShowsTheBounty()
    {
        assertEquals("§e67%§r wanted",
                LegacyComponentSerializer.legacySection().serialize(write(MONEY, HEALTHY, true).get(5)));
    }
}
