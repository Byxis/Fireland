package fr.byxis.player.scoreboard;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.survival.infection.Infection;
import fr.byxis.fireland.survival.stealth.Stealth;
import fr.byxis.player.primes.PrimeEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

public class SideBoardManager
{

    private final Fireland m_main;

    public SideBoardManager(Fireland _main)
    {
        m_main = _main;
    }

    public void updateSideBoard(Player _p, Scoreboard _mainBoard, Scoreboard _playerBoard)
    {
        for (Team team : _mainBoard.getTeams())
        {
            Team playerTeam = _playerBoard.registerNewTeam(team.getName());
            playerTeam.setDisplayName(team.getDisplayName());
            playerTeam.setPrefix(team.getPrefix());
            playerTeam.setSuffix(team.getSuffix());
            playerTeam.setColor(team.getColor());
            playerTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, team.getOption(Team.Option.NAME_TAG_VISIBILITY));
            for (String entry : team.getEntries())
            {
                playerTeam.addEntry(entry);
            }
        }

        Objective obj;

        if (_playerBoard.getObjective("fireland") == null)
            obj = _playerBoard.registerNewObjective("fireland", "dummy");
        else
            obj = _playerBoard.getObjective("fireland");

        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.setDisplayName("§f§lStatistiques");

        // Remplacer 'getMoney(player)' et 'getTokens(player)' par les méthodes pour
        // obtenir l'argent et les jetons du joueur
        Score line1 = obj.getScore("§7-");
        Score line2 = obj.getScore("§7- ");
        Score none1 = obj.getScore("");
        Score none2 = obj.getScore(" ");
        Score money = obj.getScore(getMoneyText(_p));
        Score bank = obj.getScore(getBankText(_p));
        Score infect = obj.getScore(getStateText(_p));
        Score discretion = obj.getScore(getDiscretionText(_p));
        Score rang = obj.getScore(getRankText(_p));

        line2.setScore(8);
        none2.setScore(7);
        money.setScore(6);
        bank.setScore(5);
        infect.setScore(4);
        discretion.setScore(3);
        rang.setScore(2);
        none1.setScore(1);
        line1.setScore(0);

        _p.setScoreboard(_playerBoard);

        /*
         * 
         * Score line1 = objective.getScore("§7-"); Score line2 =
         * objective.getScore("§7- "); Score none1 = objective.getScore(""); Score none2
         * = objective.getScore(" "); Score money = objective.getScore(getMoneyText(p));
         * Score bank = objective.getScore(getBankText(p)); Score infect =
         * objective.getScore(getStateText(p)); Score discretion =
         * objective.getScore(getDiscretionText(p)); Score rang =
         * objective.getScore(getRankText(p));
         * 
         * line2.setScore(8); none2.setScore(7); money.setScore(6); bank.setScore(5);
         * infect.setScore(4); discretion.setScore(3); rang.setScore(2);
         * none1.setScore(1); line1.setScore(0); setPlayerScoreboard(p, board);
         * p.setScoreboard(board);
         */
    }

    private String getMoneyText(Player p)
    {
        return "§8Monnaie : §6" + Math.round(Fireland.getEconomy().wallet().balance(p).doubleValue()) + "$§r" + "  §8| §b"
                + Fireland.getEconomy().tokens().balance(p.getUniqueId()).map(String::valueOf).orElse("?") + "§r⛁";
    }

    private String getBankText(Player p)
    {
        return "§8Banque : §6" + Fireland.getEconomy().bank().account(p).money() + "$§r";
    }

    private String getStateText(Player p)
    {
        String state = "";
        Infection infection = Fireland.getSurvival().infections().find(p.getUniqueId()).orElse(null);
        if (infection != null)
        {
            state += "§2Infection " + LegacyComponentSerializer.legacySection()
                    .serialize(Fireland.getMessages().text(p, infection.kind()));
        }
        if (Fireland.getSurvival().isThirsty(p.getUniqueId()))
        {
            if (!state.isEmpty())
            {
                state += "§7, ";
            }
            state += "§3assoiffé";
        }
        if (p.getFoodLevel() <= 6)
        {
            if (!state.isEmpty())
            {
                state += "§7, ";
            }
            state += "§caffamé";
        }
        if (state.isEmpty())
        {
            state = "§7sain";
        }
        return "§8État : " + state;
    }

    private String getDiscretionText(Player p)
    {
        Stealth stealth = Fireland.getSurvival().stealthOf(p);

        String prime = "";
        if (PrimeEvent.getConfig().getConfig().contains(p.getUniqueId().toString()))
        {
            prime = " §c(Recherché)";
        }

        return "§8Discretion : " + colorOf(stealth) + Math.round(stealth.score()) + "%" + prime;
    }

    private static String colorOf(Stealth _stealth)
    {
        if (_stealth.hasFired())
        {
            return "§4";
        }
        if (_stealth.isCamouflaged())
        {
            return "§2";
        }
        return _stealth.hasLamp() ? "§e" : "§7";
    }

    private String getRankText(Player p)
    {
        String rank = LegacyComponentSerializer.legacySection()
                .serialize(Fireland.getMessages().text(p, Fireland.getProgression().nations().rankNameOf(p)));
        return "§8Niveau : §7" + rank + " §8(Niv. " + Fireland.getProgression().levels().levelOf(p) + ")";
    }
}
