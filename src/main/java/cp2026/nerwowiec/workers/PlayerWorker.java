package cp2026.nerwowiec.workers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import cp2026.nerwowiec.Player;

public class PlayerWorker implements Runnable {
    private Player player;
    private Iterator<Integer> drawing_stack;
    private int index;
    private List<Integer> hand;
    private CyclicBarrier preparation_barrier;
    private List<AtomicInteger> stack_tops;

    public PlayerWorker(Player player, Iterator<Integer> drawing_stack, int index, CyclicBarrier preparation_barrier,
            List<AtomicInteger> stack_tops) {
        this.player = player;
        this.drawing_stack = drawing_stack;
        this.index = index;
        this.hand = new ArrayList<>(4);
        this.preparation_barrier = preparation_barrier;
        this.stack_tops = stack_tops;
    }

    @Override
    public void run() {
        for (int i = 0; i < 4; ++i) {
            hand.add(drawing_stack.next());
        }
        stack_tops.get(index).set(drawing_stack.next());

        try {
            preparation_barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            return;
        }
        
        while (hand.size() > 0) {

        }
    }
}
