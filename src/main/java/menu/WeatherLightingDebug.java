package menu;

import game.controller.LiveWeatherController;
import game.data.OnlineWeatherDataAccess;
import game.interactor.gameModel.LiveWeatherInteractor;
import game.interactor.World;
import game.interactor.gameModel.daynight.DayClock;
import game.interactor.gameModel.daynight.SunPosition;
import game.interactor.gameModel.scene.cave.Caves;
import game.interactor.gameModel.scene.FilterScene;
import game.interactor.gameModel.scene.GameMapScene;
import game.interactor.gameModel.terrain.CaveEntrance;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.gameModel.terrain.Tree;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.gameModel.weather.RainPerspective;
import game.interactor.gameModel.weather.Weather;
import game.interactor.gameModel.weather.WeatherLayer;
import game.interactor.outputBoundaries.LiveWeatherOutputBoundary;
import game.interactor.outputData.LiveWeatherOutputData;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Floating "Weather + lighting (testing)" window ported from the older testing build.
 * Non-focusable and always on top so keyboard input stays with the game.
 */
public final class WeatherLightingDebug {

    private static final int CAVE_SEARCH_BLOCKS = 400;
    private static final int TREE_SEARCH_BLOCKS = 150;
    private static final int MINUTES_PER_DAY = 24 * 60;

    private static final double[] DAY_SECONDS = {0, FilterScene.DAY_SECONDS, 120, 30};
    private static final String[] DAY_LENGTHS = {
        "Day length: stopped",
        "Day length: 10 minutes (the game's)",
        "Day length: 2 minutes",
        "Day length: 30 seconds"
    };
    private static final int DEFAULT_DAY_LENGTH = 1;

    private WeatherLightingDebug() {}

    /** Creates the floating debug window (initially hidden) for the running game. */
    public static Handle create(Supplier<World> worldSupplier) {
        return create(findVisibleFrame(), worldSupplier);
    }

    /** Creates the floating debug window (initially hidden) attached to {@code owner}. */
    public static Handle create(JFrame owner, Supplier<World> worldSupplier) {
        return create(owner, worldSupplier, WeatherLightingDebug::fillsTheScreen);
    }

    /**
     * Creates the debug menu, initially hidden, for {@code owner}.
     *
     * @param fullScreen tells, each time the menu is shown, whether {@code owner} fills the
     *                   screen; it is then shown inside it, as no other window can be seen
     */
    static Handle create(JFrame owner, Supplier<World> worldSupplier,
                         Predicate<JFrame> fullScreen) {
        JComboBox<Weather> weather = new JComboBox<>(Weather.values());
        JLabel liveStatus = new JLabel("Live weather: off");
        LiveWeatherController liveWeather = new LiveWeatherController(
                new LiveWeatherInteractor(
                        new OnlineWeatherDataAccess(),
                        livePresenter(weather, liveStatus),
                        new FilterScene()));

        JComboBox<String> liveMode = new JComboBox<>(new String[] {
            "Live weather: off", "Live weather: a city...", "Live weather: guess from internet"
        });
        String[] lastCity = {"Toronto"};

        int vanishingDefault = (int) Math.round(RainPerspective.DEFAULT_VANISHING_OFFSET * 100);
        JSlider vanishing = new JSlider(-100, 300, vanishingDefault);
        JLabel vanishingLabel = new JLabel();
        Runnable showOffset = () -> vanishingLabel.setText(
                "Vanishing point: " + vanishing.getValue() + "% of screen height below centre"
                        + (Math.abs(vanishing.getValue()) > 50 ? " (off screen)" : ""));
        showOffset.run();

        int ovalDefault = (int) Math.round(RainPerspective.DEFAULT_OVAL_WIDTH * 100);
        JLabel ovalLabel = new JLabel("Vanishing oval width: " + ovalDefault + "% of screen");
        JSlider oval = new JSlider(0, 90, ovalDefault);

        int shapeDefault = 100;
        JLabel shapeLabel = new JLabel("Vanishing oval height: 100% of width (a circle)");
        JSlider shape = new JSlider(10, 100, shapeDefault);

        JLabel amountLabel = new JLabel("Amount (rain, snow, fog thickness): 100%");
        JSlider amount = new JSlider(0, 300, 100);

        JLabel speedLabel = new JLabel("Speed (rain, snow, fog drift): 100%");
        JSlider speed = new JSlider(25, 300, 100);

        JLabel timeLabel = new JLabel();
        JSlider time = new JSlider(
                0, MINUTES_PER_DAY - 1, (int) Math.round(DayClock.START_TIME * MINUTES_PER_DAY));
        Runnable labelTime = () -> {
            int minutes = time.getValue();
            timeLabel.setText(String.format("Time of day: %02d:%02d (sunlight %d%%)",
                    minutes / 60, minutes % 60,
                    Math.round(100 * SunPosition.at(minutes / (double) MINUTES_PER_DAY).daylight())));
        };
        labelTime.run();

        int cloudyDefault = (int) Math.round(Weather.CLOUDY.saturation() * 100);
        JLabel cloudyLabel = new JLabel("Cloudy saturation (colour kept): " + cloudyDefault + "%");
        JSlider cloudy = new JSlider(0, 100, cloudyDefault);

        JLabel goldenLabel = new JLabel("Golden hour (dawn/dusk glow): 100%");
        JSlider golden = new JSlider(0, 400, 100);

        JComboBox<String> dayLength = new JComboBox<>(DAY_LENGTHS);
        dayLength.setSelectedIndex(DEFAULT_DAY_LENGTH);

        JLabel caveLabel = new JLabel("Nearest cave: waiting for world...");
        JLabel treeLabel = new JLabel("Nearest tree: waiting for world...");
        JButton caveButton = new JButton("Enter nearest cave");
        JButton strike = new JButton("Lightning now");
        JButton quit = new JButton("Quit game");

        boolean[] syncing = {false};

        weather.addActionListener(e -> {
            if (syncing[0]) {
                return;
            }
            FilterScene filter = filterOf(worldSupplier.get());
            if (filter != null) {
                filter.requestWeather((Weather) weather.getSelectedItem());
            }
        });

        liveMode.addActionListener(e -> {
            if (syncing[0]) {
                return;
            }
            switch (liveMode.getSelectedIndex()) {
                case 1 -> {
                    String city = JOptionPane.showInputDialog(
                            liveMode, "Which city's weather?", lastCity[0]);
                    if (city == null || city.isBlank()) {
                        liveMode.setSelectedIndex(0);
                        return;
                    }
                    lastCity[0] = city.strip();
                    liveStatus.setText("Looking up " + lastCity[0] + "...");
                    liveWeather.useCity(lastCity[0]);
                }
                case 2 -> {
                    liveStatus.setText("Guessing where you are...");
                    liveWeather.useNearby();
                }
                default -> liveWeather.turnOff();
            }
        });

        vanishing.addChangeListener(e -> {
            showOffset.run();
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.perspective().setVanishingOffset(vanishing.getValue() / 100.0);
            }
        });

        oval.addChangeListener(e -> {
            ovalLabel.setText("Vanishing oval width: " + oval.getValue() + "% of screen"
                    + (oval.getValue() == 0 ? " (a point)" : ""));
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.perspective().setOvalWidth(oval.getValue() / 100.0);
            }
        });

        shape.addChangeListener(e -> {
            shapeLabel.setText("Vanishing oval height: " + shape.getValue() + "% of width"
                    + (shape.getValue() == 100 ? " (a circle)" : ""));
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.perspective().setOvalSquash(shape.getValue() / 100.0);
            }
        });

        amount.addChangeListener(e -> {
            amountLabel.setText("Amount (rain, snow, fog thickness): " + amount.getValue() + "%");
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.setRainAmount(amount.getValue() / 100.0);
            }
        });

        speed.addChangeListener(e -> {
            speedLabel.setText("Speed (rain, snow, fog drift): " + speed.getValue() + "%");
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.setRainSpeed(speed.getValue() / 100.0);
            }
        });

        time.addChangeListener(e -> {
            labelTime.run();
            if (syncing[0]) {
                return;
            }
            FilterScene filter = filterOf(worldSupplier.get());
            if (filter != null) {
                filter.requestTimeOfDay(time.getValue() / (double) MINUTES_PER_DAY);
            }
        });

        cloudy.addChangeListener(e -> {
            cloudyLabel.setText("Cloudy saturation (colour kept): " + cloudy.getValue() + "%"
                    + (cloudy.getValue() == 0 ? " (grey)" : ""));
            if (syncing[0]) {
                return;
            }
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.setCloudySaturation(cloudy.getValue() / 100.0);
            }
        });

        golden.addChangeListener(e -> {
            goldenLabel.setText("Golden hour (dawn/dusk glow): " + golden.getValue() + "%"
                    + (golden.getValue() == 0 ? " (none)" : golden.getValue() > 250 ? " (uber)" : ""));
            if (syncing[0]) {
                return;
            }
            FilterScene filter = filterOf(worldSupplier.get());
            if (filter != null) {
                filter.setGoldenHourStrength(golden.getValue() / 100.0);
            }
        });

        dayLength.addActionListener(e -> {
            if (syncing[0]) {
                return;
            }
            FilterScene filter = filterOf(worldSupplier.get());
            if (filter != null) {
                filter.setDayLengthSeconds(DAY_SECONDS[dayLength.getSelectedIndex()]);
            }
        });

        caveButton.addActionListener(e -> {
            World world = worldSupplier.get();
            if (world == null) {
                return;
            }
            Caves caves = world.getCaves();
            if (caves != null) {
                caves.requestToggleNearest(CAVE_SEARCH_BLOCKS * (double) TerrainCoordinates.BLOCK_SIZE_PX);
            }
        });

        strike.addActionListener(e -> {
            WeatherLayer layer = weatherLayerOf(worldSupplier.get());
            if (layer != null) {
                layer.strikeLightningSoon();
            }
        });

        quit.addActionListener(e -> System.exit(0));

        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 4));
        rows.add(weather);
        rows.add(liveMode);
        rows.add(liveStatus);
        rows.add(cloudyLabel);
        rows.add(cloudy);
        rows.add(caveLabel);
        rows.add(treeLabel);
        rows.add(caveButton);
        rows.add(vanishingLabel);
        rows.add(vanishing);
        rows.add(ovalLabel);
        rows.add(oval);
        rows.add(shapeLabel);
        rows.add(shape);
        rows.add(amountLabel);
        rows.add(amount);
        rows.add(speedLabel);
        rows.add(speed);
        rows.add(timeLabel);
        rows.add(time);
        rows.add(dayLength);
        rows.add(goldenLabel);
        rows.add(golden);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.add(strike);
        buttons.add(quit);
        rows.add(buttons);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(rows, BorderLayout.CENTER);

        JDialog window = new JDialog(owner, "Weather + lighting (testing)", false);
        window.setContentPane(panel);
        window.setSize(380, 830);
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        window.setLocation(usable.x + usable.width - window.getWidth() - 20, usable.y + 20);
        window.setAlwaysOnTop(true);
        window.setFocusableWindowState(false);

        World[] lastWorld = {null};
        long[] lastReadoutNanos = {0};

        Timer timer = new Timer(16, e -> {
            World world = worldSupplier.get();
            if (world == null) {
                if (lastWorld[0] != null) {
                    lastWorld[0] = null;
                    caveLabel.setText("Nearest cave: waiting for world...");
                    treeLabel.setText("Nearest tree: waiting for world...");
                    caveButton.setText("Enter nearest cave");
                }
                return;
            }
            FilterScene filter = world.getFilter();
            if (filter == null) {
                return;
            }
            WeatherLayer layer = filter.weatherLayer();

            if (world != lastWorld[0]) {
                lastWorld[0] = world;
                syncing[0] = true;
                try {
                    if (liveMode.getSelectedIndex() != 0) {
                        liveMode.setSelectedIndex(0);
                    }
                    weather.setSelectedItem(filter.getWeather());
                    vanishing.setValue((int) Math.round(layer.perspective().getVanishingOffset() * 100));
                    oval.setValue((int) Math.round(layer.perspective().getOvalWidth() * 100));
                    shape.setValue(shapeDefault);
                    layer.perspective().setOvalSquash(1.0);
                    amount.setValue((int) Math.round(layer.getRainAmount() * 100));
                    speed.setValue((int) Math.round(layer.getRainSpeed() * 100));
                    cloudy.setValue((int) Math.round(layer.getCloudySaturation() * 100));
                    golden.setValue((int) Math.round(filter.getGoldenHourStrength() * 100));
                    dayLength.setSelectedIndex(DEFAULT_DAY_LENGTH);
                    filter.setDayLengthSeconds(DAY_SECONDS[DEFAULT_DAY_LENGTH]);
                } finally {
                    syncing[0] = false;
                }
            }

            if (filter.hasRequests()) {
                return; // Until the game carries them out, the filter still shows what was before.
            }
            syncing[0] = true;
            try {
                if (weather.getSelectedItem() != filter.getWeather()) {
                    weather.setSelectedItem(filter.getWeather());
                }
                if (!time.getValueIsAdjusting()) {
                    int minutes = (int) Math.round(filter.clock().timeOfDay() * MINUTES_PER_DAY) % MINUTES_PER_DAY;
                    if (time.getValue() != minutes) {
                        time.setValue(minutes);
                    }
                }
            } finally {
                syncing[0] = false;
            }

            long now = System.nanoTime();
            if (now - lastReadoutNanos[0] >= 250_000_000L) {
                lastReadoutNanos[0] = now;
                Caves caves = world.getCaves();
                boolean inCave = caves != null && caves.isInCave();
                caveButton.setText(inCave ? "Leave cave" : "Enter nearest cave");

                double[] at = world.getPlayerLocation();
                GameMapScene map = world.getMap();
                if (at != null && map != null) {
                    caveLabel.setText(inCave
                            ? "In a cave: press Leave cave to go back up"
                            : caveReadout(map.terrain(), at[0], at[1]));
                    treeLabel.setText(treeReadout(map.trees(), at[0], at[1]));
                }
            }
        });
        return new Handle(owner, window, panel, timer, fullScreen);
    }

    /** Whether a window is the screen's full-screen window, which hides every other window. */
    private static boolean fillsTheScreen(JFrame frame) {
        return frame != null
                && frame.getGraphicsConfiguration().getDevice().getFullScreenWindow() == frame;
    }

    /** Controls a created debug window's visibility and lifecycle. */
    public static final class Handle {
        /** The gap between the menu and the edges of the game window, in full screen. */
        private static final int MARGIN = 20;

        private final JFrame owner;
        private final JDialog window;
        private final JPanel panel;
        private final Timer timer;
        private final Predicate<JFrame> fullScreen;
        /** The menu's box inside the game window, while shown there; null otherwise. */
        private JPanel inside;

        private Handle(JFrame owner, JDialog window, JPanel panel, Timer timer,
                       Predicate<JFrame> fullScreen) {
            this.owner = owner;
            this.window = window;
            this.panel = panel;
            this.timer = timer;
            this.fullScreen = fullScreen;
        }

        /**
         * Shows or hides the menu: in a window of its own, or, in full screen, where no other
         * window can be seen, inside the game window at its top right.
         */
        public void setVisible(boolean visible) {
            window.setVisible(false);
            takeOutOfGameWindow();
            if (!visible) {
                timer.stop();
                return;
            }
            timer.start();
            if (owner != null && fullScreen.test(owner)) {
                showInGameWindow();
            } else {
                window.setContentPane(panel);
                window.setVisible(true);
            }
        }

        private void showInGameWindow() {
            inside = new JPanel(new BorderLayout());
            inside.setBorder(BorderFactory.createLineBorder(java.awt.Color.GRAY, 2));
            inside.add(panel, BorderLayout.CENTER);
            // Clicks on it must not take the keys away from the game.
            unfocusable(inside);
            JLayeredPane layers = owner.getLayeredPane();
            int height = Math.min(window.getHeight(), layers.getHeight() - 2 * MARGIN);
            inside.setBounds(layers.getWidth() - window.getWidth() - MARGIN, MARGIN,
                    window.getWidth(), Math.max(height, 0));
            layers.add(inside, JLayeredPane.PALETTE_LAYER);
            inside.revalidate();
            layers.repaint();
        }

        private void takeOutOfGameWindow() {
            if (inside == null) {
                return;
            }
            JLayeredPane layers = owner.getLayeredPane();
            layers.remove(inside);
            inside.remove(panel);
            inside = null;
            layers.repaint();
        }

        private static void unfocusable(java.awt.Component component) {
            component.setFocusable(false);
            if (component instanceof java.awt.Container container) {
                for (java.awt.Component child : container.getComponents()) {
                    unfocusable(child);
                }
            }
        }

        public void onClosed(Runnable callback) {
            window.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    timer.stop();
                    callback.run();
                }
            });
        }
    }

    private static FilterScene filterOf(World world) {
        return world != null ? world.getFilter() : null;
    }

    private static WeatherLayer weatherLayerOf(World world) {
        FilterScene filter = filterOf(world);
        return filter != null ? filter.weatherLayer() : null;
    }

    private static JFrame findVisibleFrame() {
        for (Frame frame : Frame.getFrames()) {
            if (frame instanceof JFrame window && frame.isVisible()) {
                return window;
            }
        }
        return null;
    }

    private static LiveWeatherOutputBoundary livePresenter(
            JComboBox<Weather> weatherMenu, JLabel liveStatus) {
        return new LiveWeatherOutputBoundary() {
            @Override
            public void presentLiveWeather(LiveWeatherOutputData data) {
                SwingUtilities.invokeLater(() -> {
                    liveStatus.setText("<html>" + data.place() + ": " + data.conditions() + " &rarr; "
                            + data.gameWeather() + "<br><small>" + data.attribution() + "</small></html>");
                    weatherMenu.setSelectedItem(Weather.valueOf(data.gameWeather()));
                });
            }

            @Override
            public void presentLiveWeatherOff() {
                SwingUtilities.invokeLater(() -> liveStatus.setText("Live weather: off"));
            }

            @Override
            public void presentLiveWeatherFailure(String reason) {
                SwingUtilities.invokeLater(() -> liveStatus.setText("<html>" + reason + "</html>"));
            }
        };
    }

    private static String treeReadout(Trees trees, double x, double y) {
        if (trees == null) {
            return "Nearest tree: unavailable";
        }
        int blockX = TerrainCoordinates.pixelToBlock(x);
        int blockY = TerrainCoordinates.pixelToBlock(y);
        Tree nearest = null;
        double best = Double.MAX_VALUE;
        for (Tree tree : trees.within(
                blockX - TREE_SEARCH_BLOCKS, blockY - TREE_SEARCH_BLOCKS,
                blockX + TREE_SEARCH_BLOCKS, blockY + TREE_SEARCH_BLOCKS)) {
            double distance = Math.hypot(tree.blockX() - blockX, tree.blockY() - blockY);
            if (distance < best) {
                best = distance;
                nearest = tree;
            }
        }
        if (nearest == null) {
            return "Nearest tree: none within " + TREE_SEARCH_BLOCKS + " blocks";
        }
        long across = nearest.blockX() - blockX;
        long up = nearest.blockY() - blockY;
        return "Nearest tree: " + Math.round(best) + " blocks: "
                + Math.abs(across) + (across < 0 ? " left, " : " right, ")
                + Math.abs(up) + (up < 0 ? " down" : " up");
    }

    private static String caveReadout(Terrain terrain, double x, double y) {
        if (terrain == null) {
            return "Nearest cave: unavailable";
        }
        int block = TerrainCoordinates.BLOCK_SIZE_PX;
        List<CaveEntrance> near = terrain.caveEntrancesNear(x, y, CAVE_SEARCH_BLOCKS * (double) block);
        if (near.isEmpty()) {
            return "Nearest cave: none within " + CAVE_SEARCH_BLOCKS + " blocks";
        }
        CaveEntrance cave = near.get(0);
        long across = Math.round((cave.centreX() - x) / block);
        long up = Math.round((cave.centreY() - y) / block);
        if (Math.abs(across) <= 1 && Math.abs(up) <= 1) {
            return "Nearest cave: you're on it (" + terrain.blockAt(cave.minX(), cave.minY()) + ")";
        }
        return "Nearest cave: " + Math.round(cave.distanceTo(x, y) / block) + " blocks: "
                + Math.abs(across) + (across < 0 ? " left, " : " right, ")
                + Math.abs(up) + (up < 0 ? " down" : " up");
    }
}
