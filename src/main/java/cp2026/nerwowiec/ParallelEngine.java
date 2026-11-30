package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cp2026.nerwowiec.parallel.workers.*;

public class ParallelEngine implements Engine {
    private ExecutorService threadPool = Executors.newCachedThreadPool();

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {
        List<RecordedMove> transcript = null;;
        try {
            transcript = new GameWorker(players, stacks, timeout, threadPool).call();
        } finally {
            threadPool.shutdownNow();
        }
        return transcript == null ? new ArrayList<>() : transcript;
    }
}
