# sudoku

a sudoku you can play in the browser. java makes the puzzles, solves them and
gives hints. react draws the board.

![the board](sudoku-board.png)

## run it

the java half, from the repo root:

    cd java
    javac -d out src/*.java
    java -cp out Main 8080 ../web/dist

open http://localhost:8080 and it serves the page as well as the api. if 8080 is
taken it prints the port it moved to and serves there.

build the page first, once:

    cd web
    npm install
    npm run build

if you want to work on the page instead of the build, leave the java server
running and start vite in another terminal:

    cd web
    npm run dev

vite runs on http://localhost:5173 and proxies /puzzle, /solve and /hint to the
java server on 8080. if the java side moved to another port, start vite with
SUDOKU_API=http://localhost:8081 npm run dev.

## endpoints

| method | path | body | returns |
| --- | --- | --- | --- |
| GET | /puzzle?difficulty=easy\|medium\|hard | - | the puzzle as 9 rows of 9, plus how many cells are given |
| POST | /solve | `{"grid": [[...], ...]}` | the solved grid, 422 if it has no solution |
| POST | /hint | `{"grid": [[...], ...]}` | the cell, the digit and a sentence saying why |

grid is 9 rows of 9 numbers, 0 for an empty cell. a flat array of 81 numbers
works too. a grid that is the wrong size, has a digit outside 0-9 or repeats a
digit in a row, column or box gets a 400 with the reason in the body. CORS is
open and OPTIONS is answered, so the page can be served from anywhere.

    curl 'http://localhost:8080/puzzle?difficulty=hard'
    curl -X POST http://localhost:8080/hint -H 'Content-Type: application/json' \
      -d '{"grid":[[0,0,3,9,0,0,8,0,0], ...]}'

## how the puzzles are made

fill an empty grid by backtracking, shuffling the digits for each cell, so every
grid comes out different. then take cells away in random order and keep a cell
empty only if the puzzle still has exactly one solution. uniqueness is checked by
counting solutions and stopping at two, so a puzzle that could be finished two
ways is thrown out before you see it. difficulty is just how many cells were
removed: easy 40, medium 48, hard 54. that is a crude measure and the readme
should say so: fewer givens is not the same as harder for a person, a puzzle with
one obvious path can have fewer givens than a nasty one.

## how the hints reason

there is no model anywhere in this. the hint engine works out the candidates for
every empty cell and then looks for the simplest deduction that is true right
now:

- naked single: a cell with only one candidate left.
- hidden single: a digit that fits only one cell in a row, in a column, or in a box.
- naked pair: two cells in a unit with the same two candidates, so those two
  digits come out of the rest of the unit. if that leaves a cell with one
  candidate, the hint says so and gives you that cell.

every hint names the cells it used, so you can check it by hand instead of
trusting it:

    r4c3 can only be 1: every other digit is already placed in its row, column
    or box (2 at r4c5, 3 at r4c9, 4 at r1c3, 5 at r5c3)

    in row 1, 7 has only one place left: r1c3. the rest of the row is blocked:
    r1c1 by the 7 at r8c1, r1c5 by the 7 at r3c6, r1c7 by the 7 at r2c8

that is the difference from a model: a hint is a deduction you can verify, and
the program can always say why. when none of the three deductions exists the api
says so instead of guessing, and that does happen on hard puzzles.

## files

    java/src/Board.java        the grid, rows, columns, boxes, and what makes one invalid
    java/src/Solver.java       backtracking solve, and counting solutions up to a limit
    java/src/Generator.java    a full grid, then cells dug out while the solution stays unique
    java/src/Hints.java        the three deductions, with the sentence that explains them
    java/src/ApiServer.java    routes, json, cors, and serving the built page
    java/src/Json.java         a small json reader and writer, no dependencies
    java/src/Main.java         starts the server
    java/test/SelfTest.java    generates, solves, checks uniqueness, walks the hints
    web/src/App.jsx            the page: state, keyboard, hints, checking the finished grid
    web/src/Grid.jsx           the 9x9 board
    web/src/style.css          the styling

## tests

    cd java
    javac -d out src/*.java test/SelfTest.java
    java -cp out SelfTest

it makes three puzzles at each difficulty, checks every one has exactly one
solution, solves them back to a full grid, then walks a puzzle with the hint
engine and checks each hinted digit against the real solution.
