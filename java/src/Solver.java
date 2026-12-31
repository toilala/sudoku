public final class Solver {

    private static final int ALL = 0x3FE;

    private Solver() {
    }

    public static boolean solve(int[] grid) {
        int[] rows = new int[9];
        int[] cols = new int[9];
        int[] boxes = new int[9];
        if (!load(grid, rows, cols, boxes)) {
            return false;
        }
        return fill(grid, rows, cols, boxes);
    }

    public static int countSolutions(int[] grid, int limit) {
        int[] rows = new int[9];
        int[] cols = new int[9];
        int[] boxes = new int[9];
        if (!load(grid, rows, cols, boxes)) {
            return 0;
        }
        return count(grid, rows, cols, boxes, limit);
    }

    public static boolean consistent(int[] grid) {
        int[] rows = new int[9];
        int[] cols = new int[9];
        int[] boxes = new int[9];
        return load(grid, rows, cols, boxes);
    }

    private static boolean load(int[] grid, int[] rows, int[] cols, int[] boxes) {
        for (int i = 0; i < 81; i++) {
            int d = grid[i];
            if (d == 0) {
                continue;
            }
            int bit = 1 << d;
            int r = i / 9;
            int c = i % 9;
            int b = (r / 3) * 3 + c / 3;
            if ((rows[r] & bit) != 0 || (cols[c] & bit) != 0 || (boxes[b] & bit) != 0) {
                return false;
            }
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;
        }
        return true;
    }

    private static int pick(int[] grid, int[] rows, int[] cols, int[] boxes, int[] maskOut) {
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
            int free = ~(rows[r] | cols[c] | boxes[b]) & ALL;
            if (free == 0) {
                return -2;
            }
            int n = Integer.bitCount(free);
            if (n < fewest) {
                fewest = n;
                pick = i;
                mask = free;
                if (n == 1) {
                    break;
                }
            }
        }
        maskOut[0] = mask;
        return pick;
    }

    private static boolean fill(int[] grid, int[] rows, int[] cols, int[] boxes) {
        int[] mask = new int[1];
        int i = pick(grid, rows, cols, boxes, mask);
        if (i == -2) {
            return false;
        }
        if (i < 0) {
            return true;
        }
        int r = i / 9;
        int c = i % 9;
        int b = (r / 3) * 3 + c / 3;
        for (int d = 1; d <= 9; d++) {
            int bit = 1 << d;
            if ((mask[0] & bit) == 0) {
                continue;
            }
            grid[i] = d;
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;
            if (fill(grid, rows, cols, boxes)) {
                return true;
            }
            grid[i] = 0;
            rows[r] &= ~bit;
            cols[c] &= ~bit;
            boxes[b] &= ~bit;
        }
        return false;
    }

    private static int count(int[] grid, int[] rows, int[] cols, int[] boxes, int limit) {
        int[] mask = new int[1];
        int i = pick(grid, rows, cols, boxes, mask);
        if (i == -2) {
            return 0;
        }
        if (i < 0) {
            return 1;
        }
        int r = i / 9;
        int c = i % 9;
        int b = (r / 3) * 3 + c / 3;
        int total = 0;
        for (int d = 1; d <= 9 && total < limit; d++) {
            int bit = 1 << d;
            if ((mask[0] & bit) == 0) {
                continue;
            }
            grid[i] = d;
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;
            total += count(grid, rows, cols, boxes, limit - total);
            grid[i] = 0;
            rows[r] &= ~bit;
            cols[c] &= ~bit;
            boxes[b] &= ~bit;
        }
        return total;
    }
}
