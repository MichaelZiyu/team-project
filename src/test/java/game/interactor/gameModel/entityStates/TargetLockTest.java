package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TargetLockTest {
    private record Body(double x, double y, double elevation) implements Collidable {
        public double[] getLocation() { return new double[]{x, y}; }
        public int getWidth() { return 20; }
        public int getHeight() { return 20; }
        public double getElevation() { return elevation; }
        public boolean isCollidable() { return true; }
        public boolean isLocal() { return true; }
        public void push(double x, double y) { }
        public void knockBack(double x, double y) { }
        public void launch() { }
    }

    @Test
    void switchesRelativeToTargetRatherThanPlayer() {
        Body current = new Body(100, 0, 0);
        Body above = new Body(100, 20, 0);
        Body playerAbove = new Body(0, 60, 0);
        TargetLock lock = new TargetLock(new Body(0, 0, 0),
                () -> List.of(playerAbove, current, above));
        lock.update(Direction.RIGHT, null);
        assertSame(current, lock.getTarget());
        lock.update(Direction.RIGHT, Direction.UP);
        assertSame(above, lock.getTarget());
        lock.update(Direction.UP, Direction.DOWN);
        assertSame(current, lock.getTarget());
    }

    @Test
    void nearestNeighborCanCrossPlayerRelativeSector() {
        Body current = new Body(100, 90, 0);
        Body acrossBoundary = new Body(100, 110, 0);
        Body sameSector = new Body(200, 100, 0);
        TargetLock lock = new TargetLock(new Body(0, 0, 0),
                () -> List.of(current, acrossBoundary, sameSector));
        lock.update(Direction.RIGHT, null);
        lock.update(Direction.RIGHT, Direction.UP);
        assertSame(acrossBoundary, lock.getTarget());
    }

    @Test
    void sparseTargetsSwitchAcrossPlayerAndStopAtEdge() {
        Body right = new Body(100, 0, 0);
        Body left = new Body(-100, 0, 0);
        TargetLock lock = new TargetLock(new Body(0, 0, 0), () -> List.of(right, left));
        lock.update(Direction.RIGHT, null);
        lock.update(Direction.RIGHT, Direction.LEFT);
        assertSame(left, lock.getTarget());
        lock.update(Direction.LEFT, Direction.LEFT);
        assertSame(left, lock.getTarget());
        lock.update(Direction.LEFT, Direction.RIGHT);
        assertSame(right, lock.getTarget());
    }

    @Test
    void usesVisibleHeightAndKeepsManualChoiceUntilTargetDisappears() {
        Body current = new Body(100, 0, 0);
        Body flying = new Body(100, -20, 60);
        List<Collidable> enemies = new ArrayList<>(List.of(current, flying));
        TargetLock lock = new TargetLock(new Body(0, 0, 0), () -> enemies,
                enemy -> enemy == current);
        lock.update(Direction.RIGHT, null);
        lock.update(Direction.RIGHT, Direction.UP);
        assertSame(flying, lock.getTarget());
        lock.update(Direction.UP, null);
        assertSame(flying, lock.getTarget());
        enemies.remove(flying);
        lock.update(Direction.UP, null);
        assertSame(current, lock.getTarget());
        lock.update(Direction.UP, Direction.UP);
        assertSame(current, lock.getTarget());
        enemies.clear();
        lock.update(Direction.UP, null);
        assertNull(lock.getTarget());
    }
}
