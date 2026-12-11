import { describe, expect, it } from 'vitest'
import {
  getCustomRange,
  getPresetRange,
  isValidRange,
  parseISODate,
  toISODate,
  todayISO,
} from './dateRanges.js'

// Local date: no timezone surprises in the assertions.
const NOW = new Date(2026, 0, 15, 10, 30, 0)

describe('toISODate / todayISO', () => {
  it('uses local date parts, not UTC', () => {
    expect(toISODate(new Date(2026, 0, 5, 0, 30))).toBe('2026-01-05')
    expect(todayISO(NOW)).toBe('2026-01-15')
  })

  it('parses ISO dates as local midnight', () => {
    const date = parseISODate('2026-01-15')
    expect(date.getFullYear()).toBe(2026)
    expect(date.getMonth()).toBe(0)
    expect(date.getDate()).toBe(15)
    expect(date.getHours()).toBe(0)
  })
})

describe('getPresetRange', () => {
  it("returns today for Aujourd'hui", () => {
    expect(getPresetRange('today', NOW)).toEqual({
      start: '2026-01-15',
      end: '2026-01-15',
    })
  })

  it('returns yesterday for Hier', () => {
    expect(getPresetRange('yesterday', NOW)).toEqual({
      start: '2026-01-14',
      end: '2026-01-14',
    })
  })

  it('excludes today from the last 7 days', () => {
    expect(getPresetRange('last7', NOW)).toEqual({
      start: '2026-01-08',
      end: '2026-01-14',
    })
  })

  it('excludes today from the last 28 days', () => {
    expect(getPresetRange('last28', NOW)).toEqual({
      start: '2025-12-18',
      end: '2026-01-14',
    })
  })

  it('handles a month boundary', () => {
    const firstOfMarch = new Date(2026, 2, 1, 8, 0, 0)
    expect(getPresetRange('last7', firstOfMarch)).toEqual({
      start: '2026-02-22',
      end: '2026-02-28',
    })
  })

  it('handles a leap year', () => {
    const firstOfMarch = new Date(2024, 2, 1, 8, 0, 0)
    expect(getPresetRange('last7', firstOfMarch)).toEqual({
      start: '2024-02-23',
      end: '2024-02-29',
    })
  })
})

describe('custom range validation', () => {
  it('accepts an equal or ordered range', () => {
    expect(isValidRange('2026-01-01', '2026-01-01')).toBe(true)
    expect(getCustomRange('2026-01-01', '2026-01-31')).toEqual({
      start: '2026-01-01',
      end: '2026-01-31',
    })
  })

  it('rejects an inverted or incomplete range', () => {
    expect(isValidRange('2026-01-31', '2026-01-01')).toBe(false)
    expect(getCustomRange('2026-01-31', '2026-01-01')).toBeNull()
    expect(getCustomRange('', '2026-01-01')).toBeNull()
  })
})
