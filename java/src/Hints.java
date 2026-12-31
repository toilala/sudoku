import java.util.ArrayList;
import java.util.List;

public final class Hints {

    public static final class Hint {
        public String technique;
        public int row = -1;
        public int col = -1;
        public int digit = 0;
        public String explanation;
        public List<int[]> cells = new ArrayList<>();
    }

    private Hints() {
    }

    public static int[] candidates(int[] grid) {
        int[] masks = new int[81];
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0) {
                continue;
            }
            int r = i / 9;
            int c = i % 9;
            int used = 0;
            for (int k = 0; k < 81; k++) {
                int d = grid[k];
                if (d == 0) {
                    continue;
                }
                int kr = k / 9;
                int kc = k % 9;
                if (kr == r || kc == c || (kr / 3 == r / 3 && kc / 3 == c / 3)) {
                    used |= 1 << d;
                }
            }
            masks[i] = ~used & 0x3FE;
        }
        return masks;
    }

    public static Hint find(int[] grid) {
        int[] masks = candidates(grid);
        Hint hint = nakedSingle(grid, masks);
        if (hint == null) {
            hint = hiddenSingle(grid, masks);
        }
        if (hint == null) {
            hint = nakedPair(grid, masks);
        }
        return hint;
    }

    private static Hint nakedSingle(int[] grid, int[] masks) {
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0 || Integer.bitCount(masks[i]) != 1) {
                continue;
            }
            int digit = Integer.numberOfTrailingZeros(masks[i]);
            Hint hint = new Hint();
            hint.technique = "naked single";
            hint.row = i / 9 + 1;
            hint.col = i % 9 + 1;
            hint.digit = digit;
            hint.cells.add(new int[]{hint.row, hint.col});
            hint.explanation = name(i) + " can only be " + digit + ": " + blockedBy(grid, i, digit, 4) + ".";
            return hint;
        }
        return null;
    }

    private static Hint hiddenSingle(int[] grid, int[] masks) {
        for (int unit = 0; unit < 3; unit++) {
            for (int n = 0; n < 9; n++) {
                for (int digit = 1; digit <= 9; digit++) {
                    int spot = -1;
                    int count = 0;
                    for (int i : unitCells(unit, n)) {
                        if (grid[i] == 0 && (masks[i] & (1 << digit)) != 0) {
                            count++;
                            spot = i;
                        }
                    }
                    if (count != 1) {
                        continue;
                    }
                    Hint hint = new Hint();
                    hint.technique = "hidden single in a " + unitName(unit);
                    hint.row = spot / 9 + 1;
                    hint.col = spot % 9 + 1;
                    hint.digit = digit;
                    hint.cells.add(new int[]{hint.row, hint.col});
                    StringBuilder why = new StringBuilder();
                    int shown = 0;
                    for (int other : unitCells(unit, n)) {
                        if (other == spot || grid[other] != 0 || shown >= 3) {
                            continue;
                        }
                        String witness = witnessName(grid, other, digit);
                        if (witness == null) {
                            continue;
                        }
                        if (shown > 0) {
                            why.append(", ");
                        }
                        why.append(name(other)).append(" by the ").append(digit).append(" at ").append(witness);
                        shown++;
                    }
                    hint.explanation = "in " + unitName(unit) + " " + (n + 1) + ", " + digit
                            + " has only one place left: " + name(spot) + ". the rest of the "
                            + unitName(unit) + " is blocked: " + why + ".";
                    return hint;
                }
            }
        }
        return null;
    }

    private static Hint nakedPair(int[] grid, int[] masks) {
        for (int unit = 0; unit < 3; unit++) {
            for (int n = 0; n < 9; n++) {
                int first = -1;
                int second = -1;
                int pairMask = 0;
                for (int i : unitCells(unit, n)) {
                    if (grid[i] != 0 || Integer.bitCount(masks[i]) != 2) {
                        continue;
                    }
                    for (int j : unitCells(unit, n)) {
                        if (j <= i || grid[j] != 0 || masks[j] != masks[i]) {
                            continue;
                        }
                        if (pairMask == 0) {
                            first = i;
                            second = j;
                            pairMask = masks[i];
                        }
                    }
                }
                if (pairMask == 0) {
                    continue;
                }
                int a = Integer.numberOfTrailingZeros(pairMask);
                int b = Integer.numberOfTrailingZeros(pairMask & ~(1 << a));
                String pair = name(first) + " and " + name(second) + " are the only cells in "
                        + unitName(unit) + " " + (n + 1) + " that can hold " + a + " and " + b
                        + ", so " + a + " and " + b + " come out of the rest of the " + unitName(unit) + ".";

                int[] reduced = masks.clone();
                for (int other : unitCells(unit, n)) {
                    if (other == first || other == second || grid[other] != 0) {
                        continue;
                    }
                    reduced[other] &= ~pairMask;
                }
                for (int i = 0; i < 81; i++) {
                    if (grid[i] != 0 || Integer.bitCount(reduced[i]) != 1) {
                        continue;
                    }
                    int digit = Integer.numberOfTrailingZeros(reduced[i]);
                    Hint hint = new Hint();
                    hint.technique = "naked pair, then a single";
                    hint.row = i / 9 + 1;
                    hint.col = i % 9 + 1;
                    hint.digit = digit;
                    hint.cells.add(new int[]{first / 9 + 1, first % 9 + 1});
                    hint.cells.add(new int[]{second / 9 + 1, second % 9 + 1});
                    hint.cells.add(new int[]{hint.row, hint.col});
                    hint.explanation = pair + " that leaves " + name(i) + " with only " + digit + ".";
                    return hint;
                }

                Hint hint = new Hint();
                hint.technique = "naked pair";
                hint.explanation = pair;
                hint.cells.add(new int[]{first / 9 + 1, first % 9 + 1});
                hint.cells.add(new int[]{second / 9 + 1, second % 9 + 1});
                return hint;
            }
        }
        return null;
    }

    private static int[] unitCells(int unit, int n) {
        int[] cells = new int[9];
        for (int k = 0; k < 9; k++) {
            if (unit == 0) {
                cells[k] = n * 9 + k;
            } else if (unit == 1) {
                cells[k] = k * 9 + n;
            } else {
                int base = (n / 3) * 27 + (n % 3) * 3;
                cells[k] = base + (k / 3) * 9 + (k % 3);
            }
        }
        return cells;
    }

    private static String unitName(int unit) {
        return unit == 0 ? "row" : unit == 1 ? "column" : "box";
    }

    private static String name(int index) {
        return "r" + (index / 9 + 1) + "c" + (index % 9 + 1);
    }

    private static String witnessName(int[] grid, int index, int digit) {
        for (int k = 0; k < 81; k++) {
            if (grid[k] != digit) {
                continue;
            }
            if (k / 9 == index / 9 || k % 9 == index % 9
                    || ((k / 9) / 3 == (index / 9) / 3 && (k % 9) / 3 == (index % 9) / 3)) {
                return name(k);
            }
        }
        return null;
    }

    private static String blockedBy(int[] grid, int index, int digit, int limit) {
        List<String> found = new ArrayList<>();
        for (int d = 1; d <= 9 && found.size() < limit; d++) {
            if (d == digit) {
                continue;
            }
            String witness = witnessName(grid, index, d);
            if (witness != null) {
                found.add(d + " at " + witness);
            }
        }
        if (found.isEmpty()) {
            return "it is the only digit its row, column and box leave open";
        }
        return "every other digit is already placed in its row, column or box (" + String.join(", ", found) + ")";
    }
}
