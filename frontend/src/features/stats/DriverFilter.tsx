import MenuItem from '@mui/material/MenuItem'
import TextField from '@mui/material/TextField'
import { useDrivers } from '../drivers/driversApi'

// Select value that stands for "no driver filter".
const ALL = ''

// Props of DriverFilter.
interface DriverFilterProps {
  /** The selected driver, or null for the whole fleet. */
  value: { id: string; name: string } | null
  /** Called with the chosen driver, or null when "All drivers" is chosen. */
  onChange: (driver: { id: string; name: string } | null) => void
}

/**
 * Fleet-wide or one driver. Picking another driver switches straight to them. The options come from
 * `useDrivers` (`GET /api/drivers`).
 *
 * @param props the component props, `value`: the selected driver, or null for all drivers; `onChange`: called with the chosen driver or null.
 * @returns the select field.
 */
export function DriverFilter({ value, onChange }: DriverFilterProps) {
  const drivers = useDrivers()
  const options = drivers.data ?? []
  // Keep the current choice selectable while the list loads or if the driver was deleted.
  const known = value && !options.some((driver) => driver.id === value.id) ? [value, ...options] : options

  return (
    <TextField
      select
      size="small"
      label="Driver"
      value={value?.id ?? ALL}
      onChange={(event) => {
        const next = known.find((driver) => driver.id === event.target.value)
        onChange(next ? { id: next.id, name: next.name } : null)
      }}
      slotProps={{ inputLabel: { shrink: true }, select: { displayEmpty: true } }}
      sx={{ minWidth: 220 }}
    >
      <MenuItem value={ALL}>All drivers</MenuItem>
      {known.map((driver) => (
        <MenuItem key={driver.id} value={driver.id}>
          {driver.name}
        </MenuItem>
      ))}
    </TextField>
  )
}
