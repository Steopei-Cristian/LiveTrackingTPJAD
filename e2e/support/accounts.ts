import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

export interface Account {
  email: string
  password: string
}

interface SeedUser {
  email: string
  password: string
}

const SEED_FILE = fileURLToPath(
  new URL('../../contracts/src/main/resources/seed/users.json', import.meta.url),
)

const seed = JSON.parse(readFileSync(SEED_FILE, 'utf-8')) as SeedUser[]

/** Looks up a seeded user, so credentials live only in the seed file and never in the tests. */
function seedAccount(email: string): Account {
  const user = seed.find((u) => u.email === email)
  if (!user) throw new Error(`Seed user ${email} not found in ${SEED_FILE}`)
  return { email: user.email, password: user.password }
}

/** The seeded accounts the suite signs in with. */
export const accounts = {
  dispatcher: seedAccount('dispatcher@livetracking.test'),
  driver1: seedAccount('driver1@livetracking.test'),
  driver3: seedAccount('driver3@livetracking.test'),
}
