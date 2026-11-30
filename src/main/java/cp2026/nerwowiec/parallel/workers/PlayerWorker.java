package cp2026.nerwowiec.parallel.workers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

import cp2026.nerwowiec.*;
import cp2026.nerwowiec.parallel.*;

public class PlayerWorker implements Callable<List<RecordedMove>> {
    private Player player;
    private Iterator<Integer> drawingPile;
    private ArrayList<Integer> hand;
    private CountDownLatch preparationLatch;
    private CountDownLatch completionLatch;
    private CountDownLatch shutdownLatch;
    private List<Pile> playingPiles;
    private int index;
    private final List<RecordedMove> moves;
    private long startNanos;

    public PlayerWorker(
            Player player,
            Iterator<Integer> drawingPile,
            CountDownLatch preparationLatch,
            CountDownLatch completionLatch,
            CountDownLatch shutdownLatch,
            List<Pile> playingPiles,
            int index) {

        this.player = player;
        this.drawingPile = drawingPile;
        this.hand = new ArrayList<>(GameRules.HAND_SIZE);
        this.preparationLatch = preparationLatch;
        this.completionLatch = completionLatch;
        this.shutdownLatch = shutdownLatch;
        this.playingPiles = playingPiles;
        this.index = index;
        this.moves = new ArrayList<>();
    }

    public void setStartNanos(long startNanos) {
        this.startNanos = startNanos;
    }

    public List<RecordedMove> getMoves() {
        return moves;
    }

    @Override
    public List<RecordedMove> call() throws InterruptedException, BrokenBarrierException {
        try {
            ensureHandDrawn();
            playingPiles.get(index).initialize(drawingPile.next());
            preparationLatch.countDown();
            preparationLatch.await();

            while (hand.size() > 0) {
                Player.Move move = playerAskMove();
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                handleMove(move);
            }

            completionLatch.countDown();
        } finally {
            shutdownLatch.countDown();
        }
        return moves;
    }

    private void ensureHandDrawn() {
        while (hand.size() < GameRules.HAND_SIZE && drawingPile.hasNext()) {
            hand.add(drawingPile.next());
        }
    }

    private Player.Move playerAskMove() throws InterruptedException {
        Player.Move move = null;
        try {
            move = player.chooseMove(getHandArr(), getPileTopsArr());
        } catch (InterruptedException e) {
            throw e;
        } catch (Throwable ignored) {}
        return move != null ? move : Player.Move.WAIT;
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
                    moves.add(new RecordedMove(time - startNanos, index, pileIndex, attemptedCard));
                    hand.remove(cardIndex);
                    ensureHandDrawn();
                }
            }
            case Player.Move.Wait() -> {
            }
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

    private boolean cardExists(int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean pileExists(int pileIndex) {
        return pileIndex >= 0 && pileIndex < playingPiles.size();
    }
}
