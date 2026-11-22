package cp2026.nerwowiec;

import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import cp2026.nerwowiec.parallel.workers.*;
import cp2026.nerwowiec.parallel.*;

public class ParallelEngine implements Engine {
    private ExecutorService threadPool = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable);
        // Prevents the threads from holding jvm hostage after all the games finish.
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {
        // ensureOpen();

        GameJournal gameJournal = new GameJournal();
        Future<Boolean> future = threadPool.submit(new GameWorker(players, stacks, timeout, threadPool, gameJournal));
        try {
            future.get();
        } catch (InterruptedException | ExecutionException e) {
            threadPool.shutdownNow();
        }

        return gameJournal.getEntries();
    }

}
