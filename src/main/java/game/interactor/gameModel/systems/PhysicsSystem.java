package game.interactor.gameModel.systems;

import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.PhysicsCommand;
import game.interactor.gameModel.core.GameSettings;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.List;
import java.util.Queue;

/**
 * Applies forces to bodies: the ones it is told of, and those that push apart bodies whose
 * collision boxes overlap (the more they overlap, the faster).
 */
final class PhysicsSystem {

    /** What it was told since the last tick. */
    private final Queue<PhysicsCommand> commands = new ArrayDeque<>();

    /** Applies a force in the next tick. */
    void submit(PhysicsCommand command) {
        commands.add(command);
    }

    /** Forgets every force not applied yet. */
    void clear() {
        commands.clear();
    }

    void tick(Collection<? extends Collidable> entities) {
        while (!commands.isEmpty()) {
            apply(commands.remove());
        }
        collideAll(entities);
    }

    private static void apply(PhysicsCommand command) {
        command.body().knockBack(command.repelX(), command.repelY());
        if (command.launch()) {
            command.body().launch();
        }
    }

    private void collideAll(Collection<? extends Collidable> entities) {
        List<Collidable> bodies = List.copyOf(entities);
        for (int i = 0; i < bodies.size(); i++) {
            for (int j = i + 1; j < bodies.size(); j++) {
                collide(bodies.get(i), bodies.get(j));
            }
        }
    }

    private void collide(Collidable a, Collidable b) {
        // In the air, on the ground and under it, bodies pass each other by.
        if (a.getAltitude() != b.getAltitude() || a.getAltitude() == Altitude.UNDERGROUND) {
            return;
        }
        double speed = repulsionSpeed(a, b);
        if (speed == 0) {
            return;
        }

        double x = centreX(a) - centreX(b);
        double y = centreY(a) - centreY(b);
        if (x == 0 && y == 0) {
            // Exactly on top of each other. Any way apart will do, but two computers
            // each moving their own player must not both choose the same one.
            double angle = Math.random() * 2 * Math.PI;
            x = Math.cos(angle);
            y = Math.sin(angle);
        }
        double distance = Math.hypot(x, y);
        double pushX = x / distance * speed;
        double pushY = y / distance * speed;

        if (isDecidedHere(a)) {
            a.push(pushX, pushY);
        }
        if (isDecidedHere(b)) {
            b.push(-pushX, -pushY);
        }
    }

    /** Returns whether this computer moves a body: any but an entity another computer decides about. */
    private static boolean isDecidedHere(Collidable body) {
        return !(body instanceof InteractiveEntity entity) || entity.isLocal();
    }

    /** Returns the full speed times the share of the smaller box that is overlapped. */
    private static double repulsionSpeed(Collidable a, Collidable b) {
        double width = overlap(centreX(a), a.getWidth(), centreX(b), b.getWidth());
        double height = overlap(centreY(a), a.getHeight(), centreY(b), b.getHeight());
        if (width <= 0 || height <= 0) {
            return 0;
        }
        double smallerArea = Math.min(
                (double) a.getWidth() * a.getHeight(),
                (double) b.getWidth() * b.getHeight());
        return GameSettings.COLLISION_SPEED * (width * height) / smallerArea;
    }

    /** Returns how much two lengths overlap, given their middles; not positive if they do not. */
    private static double overlap(double middleA, double sizeA, double middleB, double sizeB) {
        double ifPartly = (sizeA + sizeB) / 2 - Math.abs(middleA - middleB);
        return Math.min(ifPartly, Math.min(sizeA, sizeB));
    }

    private static double centreX(Collidable body) {
        return body.getLocation()[0];
    }

    private static double centreY(Collidable body) {
        return body.getLocation()[1] + body.getHeight() / 2.0;
    }
}
