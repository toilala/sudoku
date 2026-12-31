# sudoku

a sudoku you can play in the browser.

    cd web && npm install && npm run build && cd ..
    cd java && javac -d out src/*.java && java -cp out Main 8080 ../web/dist

open http://localhost:8080.

java makes the puzzles: it fills a grid by backtracking, then takes cells away
until the puzzle has exactly one solution. when you ask for a hint it looks for
the simplest deduction that is true right now and tells you which cells it used.

![the board](sudoku-board.png)

the hints never guess. each one names the cells it used, so you can check the
deduction by hand, and when there is nothing to deduce it says so.
