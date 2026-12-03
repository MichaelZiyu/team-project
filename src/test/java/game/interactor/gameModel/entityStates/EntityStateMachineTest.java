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
import java.util.EnumSet;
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

    @Test
    void everyMovementRequestIsHandledByTheActiveBehavior() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.startMovingForward();
        machine.startRunning();
        IgnoringBehavior behavior = new IgnoringBehavior();
        machine.setMotionState(behavior);
        machine.startMovingForward();
        machine.stopMovingForward();
        machine.startMovingBackward();
        machine.stopMovingBackward();
        machine.startMovingLeft();
        machine.stopMovingLeft();
        machine.startMovingRight();
        machine.stopMovingRight();
        machine.startRunning();
        machine.stopRunning();
        machine.resetMovement();

        assertEquals(EnumSet.allOf(MovementCommand.class), behavior.received);
        assertSame(behavior, machine.getCurrentMotionState());
        assertEquals(0, machine.getHorizontalDirection());
        assertEquals(0, machine.getVerticalDirection());
        assertFalse(machine.isRunning());
        assertFalse(machine.isResting());

        // Ignored commands must never reach the underlying movement requests.
        machine.setMotionState(MotionState.RUNNING);
        assertEquals(-1, machine.getHorizontalDirection());
        assertEquals(-1, machine.getVerticalDirection());
        assertTrue(machine.isRunning());
    }

    @Test
    void explicitRestReturnsZeroDirectionsEvenWithHeldMovementRequests() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.startMovingForward();
        machine.setMotionState(MotionState.REST);
        assertEquals(0, machine.getHorizontalDirection());
        assertEquals(0, machine.getVerticalDirection());
        assertTrue(machine.isResting());
        machine.loadTexture("entity", 16, 24);
        assertSame(textures.get("entity/rest"), machine.getTexture());
    }

    @Test
    void behaviorOwnsAnimationAndCanTransitionOnTick() {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingRight();
        IgnoringBehavior behavior = new IgnoringBehavior();
        machine.loadTexture("entity", 16, 24);
        assertFalse(textures.containsKey("entity/attack"));
        machine.setMotionState(behavior);
        machine.tick();
        assertSame(textures.get("entity/attack"), machine.getTexture());
        machine.tick();
        assertSame(behavior, machine.getCurrentMotionState());
        assertSame(textures.get("entity/attack"), machine.getTexture());
        behavior.finished = true;
        machine.tick();
        assertSame(MotionState.WALKING, machine.getCurrentMotionState());
        assertEquals(1, machine.getHorizontalDirection());
        assertSame(textures.get("entity/moveright"), machine.getTexture());
    }

    @Test
    void serializationRetainsCustomBehaviorInsteadOfRecomputingLocomotion() throws Exception {
        EntityStateMachine machine = new EntityStateMachine(loader);
        machine.startMovingLeft();
        machine.setMotionState(new IgnoringBehavior());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(machine);
        }
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            EntityStateMachine restored = (EntityStateMachine) input.readObject();
            assertInstanceOf(IgnoringBehavior.class, restored.getCurrentMotionState());
            restored.startMovingRight();
            restored.tick();
            assertEquals(0, restored.getHorizontalDirection());
            IgnoringBehavior behavior = (IgnoringBehavior) restored.getCurrentMotionState();
            behavior.finished = true;
            restored.tick();
            assertSame(MotionState.WALKING, restored.getCurrentMotionState());
            assertEquals(-1, restored.getHorizontalDirection());
        }
    }

    /** Test behavior exercises ignored input without introducing gameplay attack rules. */
    private static class IgnoringBehavior implements MotionBehavior {
        private final EnumSet<MovementCommand> received = EnumSet.noneOf(MovementCommand.class);
        private boolean finished;

        @Override
        public MotionBehavior handle(MovementCommand command, MovementContext movement) {
            received.add(command);
            return MotionBehavior.super.handle(command, movement);
        }

        @Override
        public MotionBehavior tick(MovementContext movement) {
            return finished ? MotionState.fromMovement(movement) : this;
        }

        @Override
        public EntityStateMachine.Animation getAnimation(MovementContext movement) {
            return EntityStateMachine.Animation.ATTACK;
        }
    }

    private static class CountingStatus extends StatusState {
        private int ticks;

        @Override
        public void tick() {
            ticks++;
        }
    }
}
