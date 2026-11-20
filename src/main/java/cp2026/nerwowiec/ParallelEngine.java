package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cp2026.nerwowiec.workers.PlayerWorker;

public class ParallelEngine implements Engine {
    private static int MAX_CONCURRENT_PLAYERS = 1000;

    private ExecutorService threadPool = Executors.newCachedThreadPool();

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
