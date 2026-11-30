package cp2026.nerwowiec.parallel.workers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

import cp2026.nerwowiec.*;
import cp2026.nerwowiec.parallel.*;

public class PlayerWorker implements Callable<Void> {
    private Player player;
    private Iterator<Integer> drawingPile;
    private ArrayList<Integer> hand;
    private CyclicBarrier preparationBarrier;
    private CountDownLatch completionLatch;
    private List<Pile> playingPiles;
    private int index;
    private final List<RecordedMove> moves;

    public PlayerWorker(
            Player player,
            Iterator<Integer> drawingPile,
            CyclicBarrier preparationBarrier,
            CountDownLatch completionLatch,
            List<Pile> playingPiles,
            int index) {

        this.player = player;
        this.drawingPile = drawingPile;
        this.hand = new ArrayList<>(GameRules.HAND_SIZE);
        this.preparationBarrier = preparationBarrier;
        this.playingPiles = playingPiles;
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
        playingPiles.get(index).initialize(drawingPile.next());
        preparationBarrier.await();

        while (hand.size() > 0) {
            Player.Move move = player.chooseMove(getHandArr(), getPileTopsArr());
            if (Thread.interrupted()) {
                return null;
            }
            handleMove(move);
        }

        completionLatch.countDown();
        return null;
    }

    private void ensureHandDrawn() {
        while (hand.size() < GameRules.HAND_SIZE && drawingPile.hasNext()) {
            hand.add(drawingPile.next());
        }
    }

    private int[] getHandArr() {
        int[] handArr = new int[hand.size()];
        for (int i = 0; i < hand.size(); ++i) {
            handArr[i] = hand.get(i);
        }
        return handArr;
    }

    private int[] getPileTopsArr() {
        int[] arr = new int[playingPiles.size()];
        for (int i = 0; i < playingPiles.size(); ++i) {
            arr[i] = playingPiles.get(i).getTop();
        }
        return arr;
    }

    private void handleMove(Player.Move move) {
        switch (move) {
            case Player.Move.PlayCard(int cardIndex, int pileIndex) -> {
                if (!cardExists(cardIndex) || !pileExists(pileIndex)) {
                    return;
                }
                Pile pile = playingPiles.get(pileIndex);
                int attemptedCard = hand.get(cardIndex);
                long time = pile.tryPlayCard(attemptedCard);
                if (time > -1) {
                    moves.add(new RecordedMove(time, index, pileIndex, attemptedCard));
                    hand.remove(cardIndex);
                    ensureHandDrawn();
                }
            }
            case Player.Move.Wait() -> {
            }
        }
    }

    private boolean cardExists(int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean pileExists(int pileIndex) {
        return pileIndex >= 0 && pileIndex < playingPiles.size();
    }
}
