package cp2026.nerwowiec.parallel;

import java.util.ArrayList;
import java.util.List;

import cp2026.nerwowiec.*;

public class RecorderCollection {
    private List<Recorder> recorders;

    public RecorderCollection() {
        this.recorders = new ArrayList<>();
    }

    public void addRecorder(Recorder recorder) {
        recorders.add(recorder);
    }

    public List<RecordedMove> getRecords() {
        return recorders.stream().flatMap(Recorder::stream).toList();
    }
}
