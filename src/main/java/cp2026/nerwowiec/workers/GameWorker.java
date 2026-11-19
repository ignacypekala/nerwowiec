package cp2026.nerwowiec.workers;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.Player;

public class GameWorker implements Runnable {
    private List<PlayerWorker> player_workers;
    private List<AtomicInteger> stack_tops;
    private Duration timeout;
    private CyclicBarrier preparation_barrier;

    public GameWorker(List<Player> players, List<Iterator<Integer>> drawing_stacks, Duration timeout) {
        player_workers = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            player_workers
                    .add(new PlayerWorker(players.get(i), drawing_stacks.get(i), i, preparation_barrier, stack_tops));
        }
        stack_tops = new ArrayList<>(players.size());
        this.timeout = timeout;
        preparation_barrier = new CyclicBarrier(players.size());
    }

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }
}
