package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cp2026.nerwowiec.parallel.workers.*;

public class ParallelEngine implements Engine {
    private ExecutorService threadPool = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable);
        // Allows JVM to quit without waiting the 60 seconds
        // required for the thread pool to wind down.
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {
        List<RecordedMove> transcript = new GameWorker(players, stacks, timeout, threadPool).call();
        return transcript == null ? new ArrayList<>() : transcript;
    }
}
