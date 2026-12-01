package menu.view;

import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.save_list.SaveListViewModel.Option;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JLabel;

/**
 * Swing view for selecting a saved world.
 * It observes {@code SaveListViewModel} to refresh the picker and forwards
 * the selected key through its injected Load callback. A second callback
 * handles leaving the picker. UI for the browse use case.
 */

public final class SaveMenuPanel extends JPanel {
    private final JComboBox<Option> saveList = new JComboBox<>();
    private final JButton loadButton = new JButton("Load");
    private final JButton exitButton = new JButton("Back");
    private final JLabel status = new JLabel(" ");
    private boolean loading;

    public SaveMenuPanel(SaveListViewModel viewModel, Consumer<String> onLoad, Runnable onBack) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        saveList.setMaximumSize(new Dimension(200, 30));
        saveList.setPreferredSize(new Dimension(200, 30));
        saveList.setAlignmentX(Component.CENTER_ALIGNMENT);

        loadButton.addActionListener(event -> {
            if (saveList.getSelectedItem() instanceof Option selected) {
                onLoad.accept(selected.selectionKey());
            }
        });

        exitButton.addActionListener(event -> onBack.run());

        add(saveList);
        add(loadButton);
        add(exitButton);
        add(status);
        viewModel.addOptionsListener(this::showSaves);
    }

    private void showSaves(List<Option> options) {
        Object previouslySelected = saveList.getSelectedItem();
        saveList.setModel(new DefaultComboBoxModel<>(options.toArray(Option[]::new)));
        if (previouslySelected != null && options.contains(previouslySelected)) {
            saveList.setSelectedItem(previouslySelected);
        }
        loadButton.setEnabled(!loading && !options.isEmpty());
    }

    /** Prevents duplicate loads and leaving the screen during restoration. */
    public void setLoading(boolean loading) {
        this.loading = loading;
        saveList.setEnabled(!loading);
        loadButton.setEnabled(!loading && saveList.getItemCount() > 0);
        exitButton.setEnabled(!loading);
        loadButton.setText(loading ? "Loading..." : "Load");
        if (loading) {
            status.setText(" ");
        }
    }

    public void showLoadError(String message) {
        status.setText(message);
    }
}
