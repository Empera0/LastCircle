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
import org.empera.circle.game.AutoStarter;
import org.empera.circle.game.BorderController;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.LobbyService;
import org.empera.circle.gui.ChatPrompt;
import org.empera.circle.gui.GuiServices;
import org.empera.circle.gui.MenuManager;
import org.empera.circle.kit.KitService;
import org.empera.circle.stats.LoggingStatsSink;
import org.empera.circle.listener.ColorDeathListener;
import org.empera.circle.listener.CountdownFreezeListener;
import org.empera.circle.listener.PlayerConnectionListener;
import org.empera.circle.listener.PlayerDeathListener;
import org.empera.circle.scoreboard.CircleScoreboard;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

public final class CircleMain extends JavaPlugin {

    private BarrelSpawner barrelSpawner;
    private CircleScoreboard scoreboard;
    private AutoStarter autoStarter;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigManager configManager = new ConfigManager(this);
        configManager.loadAll();

        TeamManager teamManager = new TeamManager(configManager);
        TeamColorRegistry teamColorRegistry = new TeamColorRegistry(configManager, teamManager);
        ArenaManager arenaManager = new ArenaManager(this);
        BorderController borderController = new BorderController(this);
        LobbyService lobbyService = new LobbyService(this);
        KitService kitService = new KitService(this);
        GameManager gameManager = new GameManager(this, configManager, teamManager, arenaManager,
                borderController, lobbyService, kitService);
        // Log-only for now; swap for a database/plugin-message sink when this server joins the
        // hub network and match stats need to be persisted centrally.
        gameManager.setStatsSink(new LoggingStatsSink(this));
        autoStarter = new AutoStarter(this, configManager, teamManager, gameManager);
        scoreboard = new CircleScoreboard(this, teamManager, gameManager);
        barrelSpawner = new BarrelSpawner(this, configManager, gameManager);
        gameManager.setLifecycleHooks(
                () -> {
                    scoreboard.enable();
                    barrelSpawner.start();
                },
                () -> {
                    scoreboard.disable();
                    barrelSpawner.stop();
                });

        MenuManager menuManager = new MenuManager();
        ChatPrompt chatPrompt = new ChatPrompt(this);
        GuiServices guiServices = new GuiServices(this, configManager, teamManager, teamColorRegistry,
                arenaManager, gameManager, chatPrompt, lobbyService, kitService);

        getServer().getPluginManager().registerEvents(
                new ColorDeathListener(gameManager, teamManager, teamColorRegistry), this);
        getServer().getPluginManager().registerEvents(
                new PlayerConnectionListener(this, teamManager, scoreboard, gameManager), this);
        getServer().getPluginManager().registerEvents(
                new PlayerDeathListener(this, gameManager, teamManager, configManager), this);
        getServer().getPluginManager().registerEvents(
                new CountdownFreezeListener(gameManager), this);
        getServer().getPluginManager().registerEvents(menuManager, this);
        getServer().getPluginManager().registerEvents(chatPrompt, this);

        CircleCommand circleCommand = new CircleCommand();
        circleCommand.register(new ArenaCommands(configManager, arenaManager));
        circleCommand.register(new TeamCommands(configManager, teamManager, teamColorRegistry));
        circleCommand.register(new BarrelCommands(configManager));
        circleCommand.register(new ReloadCommand(configManager, teamManager, teamColorRegistry));
        circleCommand.register(new MenuCommand(menuManager, guiServices));
        circleCommand.register(new LobbyCommand(lobbyService));
        circleCommand.register(new KitCommand(kitService));
        circleCommand.register(new MatchCommands(gameManager, configManager, MatchCommands.Mode.START));
        circleCommand.register(new MatchCommands(gameManager, configManager, MatchCommands.Mode.STOP));

        var command = getCommand("circle");
        if (command != null) {
            command.setExecutor(circleCommand);
            command.setTabCompleter(circleCommand);
        }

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
