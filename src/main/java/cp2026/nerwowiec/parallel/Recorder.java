package cp2026.nerwowiec.parallel;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

import cp2026.nerwowiec.*;


public class Recorder implements Iterable<RecordedMove> {
    private int player;
    private List<RecordedMove> logs;

    public Recorder(int player) {
        logs = new ArrayList<>();
        this.player = player;
    }

    public void log(long time, int stack, int card) {
        logs.add(new RecordedMove(time, player, stack, card));
    }
    
    public long size() {
        return logs.size();
    }

	@Override
	public Iterator<RecordedMove> iterator() {
        return logs.iterator();
	}

    public Stream<RecordedMove> stream() {
        return logs.stream();
    }

}
