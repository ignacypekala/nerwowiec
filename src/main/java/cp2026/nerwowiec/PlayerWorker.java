package cp2026.nerwowiec;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

/*package-private*/ class PlayerWorker implements Callable<List<RecordedMove>> {
    private final Player player;
    private final Iterator<Integer> drawingPile;
    private final ArrayList<Integer> hand;
    private final CountDownLatch preparationLatch;
    private final CountDownLatch completionLatch;
    private final CountDownLatch shutdownLatch;
    private final List<Pile> playingPiles;
    private final int index;
    private final List<RecordedMove> moves;
    private long startNanos;

    public PlayerWorker(
            final Player player,
            final Iterator<Integer> drawingPile,
            final CountDownLatch preparationLatch,
            final CountDownLatch completionLatch,
            final CountDownLatch shutdownLatch,
            final List<Pile> playingPiles,
            final int index) {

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

    public void setStartNanos(final long startNanos) {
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
                final Player.Move move = playerAskMove();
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
        } catch (final InterruptedException e) {
            throw e;
        } catch (final Throwable ignored) {}
        return move != null ? move : Player.Move.WAIT;
    }

    private void handleMove(final Player.Move move) {
        switch (move) {
            case Player.Move.PlayCard(final int cardIndex, final int pileIndex) -> {
                if (!cardExists(cardIndex) || !pileExists(pileIndex)) {
                    return;
                }
                final Pile pile = playingPiles.get(pileIndex);
                final int attemptedCard = hand.get(cardIndex);
                final long time = pile.tryPlayCard(attemptedCard);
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
        final int[] handArr = new int[hand.size()];
        for (int i = 0; i < hand.size(); ++i) {
            handArr[i] = hand.get(i);
        }
        return handArr;
    }

    private int[] getPileTopsArr() {
        final int[] arr = new int[playingPiles.size()];
        for (int i = 0; i < playingPiles.size(); ++i) {
            arr[i] = playingPiles.get(i).getTop();
        }
        return arr;
    }

    private boolean cardExists(final int cardIndex) {
        return cardIndex >= 0 && cardIndex < hand.size();
    }

    private boolean pileExists(final int pileIndex) {
        return pileIndex >= 0 && pileIndex < playingPiles.size();
    }
}
