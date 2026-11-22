package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import cp2026.nerwowiec.workers.GameWorker;

public class ParallelEngine implements Engine {
    // TODO: Check if the thread pool has to be closed
    private ExecutorService threadPool = Executors.newCachedThreadPool();

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {

        RecorderCollection recorderCollection = new RecorderCollection();
        Future<Boolean> future = threadPool.submit(new GameWorker(players, stacks, timeout, threadPool, recorderCollection));
        try {
            future.get();
        } catch (InterruptedException | ExecutionException e) {
            threadPool.shutdownNow();
        }

        return recorderCollection.getRecords();
    }
}
