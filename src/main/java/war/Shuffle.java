package war;

import java.util.Random;

/** Replay v1 uses the original Java Random stream. V2 specifies SplitMix64 explicitly. */
public enum Shuffle {
    CLASSIC, SPLITMIX64;

    interface Draw { int below(int bound); }

    Draw stream(long seed) {
        if (this == CLASSIC) return new Random(seed)::nextInt;
        return new Draw() {
            private long state = seed;
            private long next() {
                long z = (state += 0x9e3779b97f4a7c15L);
                z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
                z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
                return z ^ (z >>> 31);
            }
            public int below(int bound) {
                // Reject the short last bucket to avoid modulo bias.
                long value, remainder;
                do {
                    value = next() >>> 1;
                    remainder = value % bound;
                } while (value - remainder + (bound - 1) < 0);
                return (int) remainder;
            }
        };
    }

    static Shuffle parse(String value) {
        return switch (value) {
            case "classic" -> CLASSIC;
            case "splitmix64" -> SPLITMIX64;
            default -> throw new IllegalArgumentException("Use --shuffle classic or splitmix64");
        };
    }
}
