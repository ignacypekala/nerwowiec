package cp2026.nerwowiec;

import java.util.ArrayList;
import java.util.List;

public class Recorder {
    private int player;
    private List<RecordedMove> logs;

    public Recorder(int player) {
        logs = new ArrayList<>();
        this.player = player;
    }

    public void log(long time, int stack, int card) {
        logs.add(new RecordedMove(time, player, stack, card));
    }
}
