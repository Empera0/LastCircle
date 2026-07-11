package org.empera.circle;

import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.barrel.BarrelSpawner;
import org.empera.circle.command.ArenaCommands;
import org.empera.circle.command.BarrelCommands;
import org.empera.circle.command.CircleCommand;
import org.empera.circle.command.KitCommand;
import org.empera.circle.command.LobbyCommand;
import org.empera.circle.command.MatchCommands;
import org.empera.circle.command.MenuCommand;
import org.empera.circle.command.ReloadCommand;
import org.empera.circle.command.TeamCommands;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.ReloadService;
import org.empera.circle.game.AutoStarter;
import org.empera.circle.game.BorderController;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.LobbyService;
import org.empera.circle.game.PlacedBlockTracker;
import org.empera.circle.gui.ChatPrompt;
import org.empera.circle.gui.GuiServices;
import org.empera.circle.gui.LobbyItems;
import org.empera.circle.gui.MenuManager;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;
import org.empera.circle.listener.BuildProtectionListener;
import org.empera.circle.listener.ColorDeathListener;
import org.empera.circle.listener.CountdownFreezeListener;
import org.empera.circle.listener.LobbyItemListener;
import org.empera.circle.listener.ParticipantGuardListener;
import org.empera.circle.listener.PlayerConnectionListener;
import org.empera.circle.listener.PlayerDeathListener;
import org.empera.circle.scoreboard.CircleScoreboard;
import org.empera.circle.stats.LoggingStatsSink;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

public final class CircleMain extends JavaPlugin {

    private BarrelSpawner barrelSpawner;
    private CircleScoreboard scoreboard;
    private AutoStarter autoStarter;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Messages messages = new Messages(this);
        ConfigManager configManager = new ConfigManager(this);
        configManager.loadAll();

        TeamManager teamManager = new TeamManager(configManager);
        TeamColorRegistry teamColorRegistry = new TeamColorRegistry(configManager, teamManager);
        ArenaManager arenaManager = new ArenaManager(this);
        BorderController borderController = new BorderController(this);
        LobbyService lobbyService = new LobbyService(this);
        KitService kitService = new KitService(this);
        GameManager gameManager = new GameManager(this, configManager, teamManager, arenaManager,
                borderController, lobbyService, kitService, messages);
        // Log-only for now; swap for a database/plugin-message sink when this server joins the
        // hub network and match stats need to be persisted centrally.
        gameManager.setStatsSink(new LoggingStatsSink(this));
        autoStarter = new AutoStarter(this, configManager, teamManager, gameManager, messages);
        scoreboard = new CircleScoreboard(this, teamManager, gameManager, messages);
        barrelSpawner = new BarrelSpawner(this, configManager, gameManager, messages);
        LobbyItems lobbyItems = new LobbyItems(messages);
        lobbyService.setPostArrival(lobbyItems::give);
        PlacedBlockTracker placedBlockTracker = new PlacedBlockTracker();
        // The sidebar is always on (hub arrivals must see the match state immediately), so the
        // match lifecycle hooks drive the barrel timer and reset per-match block tracking.
        gameManager.setLifecycleHooks(
                () -> {
                    placedBlockTracker.clear();
                    barrelSpawner.start();
                },
                () -> {
                    placedBlockTracker.clear();
                    barrelSpawner.stop();
                });

        MenuManager menuManager = new MenuManager();
        ChatPrompt chatPrompt = new ChatPrompt(this, messages);
        ReloadService reloadService = new ReloadService(this, configManager, teamManager,
                teamColorRegistry, kitService, messages, arenaManager);
        GuiServices guiServices = new GuiServices(this, configManager, teamManager, teamColorRegistry,
                arenaManager, gameManager, chatPrompt, lobbyService, kitService, messages, reloadService);

        getServer().getPluginManager().registerEvents(
                new ColorDeathListener(gameManager, teamManager, teamColorRegistry), this);
        getServer().getPluginManager().registerEvents(
                new PlayerConnectionListener(this, teamManager, scoreboard, gameManager,
                        lobbyService, lobbyItems), this);
        getServer().getPluginManager().registerEvents(
                new PlayerDeathListener(this, gameManager, teamManager, configManager), this);
        getServer().getPluginManager().registerEvents(
                new CountdownFreezeListener(gameManager, teamManager), this);
        getServer().getPluginManager().registerEvents(
                new ParticipantGuardListener(gameManager, teamManager, messages), this);
        getServer().getPluginManager().registerEvents(menuManager, this);
        getServer().getPluginManager().registerEvents(chatPrompt, this);
        getServer().getPluginManager().registerEvents(
                new LobbyItemListener(lobbyItems, menuManager, guiServices), this);
        getServer().getPluginManager().registerEvents(
                new BuildProtectionListener(gameManager, teamManager, placedBlockTracker, messages), this);

        CircleCommand circleCommand = new CircleCommand(messages);
        circleCommand.register(new ArenaCommands(configManager, arenaManager, messages));
        circleCommand.register(new TeamCommands(configManager, teamManager, teamColorRegistry, messages, gameManager));
        circleCommand.register(new BarrelCommands(configManager, messages));
        circleCommand.register(new ReloadCommand(reloadService, messages));
        circleCommand.register(new MenuCommand(menuManager, guiServices));
        circleCommand.register(new LobbyCommand(lobbyService, messages));
        circleCommand.register(new KitCommand(kitService, messages));
        circleCommand.register(new MatchCommands(gameManager, configManager, MatchCommands.Mode.START, messages));
        circleCommand.register(new MatchCommands(gameManager, configManager, MatchCommands.Mode.STOP, messages));

        var command = getCommand("circle");
        if (command != null) {
            command.setExecutor(circleCommand);
            command.setTabCompleter(circleCommand);
        }

        scoreboard.enable();
        autoStarter.enable();
    }

    @Override
    public void onDisable() {
        if (autoStarter != null) {
            autoStarter.disable();
        }
        if (barrelSpawner != null) {
            barrelSpawner.stop();
        }
        if (scoreboard != null) {
            scoreboard.disable();
        }
    }
}
