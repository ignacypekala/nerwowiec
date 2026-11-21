package cp2026.nerwowiec.workers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.Player;
import cp2026.nerwowiec.Recorder;

public class GameWorker implements Callable<Boolean> {
    private List<AtomicInteger> stack_tops;
    private Duration timeout;
    private CyclicBarrier preparation_barrier;
    private ExecutorService threadPool;
    private List<PlayerWorker> playerWorkers;
    private CompletionService<Boolean> completionService;

    public GameWorker(List<Player> players, List<Iterator<Integer>> drawing_stacks, Duration timeout,
            ExecutorService threadPool) {

        stack_tops = new ArrayList<>(players.size());
        this.timeout = timeout;
        preparation_barrier = new CyclicBarrier(players.size());
        this.threadPool = threadPool;
        completionService = new ExecutorCompletionService<Boolean>(threadPool); 

        playerWorkers = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            playerWorkers.add(
                    new PlayerWorker(
                            players.get(i),
                            drawing_stacks.get(i),
                            preparation_barrier,
                            stack_tops,
                            new Recorder(i),
                            i));
        }
    }

    @Override
    public Boolean call() {
        List<Future<Boolean>> futures = new ArrayList<>(playerWorkers.size());
        for (PlayerWorker worker : playerWorkers) {
             futures.add(completionService.submit(worker));
        }

        try {
            preparation_barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            cancelFutures(futures);
            return false;
        }

        futures.add(completionService.submit(() -> {
            long timeoutMS = TimeUnit.MILLISECONDS.convert(timeout);
            Thread.sleep(timeoutMS);
        }));

        return true;
    }

    private void cancelFutures(List<Future<Boolean>> futures) {
        for (Future<Boolean> future : futures) {
            future.cancel(true);
        }
    }
}
