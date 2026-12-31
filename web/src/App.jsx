import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import Grid from './Grid.jsx'

const EMPTY = Array(81).fill(0)
const noMarks = () => Array.from({ length: 81 }, () => [])

function toRows(flat) {
  const rows = []
  for (let r = 0; r < 9; r++) rows.push(flat.slice(r * 9, r * 9 + 9))
  return rows
}

export default function App() {
  const [difficulty, setDifficulty] = useState('medium')
  const [givens, setGivens] = useState(EMPTY)
  const [values, setValues] = useState(EMPTY)
  const [marks, setMarks] = useState(noMarks)
  const [pencil, setPencil] = useState(false)
  const [selected, setSelected] = useState(0)
  const [hint, setHint] = useState(null)
  const [hinted, setHinted] = useState(new Set())
  const [checked, setChecked] = useState(new Set())
  const [status, setStatus] = useState('')
  const [busy, setBusy] = useState(false)
  const lastChecked = useRef('')
  const boardRef = useRef(null)

  const load = useCallback(async (level) => {
    setBusy(true)
    setStatus('making a puzzle')
    try {
      const res = await fetch('/puzzle?difficulty=' + level)
      const data = await res.json()
      if (!res.ok) throw new Error(data.error || 'could not make a puzzle')
      const flat = data.puzzle.flat()
      setGivens(flat)
      setValues(flat.slice())
      setMarks(noMarks())
      setHint(null)
      setHinted(new Set())
      setChecked(new Set())
      lastChecked.current = ''
      const firstEmpty = flat.indexOf(0)
      setSelected(firstEmpty < 0 ? 0 : firstEmpty)
      setStatus(data.givens + ' given, ' + data.difficulty)
    } catch (err) {
      setStatus(err.message)
    } finally {
      setBusy(false)
    }
  }, [])

  useEffect(() => {
    load('medium')
  }, [load])

  useEffect(() => {
    if (boardRef.current) boardRef.current.focus()
  }, [givens])

  const wrong = useMemo(() => {
    const bad = new Set(checked)
    for (let i = 0; i < 81; i++) {
      if (values[i] === 0) continue
      for (let j = 0; j < 81; j++) {
        if (i === j || values[j] !== values[i]) continue
        const ri = Math.floor(i / 9)
        const ci = i % 9
        const rj = Math.floor(j / 9)
        const cj = j % 9
        if (ri === rj || ci === cj || (Math.floor(ri / 3) === Math.floor(rj / 3) && Math.floor(ci / 3) === Math.floor(cj / 3))) {
          bad.add(i)
          bad.add(j)
        }
      }
    }
    return bad
  }, [values, checked])

  useEffect(() => {
    if (values.includes(0) || wrong.size > 0) return
    const key = values.join(',')
    if (lastChecked.current === key) return
    lastChecked.current = key
    let live = true
    fetch('/solve', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ grid: toRows(values) }),
    })
      .then((res) => res.json().then((data) => ({ ok: res.ok, data })))
      .then(({ ok, data }) => {
        if (!live) return
        if (!ok || !data.solved) {
          setStatus('the server says this grid has no solution')
          return
        }
        const answer = data.solved.flat()
        const off = []
        for (let i = 0; i < 81; i++) if (answer[i] !== values[i]) off.push(i)
        if (off.length === 0) {
          setStatus('solved.')
          setHint(null)
          setHinted(new Set())
        } else {
          setChecked(new Set(off))
          setStatus(off.length + ' cells are not right')
        }
      })
      .catch((err) => setStatus(err.message))
    return () => {
      live = false
    }
  }, [values, wrong])

  const typeDigit = (digit, asPencil) => {
    if (givens[selected] !== 0) return
    setChecked(new Set())
    lastChecked.current = ''
    if (asPencil) {
      setMarks((prev) =>
        prev.map((list, i) => {
          if (i !== selected) return list
          return list.includes(digit) ? list.filter((d) => d !== digit) : [...list, digit].sort()
        })
      )
      return
    }
    setValues((prev) => prev.map((v, i) => (i === selected ? (v === digit ? 0 : digit) : v)))
    setMarks((prev) => prev.map((list, i) => (i === selected ? [] : list)))
  }

  const clearCell = () => {
    if (givens[selected] !== 0) return
    setChecked(new Set())
    lastChecked.current = ''
    setValues((prev) => prev.map((v, i) => (i === selected ? 0 : v)))
    setMarks((prev) => prev.map((list, i) => (i === selected ? [] : list)))
  }

  const keepFocus = (fn) => () => {
    fn()
    if (boardRef.current) boardRef.current.focus()
  }

  const askHint = async () => {
    setBusy(true)
    try {
      const res = await fetch('/hint', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ grid: toRows(values) }),
      })
      const data = await res.json()
      if (!res.ok) {
        setStatus(data.error || 'the hint failed')
        return
      }
      setHint(data)
      if (data.found && data.row) {
        const index = (data.row - 1) * 9 + (data.col - 1)
        setSelected(index)
        setHinted(new Set([index]))
      } else if (data.found) {
        setHinted(new Set((data.cells || []).map(([r, c]) => (r - 1) * 9 + (c - 1))))
      } else {
        setHinted(new Set())
      }
    } catch (err) {
      setStatus(err.message)
    } finally {
      setBusy(false)
    }
  }

  const move = (delta, stayInRow) => {
    setSelected((prev) => {
      const row = Math.floor(prev / 9)
      const col = prev % 9
      if (stayInRow) {
        const next = col + delta
        if (next < 0 || next > 8) return prev
        return row * 9 + next
      }
      const next = row + delta
      if (next < 0 || next > 8) return prev
      return next * 9 + col
    })
  }

  const onKeyDown = (event) => {
    const key = event.key
    if (key >= '1' && key <= '9') {
      event.preventDefault()
      typeDigit(Number(key), pencil || event.shiftKey)
      return
    }
    if (key === 'Backspace' || key === 'Delete' || key === '0') {
      event.preventDefault()
      clearCell()
      return
    }
    if (key === 'p' || key === 'P') {
      setPencil((on) => !on)
      return
    }
    if (key === 'h' || key === 'H') {
      askHint()
      return
    }
    if (key === 'ArrowLeft') {
      event.preventDefault()
      move(-1, true)
    } else if (key === 'ArrowRight') {
      event.preventDefault()
      move(1, true)
    } else if (key === 'ArrowUp') {
      event.preventDefault()
      move(-1, false)
    } else if (key === 'ArrowDown') {
      event.preventDefault()
      move(1, false)
    }
  }

  const pickDifficulty = (level) => {
    setDifficulty(level)
    load(level)
  }

  return (
    <main className="page">
      <header className="head">
        <h1>sudoku</h1>
        <p className="lede">click a cell and type. p for pencil marks, h for a hint.</p>
      </header>

      <div className="bar">
        {['easy', 'medium', 'hard'].map((level) => (
          <button
            key={level}
            type="button"
            className={'plain' + (difficulty === level ? ' on' : '')}
            onClick={() => pickDifficulty(level)}
          >
            {level}
          </button>
        ))}
        <span className="gap" />
        <button type="button" className={'plain' + (pencil ? ' on' : '')} onClick={() => setPencil((on) => !on)}>
          pencil
        </button>
        <button type="button" className="plain" onClick={askHint} disabled={busy}>
          hint
        </button>
        <button type="button" className="plain" onClick={() => load(difficulty)} disabled={busy}>
          new puzzle
        </button>
      </div>

      <div className="board" ref={boardRef} tabIndex={0} onKeyDown={onKeyDown} role="application">
        <Grid
          values={values}
          givens={givens}
          marks={marks}
          selected={selected}
          wrong={wrong}
          hinted={hinted}
          onSelect={(index) => {
            setSelected(index)
            if (boardRef.current) boardRef.current.focus()
          }}
        />
      </div>

      <div className="pad">
        {[1, 2, 3, 4, 5, 6, 7, 8, 9].map((digit) => (
          <button key={digit} type="button" className="padkey" onClick={keepFocus(() => typeDigit(digit, pencil))}>
            {digit}
          </button>
        ))}
        <button type="button" className="padkey wide" onClick={keepFocus(clearCell)}>
          erase
        </button>
      </div>

      <p className="status">{status}</p>

      <div className={'hintline' + (hint && hint.found ? ' shown' : '')}>
        {hint && (
          <>
            <span className="tag">{hint.found ? hint.technique : 'no hint'}</span>
            <span>{hint.explanation}</span>
          </>
        )}
      </div>
    </main>
  )
}
