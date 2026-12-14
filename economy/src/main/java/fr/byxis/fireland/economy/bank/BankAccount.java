package fr.byxis.fireland.economy.bank;

/**
 * The money and the level of the bank of a player.
 *
 * @param money the money
 * @param level the number of the level
 */
public record BankAccount(int money, int level)
{
    /** The bank of a new player. */
    public static final BankAccount EMPTY = new BankAccount(0, 0);

    /**
     * Change the money.
     *
     * @param _money the new amount
     * @return the new account
     */
    public BankAccount withMoney(int _money)
    {
        return new BankAccount(_money, level);
    }

    /**
     * Change the level.
     *
     * @param _level the number of the new level
     * @return the new account
     */
    public BankAccount withLevel(int _level)
    {
        return new BankAccount(money, _level);
    }
}
