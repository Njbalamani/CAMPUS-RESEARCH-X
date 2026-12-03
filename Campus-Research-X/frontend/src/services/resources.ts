import type { EntityId, EntityRow, PageData, SelectOption } from "../types";
import { lookupOptions, toList, toPageData } from "../utils/data";
import { api } from "./api";

export interface ListParams {
  page?: number;
  size?: number;
  search?: string;
  filters?: Record<string, string>;
}

export async function listResource<T extends EntityRow>(endpoint: string, params: ListParams = {}): Promise<PageData<T>> {
  const payload = await api.get<unknown>(endpoint, {
    page: params.page ?? 0,
    size: params.size ?? 10,
    search: params.search?.trim() || undefined,
    ...params.filters
  });
  return toPageData<T>(payload);
}

export async function listAll<T>(endpoint: string): Promise<T[]> {
  const payload = await api.get<unknown>(endpoint, { page: 0, size: 500 });
  return toList<T>(payload);
}

export async function loadLookupOptions(
  endpoint: string,
  labelKey: string,
  valueKey = "id"
): Promise<SelectOption[]> {
  const rows = await listAll<EntityRow>(endpoint);
  return lookupOptions(rows, labelKey, valueKey);
}

export function createResource<T>(endpoint: string, payload: Record<string, unknown>): Promise<T> {
  return api.post<T>(endpoint, payload);
}

export function updateResource<T>(endpoint: string, id: EntityId, payload: Record<string, unknown>): Promise<T> {
  return api.put<T>(`${endpoint}/${id}`, payload);
}

export function deleteResource(endpoint: string, id: EntityId): Promise<void> {
  return api.delete<void>(`${endpoint}/${id}`);
}

export function runWorkflow<T = unknown>(path: string, body?: unknown): Promise<T> {
  return api.post<T>(path, body);
}
