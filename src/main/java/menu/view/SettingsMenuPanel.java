package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import menu.usecase.settings.DynamicSettingsCommand;
import menu.usecase.settings.Settings;
import menu.usecase.settings.Settings.FrameSize;
import menu.usecase.settings.SettingsInputBoundary;
import menu.usecase.settings.SettingsOutputBoundary;
import menu.usecase.settings.SettingsResult;
import menu.usecase.settings.StaticSettingsCommand;

/** Displays the controls for the settings menu. */
public class SettingsMenuPanel extends BackgroundMenuPanel implements SettingsOutputBoundary {

  // Put image at: src/main/resources/textures/menu/background.png
  private static final String BACKGROUND_PATH =
      "/textures/menu/setting-background.png";

  private static final Color TEXT_COLOR = new Color(240, 235, 220);

  private final SettingsInputBoundary commands;
  private final Runnable onOpen;
  private final Runnable onBack;
  private final List<FrameSize> frameSizes;
  private final JComboBox<FrameSize> frameSizeInput;
  private final JCheckBox fullscreenInput = new JCheckBox();
  private final JLabel status = new JLabel(" ");
  private Settings appliedSettings;

  /**
   * Creates the settings screen.
   *
   * @param commands carries out the settings commands
   * @param frameSizes the window sizes that may be chosen
   * @param onOpen run when the settings are opened
   * @param onBack run to go back
   */
  public SettingsMenuPanel(
      SettingsInputBoundary commands, List<FrameSize> frameSizes, Runnable onOpen,
      Runnable onBack) {
    super(BACKGROUND_PATH, new GridBagLayout());
    this.commands = commands;
    this.onOpen = onOpen;
    this.onBack = onBack;
    this.frameSizes = List.copyOf(frameSizes);
    this.frameSizeInput = new JComboBox<>(this.frameSizes.toArray(FrameSize[]::new));
    setBackground(new Color(24, 29, 40));

    JPanel card = new JPanel(new BorderLayout(0, 20));
    card.setBackground(new Color(34, 41, 55));
    card.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(new Color(151, 162, 176), 2),
        BorderFactory.createEmptyBorder(24, 32, 24, 32)));

    JLabel title = new JLabel("Settings", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 38));
    title.setForeground(TEXT_COLOR);
    card.add(title, BorderLayout.NORTH);

    // Options to change the window size
    JPanel options = new JPanel(new GridLayout(0, 2, 16, 10));
    options.setOpaque(false);
    addOption(options, "Window size", frameSizeInput);

    // Options to change the render distance (not implemented)
    JComboBox<String> renderDistance = new JComboBox<>(new String[] {"Near", "Normal", "Far"});
    renderDistance.setSelectedItem("Normal");
    addOption(options, "Render distance", renderDistance);

    // Toggle to make the window fill the screen
    fullscreenInput.setOpaque(false);
    addOption(options, "Fullscreen", fullscreenInput);
    card.add(options, BorderLayout.CENTER);

    JButton back = new JButton("Back");
    back.addActionListener(event -> commands.execute(StaticSettingsCommand.BACK, this));
    JButton apply = new JButton("Apply");
    apply.addActionListener(event -> {
      FrameSize frameSize = (FrameSize) frameSizeInput.getSelectedItem();
      if (appliedSettings != null && frameSize != null) {
        Settings requestedSettings = appliedSettings.withFrameSize(frameSize)
            .withFullscreen(fullscreenInput.isSelected());
        commands.execute(new DynamicSettingsCommand(requestedSettings), this);
      }
    });

    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
    buttons.setOpaque(false);
    buttons.add(back);
    buttons.add(apply);

    status.setForeground(TEXT_COLOR);
    JPanel footer = new JPanel(new BorderLayout(0, 8));
    footer.setOpaque(false);
    footer.add(status, BorderLayout.NORTH);
    footer.add(buttons, BorderLayout.SOUTH);
    card.add(footer, BorderLayout.SOUTH);

    add(card);
  }

  /** Opens the settings. */
  public void openSettings() {
    commands.execute(StaticSettingsCommand.OPEN_SETTINGS, this);
  }

  @Override
  public void onSettingsResult(SettingsResult result) {
    appliedSettings = result.appliedSettings();
    frameSizeInput.setSelectedIndex(frameSizes.indexOf(appliedSettings.frameSize()));
    fullscreenInput.setSelected(appliedSettings.fullscreen());
    switch (result.outcome()) {
      case OPENED -> {
        status.setText(" ");
        onOpen.run();
      }
      case APPLIED -> status.setText("Settings applied.");
      case BACK -> onBack.run();
      case UNSUPPORTED_FRAME_SIZE -> status.setText("Choose a supported window size.");
      case APPLY_FAILED -> status.setText("Could not apply the settings.");
      default -> {
        // Nothing to do.
      }
    }
  }

  private static void addOption(JPanel options, String name, JComponent control) {
    JLabel label = new JLabel(name);
    label.setForeground(TEXT_COLOR);
    label.setLabelFor(control);
    options.add(label);
    options.add(control);
  }
}
