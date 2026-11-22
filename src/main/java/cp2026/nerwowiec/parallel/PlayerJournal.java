package cp2026.nerwowiec.parallel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import cp2026.nerwowiec.*;

public class PlayerJournal {
    private int player;
    private List<RecordedMove> logs;

    public PlayerJournal(int player) {
        logs = new ArrayList<>();
        this.player = player;
    }

    public synchronized void log(long time, int stack, int card) {
        logs.add(new RecordedMove(time, player, stack, card));
    }
    
    public long size() {
        return logs.size();
    }

    public synchronized Stream<RecordedMove> stream() {
        return logs.stream();
    }

}
