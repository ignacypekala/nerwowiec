package cp2026.nerwowiec.workers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.GameRules;
import cp2026.nerwowiec.Player;
import cp2026.nerwowiec.RecordedMove;
import cp2026.nerwowiec.Recorder;
import cp2026.nerwowiec.RecorderCollection;

public class GameWorker implements Callable<Boolean> {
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
            ExecutorService threadPool,
            RecorderCollection recorderCollection) {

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
            Recorder recorder = new Recorder(i);
            recorderCollection.addRecorder(recorder);
            playerWorkers.add(
                    new PlayerWorker(
                            players.get(i),
                            drawing_stacks.get(i),
                            preparationBarrier,
                            completionLatch,
                            stackTops,
                            recorder,
                            i));
        }
    }

    @Override
    public Boolean call() throws InterruptedException, BrokenBarrierException {
        List<Future<Boolean>> futures = new ArrayList<>();
        for (PlayerWorker worker : playerWorkers) {
            futures.add(threadPool.submit(worker));
        }

        System.out.println("Waiting for the threads to draw");
        preparationBarrier.await();

        System.out.println("Waiting for the game to complete");
        boolean completed = completionLatch.await(TimeUnit.NANOSECONDS.convert(timeout), TimeUnit.NANOSECONDS);
        System.out.println("Game complete");
        if (!completed) {
            for (Future<Boolean> future : futures) {
                future.cancel(true);
            }
            return false;
        }

        return true;
    }
}
