import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { PointPickerMap } from '../../components/PointPickerMap'
import type { LatLon, Place } from '../../contracts/api'
import { AddressSearch } from './AddressSearch'

// Props of PlaceField.
interface PlaceFieldProps {
  /** Heading of the field, such as "Origin"; the address input is labelled "<label> address". */
  label: string
  /** The chosen place, or null when nothing is chosen. */
  value: Place | null
  /** Called when a place is chosen, either from the address search or by clicking the map. */
  onChange: (place: Place) => void
}

/**
 * Lets the dispatcher choose one end of a ride, either by searching an address or by clicking a point
 * on a small map. A map click produces a place labelled with its coordinates (4 decimals).
 *
 * @param props the component props, `label`: heading of the field; `value`: the chosen place, or null; `onChange`: called with the chosen place.
 * @returns the search box, picker map and a caption with the chosen label.
 */
export function PlaceField({ label, value, onChange }: PlaceFieldProps) {
  const pickPoint = (point: LatLon) => {
    onChange({
      lat: point.lat,
      lon: point.lon,
      label: `${point.lat.toFixed(4)}, ${point.lon.toFixed(4)}`,
    })
  }

  return (
    <Stack spacing={1}>
      <Typography variant="subtitle2">{label}</Typography>
      <AddressSearch label={`${label} address`} value={value} onSelect={onChange} />
      <PointPickerMap
        value={value ? { lat: value.lat, lon: value.lon } : null}
        onChange={pickPoint}
        height={180}
      />
      <Typography variant="caption" color="text.secondary">
        {value ? value.label : 'Search for an address or click the map.'}
      </Typography>
    </Stack>
  )
}
