package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EntityStateMachineTest {
    private final Map<String, Texture> textures = new HashMap<>();
    private final LoadTextureBoundary loader = (path, width, height) -> {
        Texture texture = new Texture(List.of(
                new Texture.Frame(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), 1),
                new Texture.Frame(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), 1)
        ), width, height);
        textures.put(path, texture);
        return texture;
    };

    @Test
    void behaviorChangesImmediatelyWithoutTexturesOrTicks() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        assertEquals(MotionState.REST, machine.getCurrentMotionState());
        machine.startRunning();
        assertTrue(machine.isRunning());
        assertTrue(machine.isResting());
        assertEquals(MotionState.REST, machine.getCurrentMotionState());
        machine.startMovingForward();
        assertEquals(MotionState.RUNNING, machine.getCurrentMotionState());
        machine.stopRunning();
        assertEquals(MotionState.WALKING, machine.getCurrentMotionState());
        machine.stopMovingForward();
        assertEquals(MotionState.REST, machine.getCurrentMotionState());
        machine.tick();
        assertThrows(IllegalStateException.class, machine::getTexture);
    }

    @Test
    void opposingDirectionsRestoreHeldKeysOnBothAxes() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.startMovingRight();
        machine.startMovingLeft(); // A repeated request does not replace the last new key.
        assertEquals(1, machine.getHorizontalDirection());
        machine.stopMovingRight();
        assertEquals(-1, machine.getHorizontalDirection());
        machine.startMovingForward();
        machine.startMovingBackward();
        machine.startMovingForward();
        assertEquals(1, machine.getVerticalDirection());
        machine.stopMovingBackward();
        assertEquals(-1, machine.getVerticalDirection());
        machine.stopMovingLeft();
        assertFalse(machine.isResting());
        machine.stopMovingForward();
        assertTrue(machine.isResting());
    }

    @Test
    void animationFollowsRequestedAxisAndFallsBackWhenItStops() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.loadTexture("entity", 16, 24);
        machine.startMovingLeft();
        machine.startMovingBackward();
        machine.tick();
        assertSame(textures.get("entity/movebackward"), machine.getTexture());
        assertEquals(-1, machine.getHorizontalDirection());
        assertEquals(1, machine.getVerticalDirection());
        machine.stopMovingBackward();
        machine.tick();
        assertSame(textures.get("entity/moveleft"), machine.getTexture());
        machine.startMovingForward();
        machine.startMovingRight();
        machine.tick();
        assertSame(textures.get("entity/moveright"), machine.getTexture());
        machine.stopMovingRight();
        machine.stopMovingLeft();
        machine.tick();
        assertSame(textures.get("entity/moveforward"), machine.getTexture());
        machine.stopMovingForward();
        machine.tick();
        assertSame(textures.get("entity/rest"), machine.getTexture());
    }

    @Test
    void animationAdvancesAndResetsOnlyWhenTheTextureChanges() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingRight();
        machine.loadTexture("entity", 16, 24);
        Texture right = machine.getTexture();
        BufferedImage first = right.getImage();
        machine.startRunning();
        machine.tick();
        assertNotSame(first, right.getImage());
        machine.stopMovingRight();
        machine.tick();
        machine.startMovingRight();
        machine.tick();
        assertSame(right, machine.getTexture());
        assertSame(first, right.getImage());
    }

    @Test
    void resetClearsBehaviorDirectionsAndRunningRequest() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.startMovingForward();
        machine.startRunning();
        machine.resetMovement();
        assertEquals(MotionState.REST, machine.getCurrentMotionState());
        assertEquals(0, machine.getHorizontalDirection());
        assertEquals(0, machine.getVerticalDirection());
        assertFalse(machine.isRunning());
        machine.startMovingBackward();
        assertEquals(MotionState.WALKING, machine.getCurrentMotionState());
    }

    @Test
    void serializationPreservesRequestsAndAllowsTexturesToBeRestored() throws Exception {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.startMovingRight();
        machine.startMovingForward();
        machine.startRunning();
        machine.loadTexture("entity", 16, 24);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(machine);
        }
        EntityStateMachine restored;
        try (ObjectInputStream input = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (EntityStateMachine) input.readObject();
        }
        assertEquals(MotionState.RUNNING, restored.getCurrentMotionState());
        assertEquals(1, restored.getHorizontalDirection());
        assertEquals(-1, restored.getVerticalDirection());
        assertThrows(IllegalStateException.class, restored::getTexture);
        restored.tick();
        restored.setTextureLoader(loader);
        restored.loadTexture("restored", 16, 24);
        assertSame(textures.get("restored/moveforward"), restored.getTexture());
        restored.stopMovingForward();
        restored.stopMovingRight();
        restored.tick();
        assertEquals(-1, restored.getHorizontalDirection());
        assertSame(textures.get("restored/moveleft"), restored.getTexture());
    }

    @Test
    void statusEffectsCanBeAddedTickedAndRemoved() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        CountingStatus status = new CountingStatus();
        machine.addStatusState(status);
        machine.addStatusState(status);
        assertTrue(machine.hasStatusState(status));
        machine.tick();
        assertEquals(1, status.ticks);
        machine.removeStatusState(status);
        machine.removeStatusState(status);
        assertFalse(machine.hasStatusState(status));
        machine.tick();
        assertEquals(1, status.ticks);
    }

    private static class CountingStatus extends StatusState {
        private int ticks;

        @Override
        public void tick() {
            ticks++;
        }
    }
}
