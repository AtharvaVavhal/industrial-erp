// Sign-in shared by the browser tests. Credentials come from backend/.env.
import { readFileSync } from 'node:fs'

export const env = Object.fromEntries(readFileSync(new URL('../backend/.env', import.meta.url), 'utf8')
  .split('\n').filter((l) => l.includes('=') && !l.startsWith('#'))
  .map((l) => [l.slice(0, l.indexOf('=')), l.slice(l.indexOf('=') + 1).trim()]))

export async function signIn(page, web, role = 'ADMIN') {
  const username = env[`${role}_USERNAME`]
  const password = env[`${role}_PASSWORD`]
  if (!username || !password) throw new Error(`${role}_USERNAME and ${role}_PASSWORD must be set in backend/.env`)
  await page.goto(web)
  await page.getByLabel('Username').fill(username)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in', exact: true }).click()
  await page.getByRole('navigation', { name: 'Main' }).waitFor()
}
