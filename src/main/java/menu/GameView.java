package menu;

import game.gameoutput.GameViewBoundary;
import java.util.List;

/** Shows the game: its frames on a panel, and its sounds through the speakers. */
public class GameView implements GameViewBoundary {

  private final GamePanel gamePanel;
  private final GameAudio audio;

  /**
   * Creates the view.
   *
   * @param panel where frames are drawn
   * @param audio plays the sounds
   */
  public GameView(GamePanel panel, GameAudio audio) {
    this.gamePanel = panel;
    this.audio = audio;
  }

  @Override
  public void prepare(List<ScreenItem> frame) {
    gamePanel.prepare(frame);
  }

  @Override
  public void show(List<ScreenItem> frame) {
    gamePanel.setFrame(frame);
    gamePanel.repaint();
  }

  @Override
  public void playSound(List<Loop> loops, List<OneShot> now) {
    audio.update(loops, now);
  }
}
