package menu;

import game.TestStorage;
import game.WorldGenerator;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the menu's real save restoration, renderer, input and return-to-menu wiring. */
class LoadMenuIntegrationTest {
    private final LinkedBlockingQueue<ScreenId> screens = new LinkedBlockingQueue<>();
    private final SaveListViewModel saves = new SaveListViewModel();
    private PanelManager panels;
    private JButton load;

    @Test
    void loadsSampleSaveAndCanExitAndLoadAgain() throws Exception {
        setup(WorldGenerator.SAMPLE);
        for (int session = 0; session < 2; session++) {
            SwingUtilities.invokeAndWait(() -> {
                load.doClick();
                assertFalse(load.isEnabled());
            });
            assertEquals(ScreenId.GAME, screens.poll(20, TimeUnit.SECONDS));
            try {
                SwingUtilities.invokeAndWait(() -> {
                    JPanel panel = gamePanel();
                    assertInstanceOf(GamePanel.class, panel);
                    assertTrue(panel.isFocusable());
                    // The game's input, and the keys held, let go of when the in-game menu opens.
                    assertEquals(2, panel.getKeyListeners().length);
                });
            } finally {
                saveAndQuit();
            }
            assertEquals(ScreenId.SAVES, screens.poll(10, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> assertTrue(load.isEnabled()));
        }
    }

    @Test
    void missingSaveStaysOnMenuAndAllowsRetry() throws Exception {
        setup("missing-load-menu-test-save");
        SwingUtilities.invokeAndWait(load::doClick);
        assertEquals(ScreenId.SAVES, screens.poll(10, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(load.isEnabled());
            assertTrue(descendants(panels.panelFor(ScreenId.SAVES))
                    .filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("Could not load")));
            saves.setOptions(List.of(new SaveListViewModel.Option(WorldGenerator.SAMPLE, WorldGenerator.SAMPLE)));
            load.doClick();
        });
        assertEquals(ScreenId.GAME, screens.poll(20, TimeUnit.SECONDS));
        saveAndQuit();
        assertEquals(ScreenId.SAVES, screens.poll(10, TimeUnit.SECONDS));
    }

    @Test
    void restoresSavedWorldWithCavesAndCanTick() throws Exception {
        TestStorage saves = new TestStorage();
        game.interactor.World loaded =
                saves.saveAndLoad("caves", WorldGenerator.generate(saves));
        loaded.tick();
        assertNotNull(loaded.getSnapshot());
    }
    @org.junit.jupiter.api.io.TempDir
    java.nio.file.Path root;
    private TestSaves testSaves;

    private void setup(String filename) throws Exception {
        testSaves = TestSaves.withSampleWorld(root);
        SwingUtilities.invokeAndWait(() -> {
            NavigationViewModel navigation = new NavigationViewModel();
            // These tests only navigate between the save picker and the game.
            panels = testSaves.panels(saves, navigation);
            navigation.addScreenListener(screens::add);
            saves.setOptions(List.of(new SaveListViewModel.Option(filename, filename)));
            load = descendants(panels.panelFor(ScreenId.SAVES))
                    .filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(button -> button.getText().equals("Load")).findFirst().orElseThrow();
        });
        screens.clear();
    }

    private static java.util.stream.Stream<java.awt.Component> descendants(java.awt.Container parent) {
        return Arrays.stream(parent.getComponents()).flatMap(component ->
                java.util.stream.Stream.concat(java.util.stream.Stream.of(component),
                        component instanceof java.awt.Container container
                                ? descendants(container) : java.util.stream.Stream.empty()));
    }
    /** Returns the game panel: the game screen holds it under the in-game menu. */
    private GamePanel gamePanel() {
        return descendants(panels.panelFor(ScreenId.GAME))
                .filter(GamePanel.class::isInstance).map(GamePanel.class::cast)
                .findFirst().orElseThrow();
    }

    /** Leaves the game with the in-game menu's Save and Quit. */
    private void saveAndQuit() throws Exception {
        SwingUtilities.invokeAndWait(() -> descendants(panels.panelFor(ScreenId.GAME))
                .filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> button.getText().equals("Save and Quit"))
                .findFirst().orElseThrow().doClick());
    }

    @Test
    void theMultiplayerListLeadsBackToTheTitle() throws Exception {
        setup(WorldGenerator.SAMPLE);
        SwingUtilities.invokeAndWait(() -> {
            JPanel list = panels.panelFor(ScreenId.MULTIPLAYER);
            assertInstanceOf(menu.view.MultiplayerMenuPanel.class, list);
            descendants(list).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(button -> button.getText().equals("Back")).findFirst().orElseThrow().doClick();
        });
        assertEquals(ScreenId.TITLE, screens.poll(5, TimeUnit.SECONDS));
    }
}
