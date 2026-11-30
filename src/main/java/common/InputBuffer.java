package common;

import java.awt.AWTEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Thread-safe queue bridging Swing key callbacks and game-thread input consumption.
 * The queue is live and preserves insertion order.
 */
public class InputBuffer implements KeyListener {
    private final Queue<AWTEvent> inputQueue =
            new ConcurrentLinkedQueue<>();

    @Override
    /** Enqueues a key press for consumption by the game thread. */
    public void keyPressed(KeyEvent e) {
        inputQueue.offer(e);
    }

    @Override
    /** Enqueues a key release for consumption by the game thread. */
    public void keyReleased(KeyEvent e) {
        inputQueue.offer(e);
    }

    @Override
    /** Enqueues a typed-character event. The current controller does not translate this event type. */
    public void keyTyped(KeyEvent e) {
        inputQueue.offer(e);
    }

    /** Returns the live concurrent FIFO queue. Consumers remove events with poll(). */
    public Queue<AWTEvent> getInput() {
        return inputQueue;
    }
}