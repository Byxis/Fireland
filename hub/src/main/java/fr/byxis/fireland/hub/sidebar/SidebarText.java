package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.survival.stealth.Stealth;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Write the lines of the sidebar.
 */
public class SidebarText
{
    private static final String UNKNOWN = "?";
    private static final Component EDGE = Component.text("-", NamedTextColor.GRAY);
    private static final Component COMMA = Component.text(", ", NamedTextColor.GRAY);

    private final Messages m_messages;

    /**
     * Create the writer.
     *
     * @param _messages the texts
     */
    public SidebarText(Messages _messages)
    {
        this.m_messages = _messages;
    }

    /**
     * Write the title.
     *
     * @param _language the language of the reader
     * @return the title
     */
    public Component title(Language _language)
    {
        return m_messages.text(_language, HubMessage.SIDEBAR_TITLE);
    }

    /**
     * Write the lines.
     *
     * @param _content  the values
     * @param _language the language of the reader
     * @return the lines from top to bottom, always the same number
     */
    public List<Component> lines(SidebarContent _content, Language _language)
    {
        return List.of(EDGE, Component.empty(),
                money(_content.money(), _language),
                m_messages.text(_language, HubMessage.SIDEBAR_BANK, number("money", _content.money().bank())),
                m_messages.text(_language, HubMessage.SIDEBAR_STATE,
                        Placeholder.component("state", state(_content.body(), _language))),
                stealth(_content, _language),
                m_messages.text(_language, HubMessage.SIDEBAR_LEVEL,
                        Placeholder.component("rank", m_messages.text(_language, _content.rank())),
                        number("level", _content.level())),
                Component.empty(), EDGE);
    }

    private Component money(SidebarContent.Money _money, Language _language)
    {
        return m_messages.text(_language, HubMessage.SIDEBAR_MONEY,
                Placeholder.unparsed("money", _money.pocket().setScale(0, RoundingMode.DOWN).toPlainString()),
                Placeholder.unparsed("tokens", _money.tokens().map(String::valueOf).orElse(UNKNOWN)));
    }

    private Component state(SidebarContent.Body _body, Language _language)
    {
        List<Component> states = new ArrayList<>();
        _body.infection().ifPresent(name -> states.add(m_messages.text(_language, HubMessage.SIDEBAR_INFECTED,
                Placeholder.component("infection", m_messages.text(_language, name)))));
        if (_body.immunity().isPositive())
        {
            states.add(m_messages.text(_language, HubMessage.SIDEBAR_VACCINATED,
                    Placeholder.unparsed("time", clock(_body.immunity()))));
        }
        addIf(_body.isThirsty(), states, HubMessage.SIDEBAR_THIRSTY, _language);
        addIf(_body.isHungry(), states, HubMessage.SIDEBAR_HUNGRY, _language);
        addIf(states.isEmpty(), states, HubMessage.SIDEBAR_HEALTHY, _language);
        return Component.join(JoinConfiguration.separator(COMMA), states);
    }

    private static String clock(Duration _time)
    {
        return "%d:%02d".formatted(_time.toMinutes(), _time.toSecondsPart());
    }

    private void addIf(boolean _isShown, List<Component> _states, MessageKey _state, Language _language)
    {
        if (_isShown)
        {
            _states.add(m_messages.text(_language, _state));
        }
    }

    private Component stealth(SidebarContent _content, Language _language)
    {
        Stealth stealth = _content.stealth();
        Component line = m_messages.text(_language, HubMessage.SIDEBAR_STEALTH, Placeholder.component("score",
                Component.text(Math.round(stealth.score()) + "%", colorOf(stealth))));
        return _content.isWanted() ? Component.textOfChildren(line, m_messages.text(_language, HubMessage.SIDEBAR_WANTED)) : line;
    }

    private static NamedTextColor colorOf(Stealth _stealth)
    {
        if (_stealth.hasFired())
        {
            return NamedTextColor.DARK_RED;
        }
        if (_stealth.isCamouflaged())
        {
            return NamedTextColor.DARK_GREEN;
        }
        return _stealth.hasLamp() ? NamedTextColor.YELLOW : NamedTextColor.GRAY;
    }

    private static TagResolver number(String _name, int _value)
    {
        return Placeholder.unparsed(_name, String.valueOf(_value));
    }
}
