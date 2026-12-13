import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { PointPickerMap } from '../../components/PointPickerMap'
import type { LatLon, Place } from '../../contracts/api'
import { AddressSearch } from './AddressSearch'

interface PlaceFieldProps {
  label: string
  value: Place | null
  onChange: (place: Place) => void
}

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
