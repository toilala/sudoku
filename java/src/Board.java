import java.util.List;

public final class Board {

    public static final int CELLS = 81;

    private Board() {
    }

    public static int row(int index) {
        return index / 9;
    }

    public static int col(int index) {
        return index % 9;
    }

    public static int box(int index) {
        return (row(index) / 3) * 3 + col(index) / 3;
    }

    public static int index(int row, int col) {
        return (row - 1) * 9 + (col - 1);
    }

    public static int[] copy(int[] cells) {
        int[] out = new int[CELLS];
        System.arraycopy(cells, 0, out, 0, CELLS);
        return out;
    }

    public static int[] parse(List<?> raw) {
        int[] cells = new int[CELLS];
        if (raw.size() == 9 && raw.get(0) instanceof List) {
            for (int r = 0; r < 9; r++) {
                Object row = raw.get(r);
                if (!(row instanceof List) || ((List<?>) row).size() != 9) {
                    throw new IllegalArgumentException("every row must have 9 cells");
                }
                List<?> values = (List<?>) row;
                for (int c = 0; c < 9; c++) {
                    cells[r * 9 + c] = digit(values.get(c));
                }
            }
            return cells;
        }
        if (raw.size() != CELLS) {
            throw new IllegalArgumentException("grid must be 81 numbers or 9 rows of 9, got " + raw.size());
        }
        for (int i = 0; i < CELLS; i++) {
            cells[i] = digit(raw.get(i));
        }
        return cells;
    }

    private static int digit(Object value) {
        if (!(value instanceof Long)) {
            throw new IllegalArgumentException("every cell must be a whole number");
        }
        long d = (Long) value;
        if (d < 0 || d > 9) {
            throw new IllegalArgumentException("cells must be 0 to 9, got " + d);
        }
        return (int) d;
    }

    public static String problem(int[] cells) {
        if (cells.length != CELLS) {
            return "grid must have 81 cells";
        }
        for (int i = 0; i < CELLS; i++) {
            int d = cells[i];
            if (d < 0 || d > 9) {
                return "cells must be 0 to 9";
            }
            if (d == 0) {
                continue;
            }
            for (int j = 0; j < CELLS; j++) {
                if (j == i || cells[j] != d) {
                    continue;
                }
                if (row(i) == row(j)) {
                    return "two " + d + "s in row " + (row(i) + 1);
                }
                if (col(i) == col(j)) {
                    return "two " + d + "s in column " + (col(i) + 1);
                }
                if (box(i) == box(j)) {
                    return "two " + d + "s in box " + (box(i) + 1);
                }
            }
        }
        return null;
    }

    public static boolean complete(int[] cells) {
        for (int value : cells) {
            if (value == 0) {
                return false;
            }
        }
        return true;
    }

    public static String show(int[] cells) {
        StringBuilder out = new StringBuilder();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (c == 3 || c == 6) {
                    out.append(" | ");
                }
                out.append(cells[r * 9 + c] == 0 ? "." : String.valueOf(cells[r * 9 + c]));
                if (c < 8) {
                    out.append(' ');
                }
            }
            out.append('\n');
            if (r == 2 || r == 5) {
                out.append("------+-------+------\n");
            }
        }
        return out.toString();
    }
}
