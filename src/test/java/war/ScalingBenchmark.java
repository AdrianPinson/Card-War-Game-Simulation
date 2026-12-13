package war;

import java.util.*;
import java.lang.management.ManagementFactory;

/** Standalone experiment, deliberately excluded from ordinary unit tests. */
public final class ScalingBenchmark {
    private ScalingBenchmark() {}
    public static void main(String[] args) {
        int games = args.length == 0 ? 10000 : Integer.parseInt(args[0]);
        var names = List.of("A", "B");
        var rules = new Rules(3,500,true);
        var pools = ManagementFactory.getMemoryPoolMXBeans().stream()
                .filter(p -> p.getType() == java.lang.management.MemoryType.HEAP).toList();
        Simulation.Report reference = null;
        double baseline = 0;
        for (int workers : new int[]{1,2,4,8,16}) {
            Simulation.runParallel(names,rules,42,100,workers,n->{},()->false);
            pools.forEach(java.lang.management.MemoryPoolMXBean::resetPeakUsage);
            long start = System.nanoTime();
            var report = Simulation.runParallel(names,rules,42,games,workers,n->{},()->false);
            double seconds = (System.nanoTime() - start) / 1e9;
            long peak = pools.stream().mapToLong(p -> p.getPeakUsage().getUsed()).sum();
            if (reference == null) { reference = report; baseline = seconds; }
            if (!report.equals(reference)) throw new AssertionError("Report differs for " + workers);
            System.out.printf(Locale.ROOT,"workers=%d games=%d seconds=%.3f speedup=%.2f efficiency=%.1f%% sum_heap_pool_peaks_MiB=%.1f%n",
                    workers,games,seconds,baseline/seconds,100*baseline/seconds/workers,peak/1048576.0);
        }
    }
}
