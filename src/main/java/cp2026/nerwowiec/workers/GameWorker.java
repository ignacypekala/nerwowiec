package cp2026.nerwowiec.workers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.Player;
import cp2026.nerwowiec.Recorder;

public class GameWorker implements Callable<Boolean> {

    private List<AtomicInteger> stack_tops;
    private Duration timeout;
    private CyclicBarrier preparation_barrier;
    private ExecutorService threadPool;
    private List<PlayerWorker> playerWorkers;

    public GameWorker(List<Player> players, List<Iterator<Integer>> drawing_stacks, Duration timeout,
            ExecutorService threadPool) {

        stack_tops = new ArrayList<>(players.size());
        this.timeout = timeout;
        preparation_barrier = new CyclicBarrier(players.size());
        this.threadPool = threadPool;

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
        // ArrayList<Thread> player_threads = new ArrayList<>(player_workers.size());
        // for (PlayerWorker worker : player_workers) {
        // player_threads.add(new Thread(worker));
        // }

        long timeoutNS = TimeUnit.NANOSECONDS.convert(timeout);
        List<Future<Boolean>> futures;
        try {
            futures = threadPool.invokeAll(playerWorkers, timeoutNS, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            return false;
        }
        return true;
    }
}
