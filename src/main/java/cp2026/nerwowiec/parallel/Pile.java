package cp2026.nerwowiec.parallel;

import cp2026.nerwowiec.*;

public class Pile {
    volatile int top;

    public Pile() {}

    public void initialize(int card) {
        top = card;
    }

    // Returns the time the card was played or -1 on failure.
    public synchronized long tryPlayCard(int card) {
        if (!GameRules.isInSequence(top, card)) {
            return -1;
        }
        long time = Clock.nanoTime();
        top = card;
        return time;
    }

    public int getTop() {
        return top;
    }
}
