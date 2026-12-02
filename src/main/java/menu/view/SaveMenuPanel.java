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
import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.save_list.SaveListViewModel.Option;

/**
 * Displays the save catalog's options and forwards the selected key to the Load callback.
 * The catalog lists local {@code .dat} files in {@code src/main/resources/saves},
 * relative to the application's working directory. See {@link file.FileManager#SAVE_DIRECTORY}.
 */
public final class SaveMenuPanel extends BackgroundMenuPanel {
    private static final String BACKGROUND_PATH = "/textures/menu/save-background.png";
    private static final Color TEXT_COLOR = new Color(240, 235, 220);
    private static final Color BUTTON_BACKGROUND = new Color(55, 67, 86);
    private static final Color BUTTON_HOVER = new Color(77, 96, 120);

    private final JComboBox<Option> saveList = new JComboBox<>();
    private final JButton loadButton;
    private final JButton multiplayerButton;
    private final JButton backButton;
    private boolean loading;
    private boolean canConnect = true;
    private final JLabel loadStatus = new JLabel();

    private final JLabel emptyMessage = new JLabel("No saved worlds found.");
    private final JLabel multiplayerStatus = new JLabel("", SwingConstants.TRAILING);

    public SaveMenuPanel(SaveListViewModel viewModel, Consumer<String> onLoad,
                         Runnable onMultiplayer, Runnable onBack) {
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
        multiplayerButton = createButton("Multiplayer", onMultiplayer);
        multiplayerStatus.setForeground(TEXT_COLOR);
        multiplayerStatus.setVisible(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.setOpaque(false);
        backButton = createButton("Back", onBack);
        buttons.add(backButton);
        buttons.add(multiplayerButton);
        buttons.add(loadButton);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        loadStatus.setForeground(TEXT_COLOR);
        footer.add(loadStatus, BorderLayout.CENTER);
        footer.add(multiplayerStatus, BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
        viewModel.addOptionsListener(this::showSaves);
    }

    public void showMultiplayerStatus(String message, boolean canConnect) {
        multiplayerStatus.setText(message);
        multiplayerStatus.setVisible(!message.isEmpty());
        this.canConnect = canConnect;
        multiplayerButton.setEnabled(!loading && canConnect);
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
        saveList.setEnabled(!loading && saveList.getItemCount() > 0);
        loadButton.setEnabled(!loading && saveList.getItemCount() > 0);
        backButton.setEnabled(!loading);
        multiplayerButton.setEnabled(!loading && canConnect);
        loadButton.setText(loading ? "Loading..." : "Load");
        if (loading) {
            loadStatus.setText("");
        }
    }

    public void showLoadError(String message) {
        loadStatus.setText(message);
    }
    private static JButton createButton(String text, Runnable onClick) {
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
        emptyMessage.setVisible(!hasSaves);
    }
}
