package war;

import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PairedAuditTest {
    final List<String> names = List.of("A", "B");

    @Test void allCappedHasNoWinnerEstimate() {
        var rules = new Rules(3,1,true);
        var report = RuleExperiments.compare(names,rules,rules,42,8,n->{},()->false);
        assertEquals(8, report.pairs().bothCapped());
        assertNull(report.pairs().finishedMeanDelta());
        assertNull(report.pairs().flipRate().estimate());
        assertTrue(Reports.comparison(report).contains("\"finishedMeanDelta\":null"));
    }

    @Test void everyPairHasOneCategoryRegardlessOfWorkerCount() {
        var a = new Rules(3,500,true);
        var b = new Rules(1,500,true);
        var report = RuleExperiments.compare(names,a,b,42,1000,4,n->{},()->false);
        var p = report.pairs();
        assertEquals(108, p.bothFinished());
        assertEquals(86, p.baselineOnlyCapped());
        assertEquals(403, p.alternativeOnlyCapped());
        assertEquals(403, p.bothCapped());
        assertEquals(9, p.winnerFlips());
        assertEquals(Simulation.run(names,a,42,1000),report.baseline());
        assertEquals(Simulation.run(names,b,42,1000),report.alternative());
    }

    @Test void replaySelectsItsOwnShuffle(@TempDir Path dir) throws Exception {
        assertNotEquals(Card.shuffled(42,Shuffle.SPLITMIX64),Card.shuffled(42+(1L<<48),Shuffle.SPLITMIX64));
        for (var shuffle : Shuffle.values()) {
            Path file = dir.resolve("test.war");
            var rules = new Rules(3,100,true,shuffle);
            assertEquals(Replay.write(file,names,42,rules),Replay.verify(file));
            assertTrue(Files.readString(file).startsWith(shuffle == Shuffle.CLASSIC ? "WAR-REPLAY/1" : "WAR-REPLAY/2"));
        }
    }
}
