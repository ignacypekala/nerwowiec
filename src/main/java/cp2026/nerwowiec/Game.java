package cp2026.nerwowiec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/*package-prviate*/ class Game {
    private final List<Pile> piles;
    private final Duration timeout;
    private final CountDownLatch preparationLatch;
    private final CountDownLatch completionLatch;
    private final CountDownLatch shutdownLatch;
    private final ExecutorService threadPool;
    private final List<PlayerWorker> playerWorkers;

    public Game(
            final List<Player> players,
            final List<Iterator<Integer>> drawingPiles,
            final Duration timeout,
            final ExecutorService threadPool) {

        piles = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            piles.add(new Pile());
        }
        this.timeout = timeout;
        preparationLatch = new CountDownLatch(players.size() + 1);
        completionLatch = new CountDownLatch(players.size() - 1);
        shutdownLatch = new CountDownLatch(players.size());
        this.threadPool = threadPool;

        playerWorkers = new ArrayList<>(players.size());
        for (int i = 0; i < players.size(); ++i) {
            playerWorkers.add(
                    new PlayerWorker(
                            players.get(i),
                            drawingPiles.get(i),
                            preparationLatch,
                            completionLatch,
                            shutdownLatch,
                            piles,
                            i));
        }
    }

    public List<RecordedMove> run() throws InterruptedException {
        final List<Future<List<RecordedMove>>> futures = new ArrayList<>();

        // Avoids the unfairness caused by the last thread
        // not having to wait on the preparationLatch.
        Collections.shuffle(playerWorkers);

        for (final PlayerWorker worker : playerWorkers) {
            futures.add(threadPool.submit(worker));
        }
        final List<RecordedMove> transcript = new ArrayList<>();

        final long startNanos = Clock.nanoTime();
        for (final PlayerWorker worker : playerWorkers) {
            worker.setStartNanos(startNanos);
        }
        try {
            preparationLatch.countDown();
            preparationLatch.await();
            completionLatch.await(TimeUnit.NANOSECONDS.convert(timeout), TimeUnit.NANOSECONDS);
        } finally {
            for (final Future<List<RecordedMove>> future : futures) {
                future.cancel(true);
            }
        }
        shutdownLatch.await();

        for (int i = 0; i < playerWorkers.size(); i++) {
            transcript.addAll(playerWorkers.get(i).getMoves());
        }
        return transcript;
    }
}
