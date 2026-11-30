package cp2026.nerwowiec.parallel.workers;

import java.time.Duration;
import java.util.ArrayList;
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

import cp2026.nerwowiec.*;
import cp2026.nerwowiec.parallel.*;

public class GameWorker implements Callable<List<RecordedMove>> {
    private List<Pile> piles;
    private Duration timeout;
    private CyclicBarrier preparationBarrier;
    private CountDownLatch completionLatch;
    private ExecutorService threadPool;
    private List<PlayerWorker> playerWorkers;

    public GameWorker(
            List<Player> players,
            List<Iterator<Integer>> drawingPiles,
            Duration timeout,
            ExecutorService threadPool) {

        piles = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            piles.add(new Pile());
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
                            drawingPiles.get(i),
                            preparationBarrier,
                            completionLatch,
                            piles,
                            i));
        }
    }

    @Override
    public List<RecordedMove> call() {
        List<Future<Void>> futures = new ArrayList<>();
        for (PlayerWorker worker : playerWorkers) {
            futures.add(threadPool.submit(worker));
        }
        List<RecordedMove> transcript = new ArrayList<>();

        try {
            preparationBarrier.await();
            completionLatch.await(TimeUnit.NANOSECONDS.convert(timeout), TimeUnit.NANOSECONDS);
        } catch (InterruptedException | BrokenBarrierException ignored) {
        } finally {
            for (Future<Void> future : futures) {
                future.cancel(true);
            }
            for (int i = 0; i < playerWorkers.size(); i++) {
                try {
                    futures.get(i).get();
                } catch (CancellationException | ExecutionException | InterruptedException ignored) {
                }
                transcript.addAll(playerWorkers.get(i).getMoves());
            }

        }
        return transcript;
    }
}
