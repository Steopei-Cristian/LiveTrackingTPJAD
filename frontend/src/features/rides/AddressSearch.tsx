import Autocomplete from '@mui/material/Autocomplete'
import TextField from '@mui/material/TextField'
import { useEffect, useState } from 'react'
import type { Place } from '../../contracts/api'
import { searchAddress } from './geocoding'

// Props of AddressSearch.
interface AddressSearchProps {
  /** Label of the text field. */
  label: string
  /** The currently chosen place, shown as the field text; null when nothing is chosen. */
  value: Place | null
  /** Called with the suggestion the user picks. Free text that is not picked is never reported. */
  onSelect: (place: Place) => void
}

/**
 * Address autocomplete backed by `searchAddress` (Mapbox geocoding). Suggestions are requested 250 ms
 * after the user stops typing, once at least 3 characters differ from the chosen place's label;
 * results of superseded requests are discarded.
 *
 * @param props the component props, `label`: label of the text field; `value`: the chosen place, or null; `onSelect`: called when the user picks a suggestion.
 * @returns the autocomplete field.
 */
export function AddressSearch({ label, value, onSelect }: AddressSearchProps) {
  // What the user is typing, remembered with the label it started from so a new `value` from outside resets the text.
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
