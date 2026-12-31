package fr.byxis.fireland.survival;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.backpack.BackpackPart;
import fr.byxis.fireland.survival.backpack.BackpackSettings;
import fr.byxis.fireland.survival.combat.ArmorListener;
import fr.byxis.fireland.survival.combat.CombatBars;
import fr.byxis.fireland.survival.combat.CombatSettings;
import fr.byxis.fireland.survival.combat.CombatTask;
import fr.byxis.fireland.survival.combat.Combats;
import fr.byxis.fireland.survival.combat.DamageReduction;
import fr.byxis.fireland.survival.combat.FightListener;
import fr.byxis.fireland.survival.combat.FightReferee;
import fr.byxis.fireland.survival.combat.FightRules;
import fr.byxis.fireland.survival.combat.FirearmLimit;
import fr.byxis.fireland.survival.combat.RefusalNotices;
import fr.byxis.fireland.survival.combat.WeaponFightListener;
import fr.byxis.fireland.survival.effect.BodyEffectListener;
import fr.byxis.fireland.survival.equipment.Equipment;
import fr.byxis.fireland.survival.equipment.EquipmentSettings;
import fr.byxis.fireland.survival.hallucination.Footsteps;
import fr.byxis.fireland.survival.hallucination.HallucinationRules;
import fr.byxis.fireland.survival.hallucination.HallucinationSettings;
import fr.byxis.fireland.survival.hallucination.HallucinationTask;
import fr.byxis.fireland.survival.hallucination.Illusions;
import fr.byxis.fireland.survival.hallucination.PacketIllusions;
import fr.byxis.fireland.survival.hallucination.PhantomPlaces;
import fr.byxis.fireland.survival.hallucination.Phantoms;
import fr.byxis.fireland.survival.infection.ArmorProtection;
import fr.byxis.fireland.survival.infection.Creatures;
import fr.byxis.fireland.survival.infection.InfectionCommand;
import fr.byxis.fireland.survival.infection.InfectionListener;
import fr.byxis.fireland.survival.infection.InfectionRepository;
import fr.byxis.fireland.survival.infection.InfectionRules;
import fr.byxis.fireland.survival.infection.InfectionSettings;
import fr.byxis.fireland.survival.infection.InfectionStatus;
import fr.byxis.fireland.survival.infection.InfectionTask;
import fr.byxis.fireland.survival.infection.Infections;
import fr.byxis.fireland.survival.infection.MythicCreatures;
import fr.byxis.fireland.survival.injury.BrokenLegRepository;
import fr.byxis.fireland.survival.injury.FallListener;
import fr.byxis.fireland.survival.injury.Injuries;
import fr.byxis.fireland.survival.injury.InjuryRules;
import fr.byxis.fireland.survival.injury.InjurySettings;
import fr.byxis.fireland.survival.injury.InjuryTask;
import fr.byxis.fireland.survival.injury.MorphineListener;
import fr.byxis.fireland.survival.mask.MaskListener;
import fr.byxis.fireland.survival.mask.MaskTask;
import fr.byxis.fireland.survival.mask.Masks;
import fr.byxis.fireland.survival.mask.SporeCloud;
import fr.byxis.fireland.survival.mask.SporeTask;
import fr.byxis.fireland.survival.remedy.Remedies;
import fr.byxis.fireland.survival.remedy.RemedyListener;
import fr.byxis.fireland.survival.screen.EquipmentScreen;
import fr.byxis.fireland.survival.screen.ScreenEffects;
import fr.byxis.fireland.survival.screen.ScreenListener;
import fr.byxis.fireland.survival.screen.ScreenSettings;
import fr.byxis.fireland.survival.stealth.Monsters;
import fr.byxis.fireland.survival.stealth.SeasonCalendar;
import fr.byxis.fireland.survival.stealth.SeasonCommand;
import fr.byxis.fireland.survival.stealth.ShotListener;
import fr.byxis.fireland.survival.stealth.Noise;
import fr.byxis.fireland.survival.stealth.Stealth;
import fr.byxis.fireland.survival.stealth.StealthListener;
import fr.byxis.fireland.survival.stealth.StealthReader;
import fr.byxis.fireland.survival.stealth.StealthRules;
import fr.byxis.fireland.survival.stealth.StealthSettings;
import fr.byxis.fireland.survival.stealth.Traces;
import fr.byxis.fireland.survival.thirst.SprintBlock;
import fr.byxis.fireland.survival.thirst.Thirst;
import fr.byxis.fireland.survival.thirst.ThirstCommand;
import fr.byxis.fireland.survival.thirst.ThirstListener;
import fr.byxis.fireland.survival.thirst.ThirstRepository;
import fr.byxis.fireland.survival.thirst.ThirstRules;
import fr.byxis.fireland.survival.thirst.ThirstSettings;
import fr.byxis.fireland.survival.thirst.ThirstTask;
import fr.byxis.fireland.survival.thirst.VanillaExperienceListener;
import fr.byxis.fireland.survival.vitals.HealthListener;
import fr.byxis.fireland.survival.vitals.LowHealthTask;
import fr.byxis.fireland.survival.vitals.RedScreen;
import java.time.Duration;
import java.time.InstantSource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * What acts on the body of a player. This is the only class that the plugin has to know: it creates the others.
 */
public class SurvivalModule
{
    private static final String THIRST_FILE = "thirst.yml";
    private static final String EQUIPMENT_FILE = "equipment.yml";
    private static final String BACKPACK_FILE = "backpacks.yml";
    private static final String INFECTION_FILE = "infections.yml";
    private static final String ARMOR_FILE = "armor.yml";
    private static final String MYTHIC_MOBS = "MythicMobs";
    private static final String INJURY_FILE = "injuries.yml";
    private static final String STEALTH_FILE = "stealth.yml";
    private static final String WEAPONMECHANICS = "WeaponMechanics";
    private static final String COMBAT_FILE = "combat.yml";
    private static final String SCREEN_FILE = "screen.yml";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final InstantSource m_clock = InstantSource.system();
    private final SessionStore<Thirst> m_thirst;
    private final ThirstRules m_thirstRules;
    private final SurvivalLinks m_links;
    private final Equipment m_equipment;
    private final SessionStore<InfectionStatus> m_infected;
    private final InfectionSettings m_infectionSettings;
    private final InfectionRules m_infectionRules;
    private final Infections m_infections;
    private final InjuryRules m_injuryRules;
    private final Injuries m_injuries;
    private final ItemCatalog m_items;
    private final StealthSettings m_stealthSettings;
    private final StealthRules m_stealthRules;
    private final Traces m_traces;
    private final SeasonCalendar m_seasons;
    private final StealthReader m_stealth;
    private final Monsters m_monsters;
    private final Noise m_noise;
    private final CombatSettings m_combatSettings;
    private final Combats m_combats;
    private final CombatBars m_combatBars;
    private final CommandSupport m_support;
    private final BackpackPart m_backpacks;

    /**
     * Create the module. Call it when the main world is loaded, before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link SurvivalSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _items    creates and recognizes the items
     * @param _links    what the module needs from the ones it does not know
     */
    public SurvivalModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                          Sessions _sessions, ItemCatalog _items, SurvivalLinks _links)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_links = _links;
        this.m_thirst = _sessions.add(new ThirstRepository(_database));
        this.m_thirstRules = new ThirstRules(ThirstSettings.from(load(THIRST_FILE)),
                RandomGenerator.getDefault()::nextDouble);
        this.m_infected = _sessions.add(new InfectionRepository(_database));
        this.m_infectionSettings = InfectionSettings.from(load(INFECTION_FILE));
        this.m_infectionRules = new InfectionRules(m_infectionSettings, RandomGenerator.getDefault()::nextDouble);
        this.m_infections = new Infections(m_infected, m_infectionRules, ArmorProtection.from(load(ARMOR_FILE)),
                _plugin.getServer().getPluginManager()::callEvent, _messages, m_clock);
        this.m_injuryRules = new InjuryRules(InjurySettings.from(load(INJURY_FILE)),
                RandomGenerator.getDefault()::nextDouble);
        this.m_injuries = new Injuries(_sessions.add(new BrokenLegRepository(_database)),
                _plugin.getServer().getPluginManager()::callEvent, _messages);
        this.m_items = _items;
        this.m_equipment = new Equipment(_plugin, _messages, _items, EquipmentSettings.from(load(EQUIPMENT_FILE)), _links);
        this.m_stealthSettings = StealthSettings.from(load(STEALTH_FILE));
        this.m_stealthRules = new StealthRules(m_stealthSettings);
        this.m_traces = new Traces(m_stealthSettings.traceDurations(), m_clock);
        this.m_seasons = new SeasonCalendar(_plugin.getServer().getWorlds().getFirst());
        this.m_monsters = new Monsters(m_stealthSettings.otherMonsters());
        this.m_noise = new Noise(m_traces, m_monsters, RandomGenerator.getDefault()::nextDouble);
        this.m_stealth = new StealthReader(m_stealthRules, m_stealthSettings.camouflage(), m_traces, _items,
                m_seasons::current);
        this.m_combatSettings = CombatSettings.from(load(COMBAT_FILE));
        this.m_combats = new Combats(m_combatSettings.length(), m_clock);
        this.m_combatBars = new CombatBars(_messages, m_combatSettings.length());
        this.m_support = new CommandSupport(_messages, _players);
        this.m_backpacks = new BackpackPart(_plugin, _database, m_support, _items,
                BackpackSettings.from(load(BACKPACK_FILE)), _links.isBunkerChest());
    }

    private ConfigurationSection load(String _file)
    {
        return ConfigurationFile.load(m_plugin.getDataPath(), _file, SurvivalModule.class.getClassLoader());
    }

    /**
     * Start the listeners and the tasks.
     */
    public void start()
    {
        register(new BodyEffectListener());
        startThirst();
        startInfection();
        startHallucinations();
        startMasksAndScreen();
        m_equipment.start();
        m_backpacks.start();
        startInjuries();
        startStealth();
        startCombat();
        startVitals();
    }

    private void startThirst()
    {
        register(new ThirstListener(m_thirst, m_thirstRules, m_infections, m_messages, m_clock));
        repeat(ThirstTask.PERIOD_TICKS, new ThirstTask(m_thirst, m_thirstRules, m_messages, m_clock)::run);
        repeat(1, new SprintBlock(this::isThirsty)::run);
        register(new VanillaExperienceListener());
    }

    private void startInfection()
    {
        boolean hasCreatures = m_plugin.getServer().getPluginManager().isPluginEnabled(MYTHIC_MOBS);
        register(new InfectionListener(m_infections, m_infectionSettings,
                hasCreatures ? new MythicCreatures(m_plugin.getLogger()) : Creatures.NONE));
        register(new RemedyListener(m_items, new Remedies(m_infections, m_infectionRules, m_messages),
                player -> m_infected.find(player.getUniqueId()).isPresent(), m_messages));
        repeat(InfectionTask.PERIOD_TICKS, new InfectionTask(m_infections, m_infectionRules, m_infectionSettings,
                m_messages, m_clock, RedScreen::show)::run);
    }

    private void startVitals()
    {
        register(new HealthListener(m_messages));
        repeat(LowHealthTask.PERIOD_TICKS, new LowHealthTask(m_infections, RedScreen::show)::run);
    }

    private void startHallucinations()
    {
        HallucinationSettings settings = HallucinationSettings.from(
                load(INFECTION_FILE).getConfigurationSection("hallucinations"));
        Illusions illusions = new PacketIllusions(settings.creature());
        Footsteps footsteps = new Footsteps(illusions, m_infections::isSuffering);
        Phantoms phantoms = new Phantoms(illusions,
                new PhantomPlaces(illusions, RandomGenerator.getDefault()::nextDouble), settings.phantomTime(),
                m_infections::isSuffering, m_clock);
        repeat(Footsteps.PERIOD_TICKS, footsteps::run);
        repeat(Phantoms.PERIOD_TICKS, phantoms::run);
        repeat(HallucinationTask.PERIOD_TICKS, new HallucinationTask(m_infections, m_infectionRules,
                new HallucinationRules(settings, RandomGenerator.getDefault()::nextDouble), footsteps, phantoms,
                m_clock)::run);
    }

    private void startMasksAndScreen()
    {
        ScreenEffects screen = new ScreenEffects(new EquipmentScreen(), Player::hasResourcePack,
                ScreenSettings.from(load(SCREEN_FILE)));
        register(new ScreenListener(screen));
        repeat(ScreenEffects.PERIOD_TICKS, screen::run);
        Masks masks = new Masks(m_items, m_infectionSettings.maskWear(), Player::hasResourcePack);
        register(new MaskListener(masks, m_infections));
        repeat(MaskTask.PERIOD_TICKS, new MaskTask(masks, m_infections)::run);
        repeat(SporeTask.PERIOD_TICKS, new SporeTask(new SporeCloud(), masks, m_infections, screen::breatheSpores,
                m_infectionSettings.sporeDamage())::run);
    }

    private void startInjuries()
    {
        register(new FallListener(m_injuries, m_injuryRules, m_links.isInNest()));
        register(new MorphineListener(m_items, m_injuries, m_messages));
        repeat(InjuryTask.PERIOD_TICKS, new InjuryTask(m_injuries)::run);
    }

    private void register(Listener _listener)
    {
        m_plugin.getServer().getPluginManager().registerEvents(_listener, m_plugin);
    }

    private void repeat(long _ticks, Consumer<Collection<? extends Player>> _task)
    {
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin,
                () -> _task.accept(m_plugin.getServer().getOnlinePlayers()), _ticks, _ticks);
    }

    private void startStealth()
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        register(new StealthListener(m_traces, m_stealth, m_stealthRules, m_monsters));
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            register(new ShotListener(m_noise, m_stealthRules, m_items));
        }
        else
        {
            m_plugin.getLogger().warning("WeaponMechanics is missing, so the shots do not bring the monsters");
        }
    }

    private void startCombat()
    {
        FightReferee referee = new FightReferee(new FightRules(m_combatSettings.minimumLevel()), m_links.fights(),
                new RefusalNotices(m_messages, m_clock));
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        register(new FightListener(m_combats, referee, m_combatBars, m_messages, plugins::callEvent));
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            register(new WeaponFightListener(referee));
        }
        repeat(CombatTask.PERIOD_TICKS, new CombatTask(m_combats, m_combatBars, m_messages)::run);
        register(new FirearmLimit(m_items, m_combatSettings.firearms(), m_messages,
                task -> m_plugin.getServer().getScheduler().runTask(m_plugin, task)));
        ConfigurationSection armor = load(ARMOR_FILE);
        register(new ArmorListener(DamageReduction.from(armor, "fire"), DamageReduction.from(armor, "wither")));
    }

    /**
     * Put the equipment away, then close and save the backpacks. Call it when the server stops, before the inventories are
     * saved and before the database closes.
     */
    public void stop()
    {
        m_equipment.stop();
        m_backpacks.stop();
    }

    /**
     * Tell if a connected player is thirsty: no sprint, and the health no longer comes back.
     *
     * @param _player the player
     * @return false if the player is not connected
     */
    public boolean isThirsty(UUID _player)
    {
        return m_thirst.find(_player).filter(m_thirstRules::isThirsty).isPresent();
    }

    /**
     * Tell if a player is in combat: they cannot travel, and leaving the server kills them.
     *
     * @param _player the player
     * @return whether a fight with another player is not over
     */
    public boolean isInCombat(UUID _player)
    {
        return m_combats.isFighting(_player);
    }

    /**
     * Get the time left before the end of a combat.
     *
     * @param _player the player
     * @return the time, or zero if the player is not in combat
     */
    public Duration remainingCombat(UUID _player)
    {
        return m_combats.remaining(_player);
    }

    /**
     * Get the last one who hit a player during their combat.
     *
     * @param _player the player
     * @return the attacker, or empty if nobody hit the player or if the combat is over
     */
    public Optional<UUID> attackerOf(UUID _player)
    {
        return m_combats.attackerOf(_player);
    }

    /**
     * Get the thirst of a connected player.
     *
     * @param _player the player
     * @return the thirst, or empty if the player is not connected
     */
    public Optional<Thirst> thirstOf(UUID _player)
    {
        return m_thirst.find(_player);
    }

    /**
     * Show to the staff the first backpack among some items.
     *
     * @param _viewer who looks
     * @param _items  what a player carries, connected or not
     */
    public void inspectBackpack(Player _viewer, Collection<ItemStack> _items)
    {
        m_backpacks.inspect(_viewer, _items);
    }

    /**
     * Close a backpack that a player looks at, before it leaves their inventory.
     *
     * @param _player   the player
     * @param _backpack any item. Nothing happens if it is not the open backpack
     */
    public void closeBackpack(Player _player, ItemStack _backpack)
    {
        m_backpacks.close(_player, _backpack);
    }

    /**
     * Let a player leave the game for a moment: their combat ends without a winner, and their parachute closes. The combat of
     * their opponents goes on.
     *
     * @param _player the player
     */
    public void interrupt(Player _player)
    {
        m_combats.leave(_player.getUniqueId());
        m_combatBars.hide(_player);
        m_equipment.closeParachute(_player);
    }

    /**
     * Get who is infected, and infect or heal someone.
     *
     * @return the infections
     */
    public Infections infections()
    {
        return m_infections;
    }

    /**
     * Get who has a broken leg, and break or heal one.
     *
     * @return the injuries
     */
    public Injuries injuries()
    {
        return m_injuries;
    }

    /**
     * Tell how well a player is hidden from the monsters now.
     *
     * @param _player a connected player
     * @return their stealth
     */
    public Stealth stealthOf(Player _player)
    {
        return m_stealth.read(_player);
    }

    /**
     * Make a player heard, as with a shot: the monsters notice them, and the close ones come. Call it on the main thread.
     *
     * @param _player   the player
     * @param _distance how far the monsters hear them, in blocks
     */
    public void makeNoise(Player _player, double _distance)
    {
        m_noise.spread(_player, _distance);
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new ThirstCommand(m_support, m_thirst), new InfectionCommand(m_support, m_infections),
                new SeasonCommand(m_messages, m_seasons), m_backpacks.command());
    }
}
