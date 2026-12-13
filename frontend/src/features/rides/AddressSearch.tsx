import Autocomplete from '@mui/material/Autocomplete'
import TextField from '@mui/material/TextField'
import { useEffect, useState } from 'react'
import type { Place } from '../../contracts/api'
import { searchAddress } from './geocoding'

interface AddressSearchProps {
  label: string
  value: Place | null
  onSelect: (place: Place) => void
}

export function AddressSearch({ label, value, onSelect }: AddressSearchProps) {
  const [draft, setDraft] = useState<{ baseLabel: string; text: string } | null>(null)
  const [options, setOptions] = useState<Place[]>([])

  const valueLabel = value?.label ?? ''
  const inputValue = draft && draft.baseLabel === valueLabel ? draft.text : valueLabel
  const trimmed = inputValue.trim()
  const shouldSearch = trimmed.length >= 3 && trimmed !== valueLabel

  useEffect(() => {
    if (!shouldSearch) return
    let active = true
    const timer = window.setTimeout(() => {
      searchAddress(trimmed)
        .then((results) => {
          if (active) setOptions(results)
        })
        .catch(() => {
          if (active) setOptions([])
        })
    }, 250)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [shouldSearch, trimmed])

  return (
    <Autocomplete<Place, false, false, true>
      freeSolo
      options={shouldSearch ? options : []}
      filterOptions={(x) => x}
      getOptionLabel={(option) => (typeof option === 'string' ? option : option.label)}
      value={value}
      inputValue={inputValue}
      onInputChange={(_event, newValue, reason) => {
        if (reason === 'input') setDraft({ baseLabel: valueLabel, text: newValue })
        else if (reason === 'clear') setDraft({ baseLabel: valueLabel, text: '' })
      }}
      onChange={(_event, newValue) => {
        if (newValue && typeof newValue !== 'string') {
          setDraft(null)
          onSelect(newValue)
        }
      }}
      renderInput={(params) => <TextField {...params} label={label} size="small" />}
    />
  )
}
