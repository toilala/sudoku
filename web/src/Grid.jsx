const DIGITS = [1, 2, 3, 4, 5, 6, 7, 8, 9]

export default function Grid({ values, givens, marks, selected, wrong, hinted, onSelect }) {
  const cells = []
  for (let i = 0; i < 81; i++) {
    const row = Math.floor(i / 9)
    const col = i % 9
    const classes = ['cell']
    if (col === 2 || col === 5) classes.push('box-right')
    if (row === 2 || row === 5) classes.push('box-bottom')
    if (i === selected) classes.push('selected')
    if (givens[i] !== 0) classes.push('given')
    if (wrong.has(i)) classes.push('wrong')
    if (hinted.has(i)) classes.push('hinted')

    let content = null
    if (values[i] !== 0) {
      content = <span className="digit">{values[i]}</span>
    } else if (marks[i].length > 0) {
      content = (
        <span className="marks">
          {DIGITS.map((d) => (
            <span key={d}>{marks[i].includes(d) ? d : ''}</span>
          ))}
        </span>
      )
    }

    cells.push(
      <button
        key={i}
        type="button"
        className={classes.join(' ')}
        tabIndex={-1}
        aria-label={'row ' + (row + 1) + ' column ' + (col + 1)}
        onClick={() => onSelect(i)}
      >
        {content}
      </button>
    )
  }
  return (
    <div className="grid" role="grid">
      {cells}
    </div>
  )
}
