package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.Texture;
import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import game.data.TextureFactory;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class AttackStateTest {
    private final Map<String, Texture> textures = new HashMap<>();

    private EntityStateMachine machine() {
        return new EntityStateMachine((path, width, height) -> {
            Texture texture = new Texture(new BufferedImage(45, 64, BufferedImage.TYPE_INT_ARGB), width, height);
            textures.put(path, texture);
            return texture;
        });
    }

    @Test
    void attackImmediatelySelectsItsTextureAndStopsMovementForFifteenTicks() {
        EntityStateMachine state = machine();
        state.loadTexture("player", 45, 64);
        state.startMovingRight();
        state.startRunning();
        assertTrue(state.attack());
        assertSame(textures.get("player/attack"), state.getTexture());
        for (int tick = 0; tick < AttackState.DURATION_TICKS; tick++) {
            assertTrue(state.isAttacking());
            assertEquals(0, state.getHorizontalDirection());
            assertEquals(0, state.getVerticalDirection());
            assertFalse(state.isRunning());
            state.tick();
        }
        assertSame(MotionState.RUNNING, state.getCurrentMotionState());
        assertEquals(1, state.getHorizontalDirection());
        assertSame(textures.get("player/moveright"), state.getTexture());
    }

    @Test
    void releasesAndNewRequestsDuringAttackDetermineMovementAfterItEnds() {
        EntityStateMachine state = machine();
        state.startMovingLeft();
        state.startRunning();
        state.attack();
        state.stopMovingLeft();
        state.stopRunning();
        state.startMovingForward();
        assertEquals(0, state.getVerticalDirection());
        for (int tick = 0; tick < AttackState.DURATION_TICKS; tick++) state.tick();
        assertSame(MotionState.WALKING, state.getCurrentMotionState());
        assertEquals(0, state.getHorizontalDirection());
        assertEquals(-1, state.getVerticalDirection());
    }

    @Test
    void repeatedAttackDoesNotRestartOrQueueAnotherAttack() {
        EntityStateMachine state = machine();
        assertTrue(state.attack());
        for (int tick = 0; tick < AttackState.DURATION_TICKS; tick++) {
            assertFalse(state.attack());
            state.tick();
        }
        assertTrue(state.isResting());
        assertTrue(state.attack());
    }

    @Test
    void allLocomotionStatesAcceptAttackAndTimersBelongToEachEntity() {
        for (MotionState behavior : MotionState.values()) {
            EntityStateMachine state = machine();
            state.setMotionState(behavior);
            assertTrue(state.attack());
            assertFalse(state.isResting());
        }
        EntityStateMachine first = machine();
        EntityStateMachine second = machine();
        first.attack();
        second.attack();
        for (int i = 0; i < 15; i++) first.tick();
        assertTrue(first.isResting());
        assertTrue(second.isAttacking());
    }

    @Test
    void resetDuringAttackClearsHeldKeysWithoutCancellingAttack() {
        EntityStateMachine state = machine();
        state.startMovingRight();
        state.startRunning();
        state.attack();
        state.resetMovement();
        assertTrue(state.isAttacking());
        for (int i = 0; i < 15; i++) state.tick();
        assertTrue(state.isResting());
        assertFalse(state.isRunning());
        assertEquals(0, state.getHorizontalDirection());
    }

    @Test
    void failedAttackResourceLoadLeavesBehaviorAndTextureUnchanged() {
        EntityStateMachine state = new EntityStateMachine((path, width, height) -> {
            if (path.endsWith("/attack")) throw new IllegalArgumentException("Missing attack texture");
            return new Texture(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), width, height);
        });
        state.startMovingLeft();
        state.loadTexture("player", 45, 64);
        Texture previous = state.getTexture();
        assertThrows(IllegalArgumentException.class, state::attack);
        assertSame(MotionState.WALKING, state.getCurrentMotionState());
        assertSame(previous, state.getTexture());
        assertEquals(-1, state.getHorizontalDirection());
    }

    @Test
    void newAttackRestartsAnimationAndRejectedAttackPreservesItsProgress() {
        BufferedImage first = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        BufferedImage second = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        EntityStateMachine state = new EntityStateMachine((path, width, height) ->
                new Texture(List.of(new Texture.Frame(first, 1), new Texture.Frame(second, 1)), width, height));
        state.loadTexture("player", 45, 64);
        state.attack();
        assertSame(first, state.getTexture().getImage());
        state.tick();
        assertSame(second, state.getTexture().getImage());
        assertFalse(state.attack());
        assertSame(second, state.getTexture().getImage());
        for (int i = 1; i < 15; i++) state.tick();
        assertTrue(state.attack());
        assertSame(first, state.getTexture().getImage());
    }

    @Test
    void realAttackResourceIsAnOpaqueBlue45By64PngAndLoadsThroughFactory() throws Exception {
        var resource = getClass().getResource("/textures/player/attack/000-15.png");
        assertNotNull(resource);
        BufferedImage image = ImageIO.read(resource);
        assertEquals(45, image.getWidth());
        assertEquals(64, image.getHeight());
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 45; x++) assertEquals(0xff0000ff, image.getRGB(x, y));
        }
        Texture texture = new TextureFactory().loadTexture("textures/player/attack", 45, 64);
        assertEquals(0xff0000ff, texture.getImage().getRGB(0, 0));
        assertEquals(45, texture.getWidth());
        assertEquals(64, texture.getHeight());
    }

    @Test
    void factoryReadsFifteenTickDurationFromTheActualAttackFilename() throws Exception {
        Path classpath = Path.of(getClass().getResource("/").toURI());
        Path directory = Files.createTempDirectory(classpath, "attack-duration-");
        Path blue = directory.resolve("000-15.png");
        Path red = directory.resolve("001-1.png");
        try {
            try (var source = getClass().getResourceAsStream("/textures/player/attack/000-15.png")) {
                Files.copy(source, blue);
            }
            BufferedImage second = new BufferedImage(45, 64, BufferedImage.TYPE_INT_ARGB);
            second.setRGB(0, 0, 0xffff0000);
            ImageIO.write(second, "png", red.toFile());
            Texture texture = new TextureFactory().loadTexture(directory.getFileName().toString(), 45, 64);
            for (int tick = 0; tick < 15; tick++) {
                assertEquals(0xff0000ff, texture.getImage().getRGB(0, 0));
                texture.tick();
            }
            assertEquals(0xffff0000, texture.getImage().getRGB(0, 0));
        } finally {
            Files.deleteIfExists(blue);
            Files.deleteIfExists(red);
            Files.delete(directory);
        }
    }

    @Test
    void saveRestoresTheRemainingAttackTime() throws Exception {
        EntityStateMachine state = machine();
        state.attack();
        for (int tick = 0; tick < 5; tick++) state.tick();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(state);
        }
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            EntityStateMachine restored = (EntityStateMachine) input.readObject();
            for (int tick = 0; tick < 10; tick++) {
                assertTrue(restored.isAttacking());
                restored.tick();
            }
            assertTrue(restored.isResting());
        }
    }
}
