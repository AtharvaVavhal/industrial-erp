export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Option {
  id: number
  code: string
  name: string
}

export interface Lookup {
  id: number
  name: string
  parentId: number | null
}

export interface PartnerRef extends Option {
  mappingId: number
}

export interface DashboardSummary {
  items: number
  customers: number
  suppliers: number
  customerMappings: number
  supplierMappings: number
  recentItems: { id: number; itemCode: string; itemName: string; systemEntryDate: string }[]
}

/** A master record as the API returns it; the field list lives in masters.ts. */
export type MasterRecord = Record<string, string | number | null> & {
  id: number
  customers?: PartnerRef[]
  suppliers?: PartnerRef[]
}

export class ApiError extends Error {
  fields: Record<string, string>

  constructor(message: string, fields: Record<string, string> = {}) {
    super(message)
    this.fields = fields
  }
}

export async function api<T>(path: string, method = 'GET', body?: unknown, signal?: AbortSignal): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      method,
      signal,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (error) {
    if (signal?.aborted) throw error
    throw new ApiError('Cannot reach the server. Check that the backend is running.')
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new ApiError(
      problem?.detail ?? `Request failed (${response.status}). Check that the backend is running.`,
      problem?.errors,
    )
  }
  return response.status === 204 ? (undefined as T) : response.json()
}
