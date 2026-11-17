export function beijingDate(timestamp) {
  const date = new Date(timestamp + 8 * 60 * 60 * 1000)
  return { year: date.getUTCFullYear(), month: date.getUTCMonth() + 1, day: date.getUTCDate(), weekday: date.getUTCDay(), hour: date.getUTCHours() }
}

export function monthDays(year, month) {
  const offset = new Date(Date.UTC(year, month - 1, 1)).getUTCDay()
  const count = new Date(Date.UTC(year, month, 0)).getUTCDate()
  return [...Array(offset).fill(null), ...Array.from({ length: count }, (_, i) => i + 1)]
}
