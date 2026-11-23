package cp2026.nerwowiec.parallel.workers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.*;

public class GameWorker implements Callable<List<RecordedMove>> {
    private List<AtomicInteger> stackTops;
    private Duration timeout;
    private CyclicBarrier preparationBarrier;
    private CountDownLatch completionLatch;
    private ExecutorService threadPool;
    private List<PlayerWorker> playerWorkers;

    public GameWorker(
            List<Player> players,
            List<Iterator<Integer>> drawing_stacks,
            Duration timeout,
            ExecutorService threadPool) {

        stackTops = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            stackTops.add(new AtomicInteger(-1));
        }
        this.timeout = timeout;
        preparationBarrier = new CyclicBarrier(players.size() + 1);
        completionLatch = new CountDownLatch(players.size() - 1);
        this.threadPool = threadPool;

        playerWorkers = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            playerWorkers.add(
                    new PlayerWorker(
                            players.get(i),
                            drawing_stacks.get(i),
                            preparationBarrier,
                            completionLatch,
                            stackTops,
                            i));
        }
    }

    @Override
    public List<RecordedMove> call() throws InterruptedException, BrokenBarrierException {
        List<Future<Void>> futures = new ArrayList<>();
        for (PlayerWorker worker : playerWorkers) {
            futures.add(threadPool.submit(worker));
        }

        preparationBarrier.await();
        completionLatch.await(TimeUnit.NANOSECONDS.convert(timeout), TimeUnit.NANOSECONDS);
        for (Future<Void> future : futures) {
            future.cancel(true);
        }

        List<RecordedMove> allMoves = new ArrayList<>();
        for (int i = 0; i < playerWorkers.size(); i++) {
            try {
                futures.get(i).get();
            } catch (CancellationException | ExecutionException | InterruptedException ignored) {
            }
            allMoves.addAll(playerWorkers.get(i).getMoves());
        }
        return allMoves;
    }
}
