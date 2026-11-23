package cp2026.nerwowiec.parallel.workers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

import cp2026.nerwowiec.*;

public class PlayerWorker implements Callable<Void> {
    private Player player;
    private Iterator<Integer> drawingStack;
    private ArrayList<Integer> hand;
    private CyclicBarrier preparationBarrier;
    private CountDownLatch completionLatch;
    private List<AtomicInteger> stackTops;
    private int index;
    private final List<RecordedMove> moves;

    public PlayerWorker(
            Player player,
            Iterator<Integer> drawing_stack,
            CyclicBarrier preparationBarrier,
            CountDownLatch completionLatch,
            List<AtomicInteger> stack_tops,
            int index) {

        this.player = player;
        this.drawingStack = drawing_stack;
        this.hand = new ArrayList<>(GameRules.HAND_SIZE);
        this.preparationBarrier = preparationBarrier;
        this.stackTops = stack_tops;
        this.index = index;
        this.completionLatch = completionLatch;
        this.moves = new ArrayList<>();
    }

    public List<RecordedMove> getMoves() {
        return moves;
    }

    @Override
    public Void call() throws InterruptedException, BrokenBarrierException {
        ensureHandDrawn();
        stackTops.get(index).set(drawingStack.next());
        preparationBarrier.await();

        while (hand.size() > 0) {
            Player.Move move = player.chooseMove(getHandArr(), getStackTopsArr());
            if (Thread.interrupted()) {
                return null;
            }
            handleMove(move);
        }

        completionLatch.countDown();
        return null;
    }
    
    private void ensureHandDrawn() {
        while (hand.size() < GameRules.HAND_SIZE && drawingStack.hasNext()) {
            hand.add(drawingStack.next());
        }
    }

    private int[] getHandArr() {
        int[] handArr = new int[hand.size()];
        for (int i = 0; i < hand.size(); ++i) {
            handArr[i] = hand.get(i);
        }
        return handArr;
    }

    private int[] getStackTopsArr() {
        int[] stackTopsArr = new int[stackTops.size()];
        for (int i = 0; i < stackTops.size(); ++i) {
            stackTopsArr[i] = stackTops.get(i).get();
        }
        return stackTopsArr;
    }

    private void handleMove(Player.Move move) {
        switch (move) {
            case Player.Move.PlayCard(int cardIndex, int stackIndex) -> {
                tryPlayCard(cardIndex, stackIndex);
            }
            case Player.Move.Wait() -> {}
        }
    }

    // Non-final attributes are reachable from within a lambda as oposed to local variables.
    private long time = -1;
    private boolean success = false;

    private void tryPlayCard(int cardIndex, int stackIndex) {
        if (!cardExists(cardIndex) || !stackExists(stackIndex)) {
            return;
        }

        int attemptedCard = hand.get(cardIndex);
        stackTops.get(stackIndex).getAndUpdate(stackTopCard -> {
            if (!GameRules.isInSequence(stackTopCard, attemptedCard)) {
                return stackTopCard;
            }
            time = Clock.nanoTime();
            success = true;
            return attemptedCard;
        });

        if (success) {
            moves.add(new RecordedMove(time, index, stackIndex, attemptedCard));
            time = -1;
            success = false;
            hand.remove(cardIndex);
            ensureHandDrawn();
        }

    }

    private boolean cardExists(int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean stackExists(int stackIndex) {
        return stackIndex >= 0 && stackIndex < stackTops.size();
    }
}
