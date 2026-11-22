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
import cp2026.nerwowiec.parallel.*;

public class PlayerWorker implements Callable<Boolean> {
    private Player player;
    private Iterator<Integer> drawingStack;
    private ArrayList<Integer> hand;
    private CyclicBarrier preparationBarrier;
    private CountDownLatch completionLatch;
    private List<AtomicInteger> stackTops;
    private PlayerJournal journal;
    private int index;

    public PlayerWorker(
            Player player,
            Iterator<Integer> drawing_stack,
            CyclicBarrier preparationBarrier,
            CountDownLatch completionLatch,
            List<AtomicInteger> stack_tops,
            PlayerJournal recorder,
            int index) {

        this.player = player;
        this.drawingStack = drawing_stack;
        this.hand = new ArrayList<>(GameRules.HAND_SIZE);
        this.preparationBarrier = preparationBarrier;
        this.stackTops = stack_tops;
        this.journal = recorder;
        this.index = index;
        this.completionLatch = completionLatch;
    }

    @Override
    public Boolean call() throws InterruptedException, BrokenBarrierException {
        for (int i = 0; i < GameRules.HAND_SIZE; ++i) {
            System.out.println("Draw a card for hand");
            hand.add(drawingStack.next());
        }
        System.out.println("Draw a card for the table");
        stackTops.get(index).set(drawingStack.next());

        preparationBarrier.await();

        while (hand.size() > 0) {
            int[] stackTopsArr = new int[stackTops.size()];
            for (int i = 0; i < stackTops.size(); ++i) {
                stackTopsArr[i] = stackTops.get(i).get();
            }
            int[] handArr = new int[hand.size()];
            for (int i = 0; i < hand.size(); ++i) {
                handArr[i] = hand.get(i);
            }

            Player.Move move;
            move = player.chooseMove(handArr, stackTopsArr);
            if (Thread.interrupted()) {
                System.out.println("PlayerWorker quitting (interrupted)");
                return false;
            }

            switch (move) {
                case Player.Move.PlayCard(int cardIndex, int stackIndex) -> {
                    tryPlayCard(cardIndex, stackIndex);
                }
                case Player.Move.Wait() -> {
                }
            }
        }

        completionLatch.countDown();

        System.out.println("PlayerWorker quitting (success)");
        return true;
    }

    // Non-final attributes are reachable from within a lambda as oposed to local
    // variables.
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
            journal.log(time, stackIndex, cardIndex);
            time = -1;
            success = false;
            hand.remove(cardIndex);
            if (drawingStack.hasNext()) {
                hand.add(cardIndex, drawingStack.next());
            }
        }

    }

    private boolean cardExists(int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean stackExists(int stackIndex) {
        return stackIndex >= 0 && stackIndex < stackTops.size();
    }
}
