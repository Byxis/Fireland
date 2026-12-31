package fr.byxis.fireland.progression;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the progression module.
 */
public enum ProgressionMessage implements MessageKey
{
    /** The title of the menu of the levels. */
    LEVEL_TITLE("level.title"),
    /** The name of a level. */
    LEVEL_NAME("level.name"),
    /** The experience of the player. */
    LEVEL_EXPERIENCE("level.experience"),
    /** The player has the highest level. */
    LEVEL_MAXIMUM("level.maximum"),
    /** How to use the menu. */
    LEVEL_HELP("level.help"),
    /** The money of a reward. */
    LEVEL_MONEY("level.money"),
    /** The tokens of a reward. */
    LEVEL_TOKENS("level.tokens"),
    /** A reward has an item. */
    LEVEL_ITEM("level.item"),
    /** A reward has a pet. */
    LEVEL_PET("level.pet"),
    /** The reward can be taken. */
    LEVEL_TAKE("level.take"),
    /** The reward was taken. */
    LEVEL_TAKEN("level.taken"),
    /** A new level, on the screen. */
    LEVEL_REACHED("level.reached"),
    /** The staff changed a level. */
    LEVEL_CHANGED("level.changed"),

    /** The title of the choice of a nation. */
    NATION_TITLE("nation.title"),
    /** The name of the state. */
    NATION_STATE("nation.state"),
    /** The name of the outcasts. */
    NATION_OUTCASTS("nation.outcasts"),
    /** The name of the neutral players. */
    NATION_NEUTRAL("nation.neutral"),
    /** What the state changes. */
    NATION_STATE_ABOUT("nation.state-about"),
    /** What the outcasts change. */
    NATION_OUTCASTS_ABOUT("nation.outcasts-about"),
    /** What being neutral changes. */
    NATION_NEUTRAL_ABOUT("nation.neutral-about"),
    /** A later change is not free. */
    NATION_WARNING("nation.warning"),
    /** The title of the payment. */
    NATION_BUY_TITLE("nation.buy-title"),
    /** The price of a change. */
    NATION_PRICE("nation.price"),
    /** The button that pays. */
    NATION_BUY("nation.buy"),
    /** The button that closes. */
    NATION_CANCEL("nation.cancel"),
    /** The button of a player who does not want to choose now. */
    NATION_LATER("nation.later"),
    /** The nation of the player, in the menu. */
    NATION_CURRENT("nation.current"),
    /** The rank of the player, in the menu. */
    NATION_RANK("nation.rank"),
    /** The kills that count for the rank. */
    NATION_KILLS("nation.kills"),
    /** How to change nation. */
    NATION_CHANGE("nation.change"),
    /** The player cannot pay the money. */
    NATION_NOT_ENOUGH_MONEY("nation.not-enough-money"),
    /** The choice is not allowed. */
    NATION_REFUSED("nation.refused"),
    /** Everyone learns the new nation of a player. */
    NATION_JOINED("nation.joined"),
    /** The staff offered a change of nation. */
    NATION_ALLOWED("nation.allowed"),
    /** The player can already choose a nation. */
    NATION_ALREADY_ALLOWED("nation.already-allowed"),
    /** A change of nation was offered to the reader. */
    NATION_OFFERED("nation.offered"),
    /** A new rank, on the screen. */
    RANK_REACHED("rank.reached"),

    /** The title of the menu of the quests. */
    QUEST_TITLE("quest.title"),
    /** The progress of a quest. */
    QUEST_PROGRESS("quest.progress"),
    /** A quest is finished. */
    QUEST_FINISHED("quest.finished"),
    /** The reward of a quest. */
    QUEST_REWARD("quest.reward"),
    /** The reward of a quest that gives no token. */
    QUEST_REWARD_MONEY("quest.reward-money"),
    /** The bonus of the day. */
    QUEST_BONUS("quest.bonus"),
    /** The bonus can be taken. */
    QUEST_BONUS_TAKE("quest.bonus-take"),
    /** The bonus was taken. */
    QUEST_BONUS_TAKEN("quest.bonus-taken"),
    /** A quest is missing for the bonus. */
    QUEST_BONUS_LOCKED("quest.bonus-locked"),
    /** The player receives the bonus. */
    QUEST_BONUS_GIVEN("quest.bonus-given"),
    /** A quest was just finished. */
    QUEST_COMPLETED("quest.completed"),
    /** New quests are there. */
    QUEST_NEW("quest.new"),
    /** The staff gave new quests. */
    QUEST_RESET("quest.reset"),

    /** A player joins. */
    PRESENCE_JOIN("presence.join"),
    /** A player leaves. */
    PRESENCE_QUIT("presence.quit"),
    /** The staff changed a message of a paid rank. */
    GRADE_CHANGED("grade.changed"),
    /** There is no such paid rank or message. */
    GRADE_UNKNOWN("grade.unknown");

    private final String m_path;

    ProgressionMessage(String _path)
    {
        this.m_path = "progression." + _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
