import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class Generator {

    private Generator() {
    }

    public static int[] complete(Random random) {
        int[] grid = new int[81];
        int[] rows = new int[9];
        int[] cols = new int[9];
        int[] boxes = new int[9];
        fill(grid, rows, cols, boxes, random);
        return grid;
    }

    private static boolean fill(int[] grid, int[] rows, int[] cols, int[] boxes, Random random) {
        int pick = -1;
        int fewest = 10;
        int mask = 0;
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0) {
                continue;
            }
            int r = i / 9;
            int c = i % 9;
            int b = (r / 3) * 3 + c / 3;
            int free = ~(rows[r] | cols[c] | boxes[b]) & 0x3FE;
            if (free == 0) {
                return false;
            }
            int n = Integer.bitCount(free);
            if (n < fewest) {
                fewest = n;
                pick = i;
                mask = free;
            }
        }
        if (pick < 0) {
            return true;
        }
        int r = pick / 9;
        int c = pick % 9;
        int b = (r / 3) * 3 + c / 3;
        List<Integer> digits = new ArrayList<>();
        for (int d = 1; d <= 9; d++) {
            if ((mask & (1 << d)) != 0) {
                digits.add(d);
            }
        }
        Collections.shuffle(digits, random);
        for (int d : digits) {
            int bit = 1 << d;
            grid[pick] = d;
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;
            if (fill(grid, rows, cols, boxes, random)) {
                return true;
            }
            grid[pick] = 0;
            rows[r] &= ~bit;
            cols[c] &= ~bit;
            boxes[b] &= ~bit;
        }
        return false;
    }

    public static int[] puzzle(String difficulty, Random random) {
        int holes = holes(difficulty);
        int[] grid = complete(random);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 81; i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);
        int removed = 0;
        for (int index : order) {
            if (removed >= holes) {
                break;
            }
            int digit = grid[index];
            grid[index] = 0;
            if (Solver.countSolutions(grid, 2) == 1) {
                removed++;
            } else {
                grid[index] = digit;
            }
        }
        return grid;
    }

    public static int holes(String difficulty) {
        if ("easy".equals(difficulty)) {
            return 40;
        }
        if ("medium".equals(difficulty)) {
            return 48;
        }
        if ("hard".equals(difficulty)) {
            return 54;
        }
        throw new IllegalArgumentException("difficulty must be easy, medium or hard");
    }
}
