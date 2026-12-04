package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import common.file.FileManager;
import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.save_list.SaveListViewModel.Option;

/**
 * Displays the save catalog's options and forwards the selected key to the Load callback.
 * The catalog lists local {@code .dat} files in {@code src/main/resources/saves},
 * relative to the application's working directory. See {@link FileManager#SAVE_DIRECTORY}.
 */
public final class SaveMenuPanel extends BackgroundMenuPanel {
    private static final String BACKGROUND_PATH = "/textures/menu/save-background.png";
    private static final Color TEXT_COLOR = new Color(240, 235, 220);
    private static final Color BUTTON_BACKGROUND = new Color(55, 67, 86);
    private static final Color BUTTON_HOVER = new Color(77, 96, 120);

    private final JComboBox<Option> saveList = new JComboBox<>();
    private final JButton loadButton;
    private final JButton backButton;
    private final JButton deleteButton;
    private final JButton createButton;
    private final JPanel buttons;
    private final JPanel confirmRow;
    private final JLabel confirmQuestion = new JLabel();
    /** The save waiting for Delete to be confirmed; null when nothing is asked. */
    private Option toDelete;
    private boolean loading;
    private final JLabel loadStatus = new JLabel();

    private final JLabel emptyMessage = new JLabel("No saved worlds found.");

    /**
     * Creates the screen with only Back and Load working.
     *
     * @param viewModel the saves to list
     * @param onLoad told the selected save's key
     * @param onBack run by Back
     */
    public SaveMenuPanel(SaveListViewModel viewModel, Consumer<String> onLoad,
                         Runnable onBack) {
        this(viewModel, onLoad, onBack, () -> {}, key -> {});
    }

    /**
     * Creates the screen.
     *
     * @param viewModel the saves to list, and the status line
     * @param onLoad told the selected save's key
     * @param onBack run by Back
     * @param onCreateNew run by Create New World
     * @param onDelete told the selected save's key, once Delete is confirmed on the screen; the
     *                 question is asked here, not in a dialog, which full screen would hide
     */
    public SaveMenuPanel(SaveListViewModel viewModel, Consumer<String> onLoad,
                         Runnable onBack, Runnable onCreateNew, Consumer<String> onDelete) {
        super(BACKGROUND_PATH, new GridBagLayout());
        setBackground(new Color(24, 29, 40));
        setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(new Color(34, 41, 55));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(151, 162, 176), 2),
                BorderFactory.createEmptyBorder(24, 32, 24, 32)));

        JLabel title = new JLabel("Load World", SwingConstants.CENTER);
        title.setFont(new Font(Font.SERIF, Font.BOLD, 38));
        title.setForeground(TEXT_COLOR);
        card.add(title, BorderLayout.NORTH);

        JLabel saveLabel = new JLabel("Saved world");
        saveLabel.setForeground(TEXT_COLOR);
        saveLabel.setLabelFor(saveList);
        saveList.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        saveList.setPreferredSize(new Dimension(360, 38));
        emptyMessage.setForeground(TEXT_COLOR);

        JPanel picker = new JPanel(new BorderLayout(0, 8));
        picker.setOpaque(false);
        picker.add(saveLabel, BorderLayout.NORTH);
        picker.add(saveList, BorderLayout.CENTER);
        picker.add(emptyMessage, BorderLayout.SOUTH);
        card.add(picker, BorderLayout.CENTER);

        loadButton = createButton("Load", () -> {
            if (saveList.getSelectedItem() instanceof Option selected) {
                onLoad.accept(selected.selectionKey());
            }
        });

        buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.setOpaque(false);
        backButton = createButton("Back", onBack);
        deleteButton = createButton("Delete World", () -> {
            if (saveList.getSelectedItem() instanceof Option selected) {
                askToDelete(selected);
            }
        });
        createButton = createButton("Create New World", onCreateNew);
        buttons.add(backButton);
        buttons.add(deleteButton);
        buttons.add(createButton);
        buttons.add(loadButton);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        loadStatus.setForeground(TEXT_COLOR);
        footer.add(loadStatus, BorderLayout.CENTER);
        confirmQuestion.setForeground(TEXT_COLOR);
        confirmRow = new JPanel(new BorderLayout(12, 0));
        confirmRow.setOpaque(false);
        JPanel confirmButtons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        confirmButtons.setOpaque(false);
        confirmButtons.add(createButton("Cancel", this::stopAsking));
        confirmButtons.add(createButton("Delete", () -> {
            Option chosen = toDelete;
            stopAsking();
            if (chosen != null) {
                onDelete.accept(chosen.selectionKey());
            }
        }));
        confirmRow.add(confirmQuestion, BorderLayout.CENTER);
        confirmRow.add(confirmButtons, BorderLayout.EAST);
        confirmRow.setVisible(false);
        JPanel rows = new JPanel();
        rows.setLayout(new javax.swing.BoxLayout(rows, javax.swing.BoxLayout.Y_AXIS));
        rows.setOpaque(false);
        rows.add(buttons);
        rows.add(confirmRow);
        footer.add(rows, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
        viewModel.addOptionsListener(this::showSaves);
        viewModel.addMessageListener(loadStatus::setText);
    }

    /** Asks, in place of the buttons, whether to delete a world. */
    private void askToDelete(Option save) {
        toDelete = save;
        confirmQuestion.setText("Delete '" + save.displayName() + "'? This can't be undone.");
        buttons.setVisible(false);
        confirmRow.setVisible(true);
        revalidate();
        repaint();
    }

    /** Puts the buttons back, deleting nothing. */
    private void stopAsking() {
        toDelete = null;
        confirmRow.setVisible(false);
        buttons.setVisible(true);
        revalidate();
        repaint();
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
        saveList.setEnabled(!loading && saveList.getItemCount() > 0);
        loadButton.setEnabled(!loading && saveList.getItemCount() > 0);
        deleteButton.setEnabled(!loading && saveList.getItemCount() > 0);
        backButton.setEnabled(!loading);
        createButton.setEnabled(!loading);
        loadButton.setText(loading ? "Loading..." : "Load");
        if (loading) {
            loadStatus.setText("");
        }
    }

    public void showLoadError(String message) {
        loadStatus.setText(message);
    }
    /** Makes a button in the menus' style; the New World screen uses it too. */
    static JButton createButton(String text, Runnable onClick) {
        JButton button = new JButton(text);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        button.setForeground(TEXT_COLOR);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBackground(BUTTON_BACKGROUND);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(113, 129, 151)),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(event -> {
            boolean hovering = button.isEnabled() && button.getModel().isRollover();
            button.setBackground(hovering ? BUTTON_HOVER : BUTTON_BACKGROUND);
        });
        button.addActionListener(event -> onClick.run());
        return button;
    }

    private void showSaves(List<Option> options) {
        Object previouslySelected = saveList.getSelectedItem();
        saveList.setModel(new DefaultComboBoxModel<>(options.toArray(Option[]::new)));
        if (previouslySelected != null && options.contains(previouslySelected)) {
            saveList.setSelectedItem(previouslySelected);
        }
        boolean hasSaves = !options.isEmpty();
        saveList.setEnabled(!loading && hasSaves);
        loadButton.setEnabled(!loading && hasSaves);
        deleteButton.setEnabled(!loading && hasSaves);
        emptyMessage.setVisible(!hasSaves);
    }
}
