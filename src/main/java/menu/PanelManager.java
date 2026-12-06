package menu;

import common.InputBuffer;
import game.controller.GameController;
import game.controller.GameControllerBoundary;
import game.data.GamePersistenceBoundary;
import game.data.TextureFactory;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.wiki.MobPages;
import game.interactor.wiki.OperationPages;
import game.interactor.wiki.StatusPages;
import game.interactor.wiki.WeaponPages;
import game.interactor.wiki.WikiPage;
import game.interactor.gameModel.core.GameSettings;
import common.InitializeGameData;

import game.data.GameStorage;
import game.serverAccess.MultiplayerSession;
import game.serverAccess.ServerInputBoundary;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;

import menu.data_access.LocalSaveStorage;
import game.interactor.inputData.WorldState;
import menu.interface_adapter.delete_world.DeleteWorldController;
import menu.interface_adapter.delete_world.DeleteWorldPresenter;
import menu.interface_adapter.new_world.CreateWorldController;
import menu.interface_adapter.new_world.CreateWorldPresenter;
import menu.interface_adapter.new_world.NewWorldViewModel;
import menu.interface_adapter.save_world.SaveWorldController;
import menu.interface_adapter.save_world.SaveWorldPresenter;
import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.create_world.CreateWorldInteractor;
import menu.use_case.delete_world.DeleteWorldInteractor;
import menu.use_case.delete_world.SaveDeleter;
import menu.use_case.save_world.SaveWorldInteractor;
import java.util.concurrent.ThreadLocalRandom;
import menu.view.DeathMenu;
import menu.view.InGameMenu;
import menu.view.NewWorldPanel;
import menu.view.MultiplayerMenuPanel;
import menu.view.SaveMenuPanel;
import menu.view.SettingsMenuPanel;
import menu.view.SkinMenu;
import menu.view.WikiMenu;
import menu.view.StartMenuPanel;

/**
 * Assembles the Swing panels and maps screen IDs to them.
 * Owns the save menu's multiplayer connection while the screen is open.
 */

public class PanelManager {

    private static final System.Logger LOGGER = System.getLogger(PanelManager.class.getName());

    private final JPanel startMenuPanel;
    private final JPanel settingMenuPanel;
    private final SaveMenuPanel loadMenuPanel;
    private final NewWorldPanel newWorldPanel;
    private final NewWorldViewModel newWorldModel = new NewWorldViewModel();
    private final GamePersistenceBoundary saveStorage;
    private final SaveWorldController saveWorld;

    /** Whether the game being played is saved when its loop ends: set by Save and Quit. */
    private boolean saveOnExit;
    private final MultiplayerMenuPanel multiplayerPanel;
    private JPanel gameScreen = new GamePanel();
    private final GameAudio audio = new GameAudio();
    private boolean sessionActive;
    private final NavigationViewModel navigation;
    private final Supplier<ServerInputBoundary> connectToServer;

    /** The game being shared from the M menu: its session, or an attempt to make one. */
    private MultiplayerSession hostSession;
    private Object hostAttempt;

    /** The Multiplayer screen's session, which a visitor's game goes on using. */
    private MultiplayerSession browseSession;
    private Object browseAttempt;

    /** Whether the game being played is a visit to someone else's world. */
    private boolean visiting;

    /** Whether the visit ended because the host left. */
    private boolean hostLeft;

    /** The game being played: its panel, its keys, and the menus laid over it; null between games. */
    private GamePanel playingPanel;
    private InputBuffer playingInput;
    private HeldKeys heldKeys;
    private InGameMenu inGameMenu;
    private SkinMenu skinMenu;
    private WikiMenu wikiMenu;
    /** The wiki's pages about mobs, made before the game runs. */
    private List<WikiMenu.Entry> mobPages = List.of();
    private DeathMenu deathMenu;
    private GameControllerBoundary playingController;
    private World playingWorld;
    private String playingName;
    private WeatherLightingDebug.Handle debugMenu;

    /** Returns the world currently being played, or null between games. */
    public World currentWorld() {
        return playingWorld;
    }

    private void setDebugMenuVisible(boolean visible) {
        if (debugMenu == null) {
            if (!visible) {
                return;
            }
            debugMenu = WeatherLightingDebug.create(this::currentWorld);
            debugMenu.onClosed(() -> {
                if (inGameMenu != null) {
                    inGameMenu.setDebugMenuVisible(false);
                }
            });
        }
        debugMenu.setVisible(visible);
    }

    /**
     * Assembles the menus over the game's own save folder.
     */
    public PanelManager(
            StartMenuPanel startMenuPanel, SettingsMenuPanel settingsMenuPanel,
            SaveListViewModel saveList, GamePersistenceBoundary saveStorage, NavigationViewModel navigation,
            Supplier<ServerInputBoundary> connectToServer) {
        this(startMenuPanel, settingsMenuPanel, saveList, saveStorage, navigation, connectToServer,
                new LocalSaveStorage(LocalSaveStorage.SAVE_DIRECTORY),
                new LocalSaveStorage(LocalSaveStorage.SAVE_DIRECTORY));
    }

    /**
     * Assembles the menus, and the Create World, Delete World and Save World use cases, which
     * are wired here because creating a world starts a game, which these menus own.
     *
     * @param saveStorage loads and saves worlds
     * @param catalog lists the saves
     * @param deleter deletes saves
     */
    public PanelManager(
            StartMenuPanel startMenuPanel, SettingsMenuPanel settingsMenuPanel,
            SaveListViewModel saveList, GamePersistenceBoundary saveStorage, NavigationViewModel navigation,
            Supplier<ServerInputBoundary> connectToServer, SaveCatalog catalog, SaveDeleter deleter) {
        this.saveStorage = saveStorage;
        this.saveWorld = new SaveWorldController(
                new SaveWorldInteractor(saveStorage, catalog, new SaveWorldPresenter(saveList)));
        CreateWorldController createWorld = new CreateWorldController(new CreateWorldInteractor(
                catalog, () -> ThreadLocalRandom.current().nextLong(),
                new CreateWorldPresenter(newWorldModel, this::startNewWorld)));
        DeleteWorldController deleteWorld = new DeleteWorldController(
                new DeleteWorldInteractor(deleter, catalog, new DeleteWorldPresenter(saveList)));
        this.startMenuPanel = startMenuPanel;
        this.settingMenuPanel = settingsMenuPanel;
        this.navigation = navigation;
        this.connectToServer = connectToServer;
        Runnable onBack = () -> navigation.requestScreen(ScreenId.TITLE);
        this.newWorldPanel = new NewWorldPanel(newWorldModel, createWorld::create,
                () -> navigation.requestScreen(
                        saveList.options().isEmpty() ? ScreenId.TITLE : ScreenId.SAVES));
        this.multiplayerPanel = new MultiplayerMenuPanel(onBack, this::joinWorld);
        navigation.addScreenListener(screen -> {
            if (screen == ScreenId.NEW_WORLD && !newWorldModel.isCreating()) {
                newWorldPanel.reset();
            }
            if (screen == ScreenId.MULTIPLAYER) {
                openBrowsing();
            } else if (screen != ScreenId.GAME) {
                closeBrowsing();
            }
        });
        this.loadMenuPanel = new SaveMenuPanel(
                saveList,
                selectionKey -> loadGame(saveStorage, selectionKey),
                onBack,
                () -> navigation.requestScreen(ScreenId.NEW_WORLD),
                deleteWorld::delete);
    }

    /** Opens the in-game menu if it is closed, or closes it if it is open. */
    private void toggleInGameMenu() {
        if (inGameMenu == null || deathMenu.isVisible()) {
            return;
        }
        if (skinMenu.isVisible()) {
            closeSkinMenu();
        } else if (wikiMenu.isVisible()) {
            closeWikiMenu();
        } else if (inGameMenu.isVisible()) {
            closeInGameMenu();
        } else {
            openInGameMenu();
        }
    }

    /**
     * Shows the in-game menu over the game and gives it the keyboard, first
     * letting go of any keys held in the game, so the player stops walking. The
     * world stands still meanwhile, unless others are in it.
     */
    private void openInGameMenu() {
        openOverGame(inGameMenu);
        playingController.setPaused(true);
    }

    private void openOverGame(JPanel menu) {
        for (java.awt.event.KeyEvent release : heldKeys.releases(playingPanel)) {
            playingInput.keyReleased(release);
        }
        menu.setVisible(true);
        menu.requestFocusInWindow();
    }

    /** The player died: shows the death menu, in place of the in-game menu if that is open. */
    private void openDeathMenu() {
        if (deathMenu == null) {
            return;
        }
        inGameMenu.setVisible(false);
        skinMenu.setVisible(false);
        wikiMenu.setVisible(false);
        playingController.setPaused(false);
        openOverGame(deathMenu);
    }

    /** The death menu's Respawn. */
    private void respawn() {
        if (playingController == null) {
            return;
        }
        playingController.requestRespawn();
        deathMenu.setVisible(false);
        playingPanel.requestFocusInWindow();
    }

    /** Hides the in-game menu and gives the keyboard back to the game. */
    private void closeInGameMenu() {
        if (inGameMenu == null) {
            return;
        }
        inGameMenu.setVisible(false);
        playingController.setPaused(false);
        playingPanel.requestFocusInWindow();
    }

    /** The in-game menu's Skin: shows the skins in its place, the game staying as it is. */
    private void openSkinMenu() {
        inGameMenu.setVisible(false);
        skinMenu.showWorn(playingWorld.getPlayerSkin().getId());
        openOverGame(skinMenu);
    }

    /** The skin menu's Cancel: back to the in-game menu. */
    private void closeSkinMenu() {
        skinMenu.setVisible(false);
        openInGameMenu();
    }

    /**
     * The in-game menu's Wiki: shows the wiki in its place, the game staying as it is. Its weapon
     * pages are made afresh, for how long attacks take in the skin the player wears now.
     */
    private void openWikiMenu() {
        inGameMenu.setVisible(false);
        List<WikiMenu.Entry> operations = new OperationPages(new TextureFactory())
                .pages(playingWorld.getPlayerSkin()).stream().map(PanelManager::wikiEntry).toList();
        List<WikiMenu.Entry> weapons = new WeaponPages(new TextureFactory())
                .pages(playingWorld.getPlayerSkin()).stream().map(PanelManager::wikiEntry).toList();
        List<WikiMenu.Entry> statuses = new StatusPages(new TextureFactory())
                .pages().stream().map(PanelManager::wikiEntry).toList();
        wikiMenu.show(new WikiMenu.Category("Operations", operations), List.of(
                new WikiMenu.Category("Weapons", weapons),
                new WikiMenu.Category("Mobs", mobPages),
                new WikiMenu.Category("Statuses", statuses)));
        openOverGame(wikiMenu);
    }

    /** The wiki's Back: back to the in-game menu. */
    private void closeWikiMenu() {
        wikiMenu.setVisible(false);
        openInGameMenu();
    }

    /** Puts a page of the wiki the way the wiki menu shows it. */
    private static WikiMenu.Entry wikiEntry(WikiPage page) {
        Texture picture = page.picture();
        return new WikiMenu.Entry(page.title(),
                new WikiMenu.Picture() {
                    @Override
                    public java.awt.Image image() {
                        return picture.getImage();
                    }

                    @Override
                    public void advance() {
                        picture.tick();
                    }
                },
                page.stats().stream()
                        .map(stat -> new WikiMenu.Stat(stat.label(), stat.value())).toList(),
                page.sections().stream()
                        .map(section -> new WikiMenu.Section(section.heading(), section.text()))
                        .toList());
    }

    /** The skin menu's Apply: puts the skin on, and goes back to the game to see it. */
    private void applySkin(String id) {
        playingController.requestSkin(Skin.of(id));
        skinMenu.setVisible(false);
        closeInGameMenu();
    }

    /** Makes the skin menu, with a picture of the player standing in each skin. */
    private SkinMenu createSkinMenu() {
        TextureFactory textures = new TextureFactory();
        List<SkinMenu.Option> options = Arrays.stream(Skin.values()).map(skin -> {
            Texture standing = textures.loadTexture(skin.getTexturePath() + "/rest",
                    2 * GameSettings.PLAYER_WIDTH, 2 * GameSettings.PLAYER_HEIGHT);
            return new SkinMenu.Option(skin.getId(), standing.getImage(),
                    standing.getWidth(), standing.getHeight());
        }).toList();
        return new SkinMenu(options, this::applySkin, this::closeSkinMenu);
    }

    /**
     * The in-game menu's Activate multiplayer toggle. In one's own world it
     * offers the world to others; in someone else's, switching it off leaves.
     */
    private void setMultiplayer(boolean on) {
        if (visiting) {
            if (!on) {
                endGame();
            }
            return;
        }
        if (on) {
            startHosting();
        } else {
            stopHosting();
            inGameMenu.showConnection(InGameMenu.Connection.OFF);
        }
    }

    /** Connects, offers the world being played, and shares the game once offered. */
    private void startHosting() {
        if (hostSession != null || hostAttempt != null) {
            return;
        }
        inGameMenu.showConnection(InGameMenu.Connection.CONNECTING);
        Object attempt = new Object();
        hostAttempt = attempt;
        connect(session -> {
            if (hostAttempt != attempt || playingController == null) {
                // Switched off, or the game ended, while connecting.
                session.close();
                return;
            }
            hostAttempt = null;
            hostSession = session;
            InGameMenu menu = inGameMenu;
            session.setListener(new MultiplayerSession.Listener() {
                @Override
                public void hosted(String worldId) {
                    SwingUtilities.invokeLater(() -> {
                        if (hostSession == session) {
                            menu.showConnection(InGameMenu.Connection.CONNECTED);
                        }
                    });
                }

                @Override
                public void disconnected() {
                    SwingUtilities.invokeLater(() -> {
                        if (hostSession == session) {
                            stopHosting();
                            menu.showConnection(InGameMenu.Connection.FAILED);
                        }
                    });
                }
            });
            session.host(playingName, playingWorld.getSeed(), playingWorld.getSky());
            playingController.setMultiplayer(session, true);
        }, () -> {
            if (hostAttempt == attempt) {
                hostAttempt = null;
                if (inGameMenu != null) {
                    inGameMenu.showConnection(InGameMenu.Connection.FAILED);
                }
            }
        });
    }

    /** Stops sharing the game: the world closes for its visitors. */
    private void stopHosting() {
        hostAttempt = null;
        MultiplayerSession session = hostSession;
        hostSession = null;
        if (session != null) {
            if (playingController != null) {
                playingController.setMultiplayer(null, false);
            }
            session.leave();
            session.close();
        }
    }

    /** The Multiplayer screen opened: connects, if not yet, and asks for the worlds. */
    private void openBrowsing() {
        if (browseSession != null) {
            browseSession.list();
            return;
        }
        if (browseAttempt != null) {
            return;
        }
        multiplayerPanel.showServerUnreachable(false);
        Object attempt = new Object();
        browseAttempt = attempt;
        connect(session -> {
            if (browseAttempt != attempt) {
                session.close();
                return;
            }
            browseAttempt = null;
            browseSession = session;
            session.setListener(browsingListener(session));
            session.list();
        }, () -> {
            if (browseAttempt == attempt) {
                browseAttempt = null;
                multiplayerPanel.showServerUnreachable(true);
            }
        });
    }

    /** Hears the worlds, a join, and the world closing, for the Multiplayer screen's session. */
    private MultiplayerSession.Listener browsingListener(MultiplayerSession session) {
        return new MultiplayerSession.Listener() {
            @Override
            public void worlds(List<MultiplayerSession.WorldInfo> worlds) {
                SwingUtilities.invokeLater(() -> multiplayerPanel.showWorlds(worlds));
            }

            @Override
            public void joined(MultiplayerSession.JoinedWorld world) {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession == session && !sessionActive) {
                        startVisit(world);
                    }
                });
            }

            @Override
            public void closed() {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession == session && visiting) {
                        hostLeft = true;
                        endGame();
                    }
                });
            }

            @Override
            public void disconnected() {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession != session) {
                        return;
                    }
                    browseSession = null;
                    if (visiting) {
                        endGame();
                    } else {
                        multiplayerPanel.showServerUnreachable(true);
                    }
                });
            }
        };
    }

    /** Left the Multiplayer screen, not for a visit: disconnects. */
    private void closeBrowsing() {
        browseAttempt = null;
        MultiplayerSession session = browseSession;
        if (session != null && !visiting) {
            browseSession = null;
            session.close();
        }
    }

    /** The Multiplayer screen's Join button. */
    private void joinWorld(String worldId) {
        if (browseSession != null && !sessionActive) {
            multiplayerPanel.showNote("");
            browseSession.join(worldId);
        }
    }

    /** Starts a visit to someone else's world: a new world from their seed, not saved. */
    private void startVisit(MultiplayerSession.JoinedWorld world) {
        MultiplayerSession session = browseSession;
        startGame(new InitializeGameData(false, null, world.seed(), "visitor"), world.name(),
                new GameStorage(), session, world.sky(), false);
    }

    /** Ends the game being played, without saving it. */
    private void endGame() {
        if (playingController != null) {
            playingController.requestExit();
        }
    }

    /**
     * Connects to the server away from the Swing thread, then, on the Swing
     * thread, hands over a session or says it failed.
     */
    private void connect(Consumer<MultiplayerSession> onConnected, Runnable onFailed) {
        new SwingWorker<ServerInputBoundary, Void>() {
            @Override
            protected ServerInputBoundary doInBackground() {
                return connectToServer.get();
            }

            @Override
            protected void done() {
                try {
                    onConnected.accept(new MultiplayerSession(get()));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    onFailed.run();
                } catch (ExecutionException | RuntimeException exception) {
                    LOGGER.log(System.Logger.Level.WARNING,
                            "Could not connect to the multiplayer server", exception);
                    onFailed.run();
                }
            }
        }.execute();
    }

    public JPanel panelFor(ScreenId screen) {
        return switch (screen) {
            case TITLE -> startMenuPanel;
            case SAVES -> loadMenuPanel;
            case MULTIPLAYER -> multiplayerPanel;
            case NEW_WORLD -> newWorldPanel;
            case SETTINGS -> settingMenuPanel;
            case GAME -> gameScreen;
        };
    }

    /** Loads a save and plays it. */
    private void loadGame(GamePersistenceBoundary saveStorage, String selectionKey) {
        startGame(new InitializeGameData(true, selectionKey, 0L, null), selectionKey,
                saveStorage, null, null, false);
    }

    /**
     * Starts a new world of one's own, saving it first so it is listed however the game ends.
     *
     * @param name its name, which no save uses
     * @param seed the seed to build it from
     */
    private void startNewWorld(String name, long seed) {
        if (sessionActive) {
            newWorldModel.setCreating(false);
            return;
        }
        startGame(new InitializeGameData(false, name, seed, "player1"), name,
                saveStorage, null, null, true);
    }

    /** The in-game and death menus' Save and Quit, or Leave World for a visitor. */
    private void saveAndQuit() {
        if (playingController == null) {
            return;
        }
        saveOnExit = !visiting;
        playingController.requestExit();
    }

    /**
     * Builds a game off the Swing thread, then starts both game threads: a
     * save of one's own, or, given a session, a visit to someone else's world.
     *
     * @param data how to make the world
     * @param name the world's name, offered to others when hosting
     * @param storage where saves are loaded from
     * @param visit the session to visit through, or null for one's own world
     * @param sky the host's time and weather to start with, when visiting
     * @param isNew whether this is a new world, saved before it is played
     */
    private void startGame(InitializeGameData data, String name, GamePersistenceBoundary storage,
            MultiplayerSession visit, String sky, boolean isNew) {
        if (sessionActive) {
            return;
        }
        sessionActive = true;
        loadMenuPanel.setLoading(true);

        GameSettings.FRAME_WIDTH = WindowManager.FRAME_WIDTH;
        GameSettings.FRAME_HEIGHT = WindowManager.FRAME_HEIGHT;
        GamePanel panel = new GamePanel();
        InputBuffer input = new InputBuffer();
        HeldKeys held = new HeldKeys();
        panel.addKeyListener(input);
        panel.addKeyListener(held);
        panel.setFocusable(true);
        panel.setFocusTraversalKeysEnabled(false);
        World world = new World(storage, new TextureFactory());
        GameRenderer renderer = new GameRenderer(new GameView(panel, audio),
                GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
        InGameMenu menu = new InGameMenu(this::setMultiplayer, this::setDebugMenuVisible,
                this::closeInGameMenu, this::saveAndQuit, this::openSkinMenu,
                this::openWikiMenu);
        SkinMenu skins = createSkinMenu();
        WikiMenu wiki = new WikiMenu(GameSettings.FPS, this::closeWikiMenu);
        List<List<WikiMenu.Entry>> mobs = new java.util.ArrayList<>();
        DeathMenu death = new DeathMenu(this::respawn, this::saveAndQuit);
        GameControllerBoundary controller = new GameController(world, renderer, input,
                () -> gameEnded(renderer), this::toggleInGameMenu, this::openDeathMenu);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.initializeGame(data);
                // Before the game runs: its mobs are made to be looked at, then let go of.
                mobs.add(new MobPages(new TextureFactory()).pages().stream()
                        .map(PanelManager::wikiEntry).toList());
                audio.load(Sound.getFiles());
                if (isNew) {
                    // Before the loop starts, so nothing changes the world while it is written.
                    storage.saveGame(name, world);
                }
                if (sky != null) {
                    world.applySky(sky);
                }
                // Build the first frame here so restoration/rendering failures remain load failures.
                renderer.submitSnapshot(world.getSnapshot());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    playingPanel = panel;
                    playingInput = input;
                    heldKeys = held;
                    inGameMenu = menu;
                    skinMenu = skins;
                    wikiMenu = wiki;
                    mobPages = mobs.getFirst();
                    deathMenu = death;
                    playingController = controller;
                    playingWorld = world;
                    playingName = name;
                    visiting = visit != null;
                    hostLeft = false;
                    saveOnExit = false;
                    menu.setVisiting(visiting);
                    death.setVisiting(visiting);
                    if (visiting) {
                        controller.setMultiplayer(visit, false);
                        menu.showConnection(InGameMenu.Connection.CONNECTED);
                    }
                    gameScreen = new GameScreen(panel, menu, skins, wiki, death);
                    navigation.requestScreen(ScreenId.GAME);
                    renderer.start();
                    // Before the game starts: a player who is dead already gets the death menu,
                    // which then takes the keyboard.
                    SwingUtilities.invokeLater(panel::requestFocusInWindow);
                    controller.start();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    startFailed(exception, visit != null);
                } catch (ExecutionException | RuntimeException exception) {
                    renderer.stop();
                    Throwable cause = exception instanceof ExecutionException
                            ? exception.getCause() : exception;
                    if (isNew) {
                        createFailed(cause);
                    } else {
                        startFailed(cause, visit != null);
                    }
                } finally {
                    loadMenuPanel.setLoading(false);
                    if (isNew) {
                        newWorldModel.setCreating(false);
                    }
                }
            }
        }.execute();
    }

    /** The game ended, by Save and Quit, Leave World or the host leaving: back to where it was started from. */
    private void gameEnded(GameRenderer renderer) {
        renderer.stop();
        stopHosting();
        if (saveOnExit && playingWorld != null) {
            // Other players are moved by their own computers; they are not part of this save.
            playingWorld.synchronize(new WorldState());
            saveWorld.save(playingName, playingWorld);
        }
        saveOnExit = false;
        if (debugMenu != null) {
            debugMenu.setVisible(false);
        }
        boolean wasVisit = visiting;
        inGameMenu = null;
        skinMenu = null;
        if (wikiMenu != null) {
            wikiMenu.setVisible(false); // Stops its pictures moving.
        }
        wikiMenu = null;
        deathMenu = null;
        playingPanel = null;
        playingInput = null;
        heldKeys = null;
        playingController = null;
        playingWorld = null;
        playingName = null;
        visiting = false;
        sessionActive = false;
        if (!wasVisit) {
            navigation.requestScreen(ScreenId.SAVES);
            return;
        }
        if (browseSession != null && !hostLeft) {
            browseSession.leave();
        }
        multiplayerPanel.showNote(hostLeft ? "The host left the world." : "");
        navigation.requestScreen(ScreenId.MULTIPLAYER);
    }

    /** A new world could not be made or saved: say so on the New World screen. */
    private void createFailed(Throwable exception) {
        sessionActive = false;
        LOGGER.log(System.Logger.Level.WARNING, "Could not create the world", exception);
        newWorldModel.setMessage("Could not create the world.");
    }

    private void startFailed(Throwable exception, boolean wasVisit) {
        if (wasVisit) {
            sessionActive = false;
            LOGGER.log(System.Logger.Level.WARNING, "Could not start the visit", exception);
            multiplayerPanel.showNote("Could not start that world.");
            navigation.requestScreen(ScreenId.MULTIPLAYER);
            return;
        }
        loadFailed(exception);
    }

    private void loadFailed(Throwable exception) {
        sessionActive = false;
        navigation.requestScreen(ScreenId.SAVES);
        System.getLogger(PanelManager.class.getName())
                .log(System.Logger.Level.WARNING, "Could not load the selected world", exception);
        loadMenuPanel.showLoadError("Could not load the selected world. Check that the save is compatible.");
    }



    /** The game panel, with the menus laid over its middle when they are open. */
    private static final class GameScreen extends JPanel {

        private final GamePanel game;
        private final List<JPanel> menus;

        GameScreen(GamePanel game, JPanel... menus) {
            super(null);
            this.game = game;
            this.menus = List.of(menus);
            // Added first, so they are drawn over the game.
            for (JPanel menu : menus) {
                menu.setVisible(false);
                add(menu);
            }
            add(game);
        }

        /** The menus overlap the game, so a repaint of the game must repaint them too. */
        @Override
        public boolean isOptimizedDrawingEnabled() {
            return false;
        }

        @Override
        public void doLayout() {
            game.setBounds(0, 0, getWidth(), getHeight());
            for (JPanel menu : menus) {
                java.awt.Dimension size = menu.getPreferredSize();
                menu.setBounds((getWidth() - size.width) / 2, (getHeight() - size.height) / 2,
                        size.width, size.height);
            }
        }
    }
}
