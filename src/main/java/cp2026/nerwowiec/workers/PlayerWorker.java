package cp2026.nerwowiec.workers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Callable;

import cp2026.nerwowiec.GameRules;
import cp2026.nerwowiec.Player;
import cp2026.nerwowiec.Player.Move;

public class PlayerWorker implements Callable<Boolean> {
    private Player player;
    private Iterator<Integer> drawingStack;
    private int index;
    private ArrayList<Integer> hand;
    private CyclicBarrier preparationBarrier;
    private List<AtomicInteger> stackTops;

    public PlayerWorker(Player player, Iterator<Integer> drawing_stack, int index, CyclicBarrier preparationBarrier,
            List<AtomicInteger> stack_tops) {
        this.player = player;
        this.drawingStack = drawing_stack;
        this.index = index;
        this.hand = new ArrayList<>(GameRules.HAND_SIZE);
        this.preparationBarrier = preparationBarrier;
        this.stackTops = stack_tops;
    }

    @Override
    public Boolean call() {
        for (int i = 0; i < GameRules.HAND_SIZE; ++i) {
            hand.add(drawingStack.next());
        }
        stackTops.get(index).set(drawingStack.next());

        try {
            preparationBarrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            return false;
        }

        while (hand.size() > 0) {
            int[] stackTopsArr = new int[stackTops.size()];
            for (int i = 0; i < stackTops.size(); ++i) {
                stackTopsArr[i] = stackTops.get(i).get();
            }
            int[] handArr = new int[GameRules.HAND_SIZE];
            for (int i = 0; i < GameRules.HAND_SIZE; ++i) {
                handArr[i] = hand.get(i);
            }

            Move move;
            try {
                move = player.chooseMove(handArr, stackTopsArr);
            } catch (InterruptedException e) {
                break;
            }

            switch (move) {
                case Move.PlayCard(int cardIndex, int stackIndex) -> {
                    tryPlayCard(cardIndex, stackIndex);
                }
                case Move.Wait() -> {
                }
            }
        }
        return true;
    }

    private void tryPlayCard(int cardIndex, int stackIndex) {
        if (!cardExists(cardIndex) || !stackExists(stackIndex)) {
            return;
        }

        int attemptedCard = hand.get(cardIndex);
        stackTops.get(stackIndex).getAndUpdate(stackTopCard -> {
            if (!GameRules.isInSequence(stackTopCard, attemptedCard)) {
                return stackTopCard;
            }
            // TODO: Record play
            return attemptedCard;
        });

    }

    private boolean cardExists(int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean stackExists(int stackIndex) {
        return stackIndex >= 0 && stackIndex < hand.size();
    }
}
