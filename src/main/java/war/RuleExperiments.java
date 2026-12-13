package war;

import java.util.*;
import java.util.function.*;

/** Paired experiments use identical deals/seeds; changing rules never changes the initial shuffle. */
public final class RuleExperiments {
    private RuleExperiments() { }
    public record Report(Simulation.Report baseline, Simulation.Report alternative,
                         int changedOutcomes, double meanRoundsDelta, Pairs pairs) { }

    public record Pairs(int bothFinished, int baselineOnlyCapped, int alternativeOnlyCapped,
                        int bothCapped, int bothWon, int winnerFlips, Double finishedMeanDelta) {
        public SimulationStatistics.Interval flipRate() {
            return SimulationStatistics.wilson(winnerFlips, bothWon);
        }
    }
    public static Report compare(List<String> names, Rules baseline, Rules alternative, long seed, int games,
                                 IntConsumer progress, BooleanSupplier cancelled) {
        return compare(names, baseline, alternative, seed, games, 1, progress, cancelled);
    }
    public static Report compare(List<String> names, Rules baseline, Rules alternative, long seed, int games,
                                 int workers, IntConsumer progress, BooleanSupplier cancelled) {
        Objects.requireNonNull(baseline); Objects.requireNonNull(alternative);
        Objects.requireNonNull(progress); Objects.requireNonNull(cancelled);
        if (baseline.shuffle() != alternative.shuffle())
            throw new IllegalArgumentException("Both variants must use the same shuffle");
        // Validate both complete configurations before any work/progress callback.
        WarGame.newGame(names, seed, baseline); WarGame.newGame(names, seed, alternative);
        Simulation.Report a = Simulation.runParallel(names, baseline, seed, games, workers, progress, cancelled);
        Simulation.Report b = Simulation.runParallel(names, alternative, seed, games, workers, n -> progress.accept(games + n), cancelled);
        int changed = 0, finished = 0, onlyA = 0, onlyB = 0, both = 0, wins = 0, flips = 0;
        long sum = 0;
        for (int i=0; i<games; i++) {
            var x = a.samples().get(i).result(); var y = b.samples().get(i).result();
            boolean capA = x.reason() == GameState.EndReason.ROUND_LIMIT;
            boolean capB = y.reason() == GameState.EndReason.ROUND_LIMIT;
            if (capA && capB) both++;
            else if (capA) onlyA++;
            else if (capB) onlyB++;
            else {
                finished++;
                sum += y.rounds() - x.rounds();
                if (x.winner() != null && y.winner() != null) {
                    wins++;
                    if (!x.winner().equals(y.winner())) flips++;
                }
            }
            if (x.status() != y.status() || x.reason() != y.reason() || !Objects.equals(x.winner(), y.winner())) changed++;
        }
        return new Report(a, b, changed, b.meanRounds() - a.meanRounds(),
                new Pairs(finished, onlyA, onlyB, both, wins, flips,
                        finished == 0 ? null : (double) sum / finished));
    }
}
