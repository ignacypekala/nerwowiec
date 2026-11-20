package cp2026.nerwowiec.workers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.ParallelEngine;
import cp2026.nerwowiec.Player;

public class GameWorker implements Runnable {

    private List<AtomicInteger> stack_tops;
    private Duration timeout;
    private CyclicBarrier preparation_barrier;

    public GameWorker(List<Player> players, List<Iterator<Integer>> drawing_stacks, Duration timeout,
            ExecutorService threadPool) {

        List<PlayerWorker> playerWorkers = new ArrayList<>();
        for (int i = 0; i < players.size(); ++i) {
            playerWorkers.add(new PlayerWorker(players.get(i), drawing_stacks.get(i), i, preparation_barrier, stack_tops));
        }
        try {
            threadPool.invokeAll(playerWorkers, timeout.getNano(), TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            return;
        }

        stack_tops = new ArrayList<>(players.size());
        this.timeout = timeout;
        preparation_barrier = new CyclicBarrier(players.size());
    }

    @Override
    public void run() {
        // ArrayList<Thread> player_threads = new ArrayList<>(player_workers.size());
        // for (PlayerWorker worker : player_workers) {
        //     player_threads.add(new Thread(worker));
        // }

    }
}
