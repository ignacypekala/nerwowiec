package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ParallelEngine implements Engine {
    private final ExecutorService threadPool = Executors.newCachedThreadPool(runnable -> {
        final Thread thread = new Thread(runnable);
        // Allows JVM to quit without waiting the 60 seconds
        // required for the thread pool to wind down.
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public List<RecordedMove> playGame(final List<Player> players, final List<Iterator<Integer>> stacks, final Duration timeout)
            throws InterruptedException {
        final Game game = new Game(players, stacks, timeout, threadPool);
        final List<RecordedMove> transcript = game.run();
        return transcript == null ? new ArrayList<>() : transcript;
    }
}
