package cp2026.nerwowiec.parallel;

import java.util.ArrayList;
import java.util.List;

import cp2026.nerwowiec.*;

public class GameJournal {
    private List<PlayerJournal> playerJournals;

    public GameJournal() {
        this.playerJournals = new ArrayList<>();
    }

    public void addPlayerJournal(PlayerJournal playerJournal) {
        playerJournals.add(playerJournal);
    }

    public List<RecordedMove> getEntries() {
        return playerJournals.stream().flatMap(PlayerJournal::stream).toList();
    }
}
