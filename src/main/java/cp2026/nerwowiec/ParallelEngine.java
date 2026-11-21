package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ParallelEngine implements Engine {
    // TODO: Check if the thread pool has to be closed
    private ExecutorService threadPool = Executors.newCachedThreadPool();

    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout)
            throws InterruptedException {
        // throw new UnsupportedOperationException("Not implemented yet");
        return new ArrayList<>();
    }
}
