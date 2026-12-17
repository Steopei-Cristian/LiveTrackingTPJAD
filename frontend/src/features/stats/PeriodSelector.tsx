import Stack from '@mui/material/Stack'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import { DatePicker } from '@mui/x-date-pickers/DatePicker'
import { AdapterDayjs } from '@mui/x-date-pickers/AdapterDayjs'
import { LocalizationProvider } from '@mui/x-date-pickers/LocalizationProvider'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { useState } from 'react'
import { DATE_LOCALE } from '../../lib/dates'
import type { Period, PeriodKind } from './periods'

const DATE_FORMAT = 'YYYY-MM-DD'

interface PeriodSelectorProps {
  value: Period
  onChange: (period: Period) => void
}

/** Last 7 / 30 days, all time, or a custom range. A custom range applies once both dates are valid. */
export function PeriodSelector({ value, onChange }: PeriodSelectorProps) {
  const [customOpen, setCustomOpen] = useState(value.kind === 'CUSTOM')
  const [from, setFrom] = useState<Dayjs | null>(value.from ? dayjs(value.from) : null)
  const [to, setTo] = useState<Dayjs | null>(value.to ? dayjs(value.to) : null)

  const applyCustom = (nextFrom: Dayjs | null, nextTo: Dayjs | null) => {
    if (!nextFrom?.isValid() || !nextTo?.isValid() || nextTo.isBefore(nextFrom, 'day')) return
    onChange({ kind: 'CUSTOM', from: nextFrom.format(DATE_FORMAT), to: nextTo.format(DATE_FORMAT) })
  }

  const choose = (kind: PeriodKind | null) => {
    if (kind === null) return
    if (kind === 'CUSTOM') {
      setCustomOpen(true)
      applyCustom(from, to)
      return
    }
    setCustomOpen(false)
    onChange({ kind })
  }

  return (
    <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 2 }}>
      <ToggleButtonGroup
        exclusive
        size="small"
        color="primary"
        value={customOpen ? 'CUSTOM' : value.kind}
        onChange={(_event, kind: PeriodKind | null) => choose(kind)}
        aria-label="Period"
      >
        <ToggleButton value="LAST_7">Last 7 days</ToggleButton>
        <ToggleButton value="LAST_30">Last 30 days</ToggleButton>
        <ToggleButton value="ALL">All time</ToggleButton>
        <ToggleButton value="CUSTOM">Custom range</ToggleButton>
      </ToggleButtonGroup>
      {customOpen && (
        <LocalizationProvider dateAdapter={AdapterDayjs} adapterLocale={DATE_LOCALE}>
          <DatePicker
            label="From"
            value={from}
            maxDate={to ?? undefined}
            slotProps={{ textField: { size: 'small' } }}
            onChange={(next) => {
              setFrom(next)
              applyCustom(next, to)
            }}
          />
          <DatePicker
            label="To"
            value={to}
            minDate={from ?? undefined}
            slotProps={{ textField: { size: 'small' } }}
            onChange={(next) => {
              setTo(next)
              applyCustom(from, next)
            }}
          />
        </LocalizationProvider>
      )}
    </Stack>
  )
}
