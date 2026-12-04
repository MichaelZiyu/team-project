package common;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The threads games run on. They are made once, when the application starts, and every game uses
 * the same ones, so playing a game makes no threads of its own and leaves none behind.
 */
public final class GameThreads {

    /** How many threads the game's loops need: one for the world, one for the renderer. */
    private static final int LOOPS = 2;

    /** How many threads each kind of shared work gets, leaving cores free for everything else. */
    private static final int WORKERS =
            Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));

    // Takes more threads only if a game starts before the last one's loops have quite ended.
    private static final ThreadPoolExecutor LOOP_POOL = new ThreadPoolExecutor(
            LOOPS, Integer.MAX_VALUE, 1, TimeUnit.SECONDS, new SynchronousQueue<>(),
            named("game-loop", Thread.NORM_PRIORITY));

    private static final ThreadPoolExecutor DRAWING_POOL =
            workers("game-drawing", Thread.NORM_PRIORITY);

    private static final ThreadPoolExecutor BACKGROUND_POOL =
            workers("game-background", Thread.NORM_PRIORITY - 1);

    private GameThreads() {}

    /** Starts every thread, ready for the first game. Called once, with the menus. */
    public static void start() {
        LOOP_POOL.prestartAllCoreThreads();
        DRAWING_POOL.prestartAllCoreThreads();
        BACKGROUND_POOL.prestartAllCoreThreads();
    }

    /** Returns the threads for loops that run as long as a game does. */
    public static ExecutorService loops() {
        return LOOP_POOL;
    }

    /** Returns the threads that share the drawing of each frame, {@link #drawers} of them. */
    public static ExecutorService drawing() {
        return DRAWING_POOL;
    }

    /** Returns how many threads share the drawing of each frame. */
    public static int drawers() {
        return WORKERS;
    }

    /** Returns the threads for work the game does not wait for, such as painting terrain. */
    public static ExecutorService background() {
        return BACKGROUND_POOL;
    }

    private static ThreadPoolExecutor workers(String name, int priority) {
        return new ThreadPoolExecutor(WORKERS, WORKERS, 0, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), named(name, priority));
    }

    private static ThreadFactory named(String name, int priority) {
        AtomicInteger count = new AtomicInteger();
        return task -> {
            Thread thread = new Thread(task, name + "-" + count.incrementAndGet());
            thread.setDaemon(true);
            thread.setPriority(priority);
            return thread;
        };
    }
}
