import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { PeriodSelector } from './PeriodSelector'

describe('PeriodSelector', () => {
  it('applies a custom range once both dates are set', async () => {
    const user = userEvent.setup()
    const onChange = vi.fn()
    render(<PeriodSelector value={{ kind: 'LAST_7' }} onChange={onChange} />)

    await user.click(screen.getByRole('button', { name: 'Custom range' }))
    expect(onChange).not.toHaveBeenCalled()

    await user.type(screen.getByRole('group', { name: 'From' }), '01122026')
    expect(onChange).not.toHaveBeenCalled()
    await user.type(screen.getByRole('group', { name: 'To' }), '05122026')

    expect(onChange).toHaveBeenLastCalledWith({ kind: 'CUSTOM', from: '2026-12-01', to: '2026-12-05' })
  })

  it('does not apply a range that ends before it starts', async () => {
    const user = userEvent.setup()
    const onChange = vi.fn()
    render(<PeriodSelector value={{ kind: 'LAST_7' }} onChange={onChange} />)

    await user.click(screen.getByRole('button', { name: 'Custom range' }))
    await user.type(screen.getByRole('group', { name: 'From' }), '10122026')
    await user.type(screen.getByRole('group', { name: 'To' }), '05122026')

    expect(onChange).not.toHaveBeenCalled()
  })
})
