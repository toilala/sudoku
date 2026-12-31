import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class SelfTest {

    private static int failures = 0;

    public static void main(String[] args) {
        Random random = new Random(20261231L);
        Map<String, Integer> techniques = new LinkedHashMap<>();
        Map<String, String> firstExample = new LinkedHashMap<>();

        for (String difficulty : new String[]{"easy", "medium", "hard"}) {
            for (int round = 1; round <= 3; round++) {
                long start = System.currentTimeMillis();
                int[] puzzle = Generator.puzzle(difficulty, random);
                long took = System.currentTimeMillis() - start;
                int givens = 0;
                for (int value : puzzle) {
                    if (value != 0) {
                        givens++;
                    }
                }
                int solutions = Solver.countSolutions(Board.copy(puzzle), 2);
                check("unique solution", difficulty + " #" + round, solutions == 1, "solutions=" + solutions);

                int[] solved = Board.copy(puzzle);
                boolean ok = Solver.solve(solved);
                check("solves", difficulty + " #" + round, ok && Board.complete(solved) && Board.problem(solved) == null,
                        "complete=" + Board.complete(solved) + " problem=" + Board.problem(solved));
                boolean keepsGivens = true;
                for (int i = 0; i < 81; i++) {
                    if (puzzle[i] != 0 && solved[i] != puzzle[i]) {
                        keepsGivens = false;
                    }
                }
                check("solution keeps the givens", difficulty + " #" + round, keepsGivens, "");

                System.out.println(difficulty + " #" + round + ": " + givens + " givens, " + took + " ms to generate");
                if (round == 1) {
                    System.out.println(Board.show(puzzle));
                }

                int[] answer = solved;
                int[] board = Board.copy(puzzle);
                int applied = 0;
                for (int step = 0; step < 200; step++) {
                    Hints.Hint hint = Hints.find(board);
                    if (hint == null) {
                        break;
                    }
                    techniques.merge(hint.technique, 1, Integer::sum);
                    if (!firstExample.containsKey(hint.technique)) {
                        firstExample.put(hint.technique, hint.explanation);
                    }
                    if (hint.row > 0) {
                        int index = (hint.row - 1) * 9 + (hint.col - 1);
                        check("hint digit is the solution digit", difficulty + " #" + round + " " + hint.technique,
                                answer[index] == hint.digit, "hint=" + hint.digit + " solution=" + answer[index]);
                        board[index] = hint.digit;
                        applied++;
                    } else {
                        break;
                    }
                }
                System.out.println("  hints filled " + applied + " cells, board now complete=" + Board.complete(board)
                        + " matches solution=" + same(board, answer));
            }
        }

        System.out.println();
        System.out.println("hint techniques seen: " + techniques);
        System.out.println();
        for (Map.Entry<String, String> entry : firstExample.entrySet()) {
            System.out.println("[" + entry.getKey() + "]");
            System.out.println("  " + entry.getValue());
        }
        System.out.println();
        System.out.println(failures == 0 ? "all checks passed" : failures + " checks failed");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static boolean same(int[] a, int[] b) {
        for (int i = 0; i < 81; i++) {
            if (a[i] != b[i]) {
                return false;
            }
        }
        return true;
    }

    private static void check(String what, String where, boolean ok, String detail) {
        if (!ok) {
            failures++;
            System.out.println("FAIL " + what + " (" + where + ") " + detail);
        }
    }
}
