package game.gameOutput;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.outputData.RenderableData;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Reconstructed regression coverage for attack texture and screen placement. */
class AttackRenderingTest {
    @Test
    void attackTextureIsConvertedToScreenAtThePlayersPosition() {
        Player player = new Player("attack-render-test", new TextureFactory());
        player.loadTexture();
        assertTrue(player.attack());
        var texture = player.getTexture();
        var snapshot = new RenderableData(0, 0, List.of(RenderableData.Layer.inWorld(
                List.of(new RenderableData.RenderableItem(texture, 0, 0)))));
        var items = GameRenderer.toScreen(snapshot, 800, 600);
        assertEquals(1, items.size());
        var item = items.getFirst();
        assertSame(texture, item.texture());
        assertEquals(400, item.x() + item.width() / 2);
        assertEquals(300, item.y() + item.height());
        assertEquals(0xff0000ff, item.texture().getImage().getRGB(0, 0));
    }
}
