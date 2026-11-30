package cp2026.nerwowiec;

/*package-prviate*/ class Pile {
    private volatile int top;

    public Pile() {}

    public void initialize(final int card) {
        top = card;
    }

    // Returns the time the card was played or -1 on failure.
    public synchronized long tryPlayCard(final int card) {
        if (!GameRules.isInSequence(top, card)) {
            return -1;
        }
        final long time = Clock.nanoTime();
        top = card;
        return time;
    }

    public int getTop() {
        return top;
    }
}
