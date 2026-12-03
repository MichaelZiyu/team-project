package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import menu.interface_adapter.new_world.NewWorldViewModel;

/**
 * The New World screen: a world name, a seed with a Randomize seed button, and Back and Create
 * World. It only shows things and reports the buttons; the Create World use case decides the
 * world's final name and seed.
 */
public final class NewWorldPanel extends BackgroundMenuPanel {

  private static final String BACKGROUND_PATH = "/textures/menu/save-background.png";
  private static final Color TEXT_COLOR = new Color(240, 235, 220);
  private static final String DEFAULT_NAME = "Untitled World";

  private final JTextField nameField = new JTextField(DEFAULT_NAME);
  private final JTextField seedField = new JTextField();
  private final JLabel status = new JLabel();
  private final JButton createButton;
  private final JButton backButton;
  private final JButton randomizeButton;

  /**
   * Creates the screen.
   *
   * @param viewModel its status line, and whether a world is being made
   * @param onCreate told the typed name and seed by Create World
   * @param onBack run by Back
   */
  public NewWorldPanel(
      NewWorldViewModel viewModel, BiConsumer<String, String> onCreate, Runnable onBack) {
    super(BACKGROUND_PATH, new GridBagLayout());
    setBackground(new Color(24, 29, 40));
    setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

    JPanel card = new JPanel(new BorderLayout(0, 20));
    card.setBackground(new Color(34, 41, 55));
    card.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(new Color(151, 162, 176), 2),
        BorderFactory.createEmptyBorder(24, 32, 24, 32)));

    JLabel title = new JLabel("New World", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 38));
    title.setForeground(TEXT_COLOR);
    card.add(title, BorderLayout.NORTH);

    nameField.setName("worldName");
    seedField.setName("seed");
    for (JTextField field : new JTextField[] {nameField, seedField}) {
      field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
      field.setPreferredSize(new Dimension(300, 38));
    }
    randomizeButton = SaveMenuPanel.createButton("Randomize seed",
        () -> seedField.setText(Long.toString(ThreadLocalRandom.current().nextLong())));

    JPanel form = new JPanel(new GridBagLayout());
    form.setOpaque(false);
    GridBagConstraints at = new GridBagConstraints();
    at.insets = new Insets(6, 0, 6, 10);
    at.anchor = GridBagConstraints.WEST;
    at.gridx = 0;
    at.gridy = 0;
    form.add(label("World name", nameField), at);
    at.gridx = 1;
    at.fill = GridBagConstraints.HORIZONTAL;
    form.add(nameField, at);
    at.gridx = 0;
    at.gridy = 1;
    at.fill = GridBagConstraints.NONE;
    form.add(label("Seed", seedField), at);
    at.gridx = 1;
    at.fill = GridBagConstraints.HORIZONTAL;
    form.add(seedField, at);
    at.gridx = 2;
    at.fill = GridBagConstraints.NONE;
    at.insets = new Insets(6, 0, 6, 0);
    form.add(randomizeButton, at);
    card.add(form, BorderLayout.CENTER);

    createButton = SaveMenuPanel.createButton("Create World",
        () -> onCreate.accept(nameField.getText(), seedField.getText()));
    backButton = SaveMenuPanel.createButton("Back", onBack);
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
    buttons.setOpaque(false);
    buttons.add(backButton);
    buttons.add(createButton);

    JPanel footer = new JPanel(new BorderLayout(0, 8));
    footer.setOpaque(false);
    status.setForeground(TEXT_COLOR);
    footer.add(status, BorderLayout.CENTER);
    footer.add(buttons, BorderLayout.SOUTH);
    card.add(footer, BorderLayout.SOUTH);

    add(card);
    viewModel.addMessageListener(status::setText);
    viewModel.addCreatingListener(this::showCreating);
  }

  /** Puts the screen back as it first opens: Untitled World, no seed, nothing said. */
  public void reset() {
    nameField.setText(DEFAULT_NAME);
    seedField.setText("");
    status.setText("");
  }

  private void showCreating(boolean creating) {
    createButton.setText(creating ? "Creating…" : "Create World");
    createButton.setEnabled(!creating);
    backButton.setEnabled(!creating);
    randomizeButton.setEnabled(!creating);
    nameField.setEnabled(!creating);
    seedField.setEnabled(!creating);
  }

  private static JLabel label(String text, JTextField field) {
    JLabel label = new JLabel(text);
    label.setForeground(TEXT_COLOR);
    label.setLabelFor(field);
    return label;
  }
}
