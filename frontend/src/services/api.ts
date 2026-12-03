import type { AuthUser, LoginResponse, TokenResponse } from "../types";
import { isRecord, userFromPayload } from "../utils/data";

const ACCESS_TOKEN_KEY = "campusresearchx.accessToken";
const REFRESH_TOKEN_KEY = "campusresearchx.refreshToken";
const USER_KEY = "campusresearchx.user";

export const API_BASE_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080/api").replace(/\/+$/, "");

export class ApiError extends Error {
  readonly status: number;
  readonly details?: unknown;

  constructor(message: string, status = 0, details?: unknown) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

export function getAccessToken(): string | null {
  return localStorage.getItem(ACCESS_TOKEN_KEY);
}

export function getRefreshToken(): string | null {
  return localStorage.getItem(REFRESH_TOKEN_KEY);
}

export function setTokens(tokens: TokenResponse | LoginResponse): void {
  localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
  localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
  if ("user" in tokens && tokens.user) {
    setStoredUser(tokens.user);
  }
}

export function clearTokens(): void {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function getStoredUser(): AuthUser | null {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return userFromPayload(JSON.parse(raw));
  } catch {
    return null;
  }
}

export function setStoredUser(user: AuthUser): void {
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

type QueryValue = string | number | boolean | undefined | null;

export interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  retry?: boolean;
}

let refreshPromise: Promise<boolean> | null = null;

async function performRefresh(): Promise<boolean> {
  const refreshToken = getRefreshToken();
  if (!refreshToken) {
    return false;
  }
  try {
    const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken })
    });
    if (!response.ok) {
      return false;
    }
    const data = (await response.json()) as TokenResponse;
    if (!data.accessToken || !data.refreshToken) {
      return false;
    }
    setTokens(data);
    return true;
  } catch {
    return false;
  }
}

async function refreshAccessToken(): Promise<boolean> {
  if (!refreshPromise) {
    refreshPromise = performRefresh().finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

async function parseError(response: Response): Promise<ApiError> {
  const text = await response.text();
  let details: unknown = text;
  if (text) {
    try {
      details = JSON.parse(text);
    } catch {
      details = text;
    }
  }
  let message = response.statusText || "Request failed";
  if (isRecord(details)) {
    const candidate = details.message ?? details.error ?? details.detail ?? details.title;
    if (candidate !== undefined && candidate !== null) {
      message = String(candidate);
    }
  } else if (typeof details === "string" && details.trim()) {
    message = details;
  }
  return new ApiError(message, response.status, details);
}

class ApiClient {
  private async execute<T>(path: string, options: RequestOptions = {}): Promise<T> {
    const { body, retry = true, headers: optionHeaders, ...init } = options;
    const headers = new Headers(optionHeaders);
    if (body !== undefined && !(body instanceof FormData)) {
      headers.set("Content-Type", "application/json");
    }
    const token = getAccessToken();
    if (token) {
      headers.set("Authorization", `Bearer ${token}`);
    }
    let response: Response;
    try {
      response = await fetch(`${API_BASE_URL}${path}`, {
        ...init,
        headers,
        body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body)
      });
    } catch {
      throw new ApiError("Unable to reach the server. Check that the backend is running.", 0);
    }
    if (response.status === 401 && retry && getRefreshToken()) {
      const refreshed = await refreshAccessToken();
      if (refreshed) {
        return this.execute<T>(path, { ...options, retry: false });
      }
      clearTokens();
    }
    if (!response.ok) {
      throw await parseError(response);
    }
    if (response.status === 204) {
      return undefined as T;
    }
    const contentType = response.headers.get("content-type") ?? "";
    if (contentType.includes("application/json")) {
      return (await response.json()) as T;
    }
    return (await response.text()) as T;
  }

  get<T>(path: string, params?: Record<string, QueryValue>): Promise<T> {
    const search = new URLSearchParams();
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== "") {
          search.set(key, String(value));
        }
      });
    }
    const query = search.toString();
    return this.execute<T>(query ? `${path}?${query}` : path, { method: "GET" });
  }

  post<T>(path: string, body?: unknown): Promise<T> {
    return this.execute<T>(path, { method: "POST", body });
  }

  put<T>(path: string, body?: unknown): Promise<T> {
    return this.execute<T>(path, { method: "PUT", body });
  }

  patch<T>(path: string, body?: unknown): Promise<T> {
    return this.execute<T>(path, { method: "PATCH", body });
  }

  delete<T = void>(path: string): Promise<T> {
    return this.execute<T>(path, { method: "DELETE" });
  }

  upload<T>(path: string, formData: FormData): Promise<T> {
    return this.execute<T>(path, { method: "POST", body: formData });
  }

  async download(path: string, fallbackName: string): Promise<void> {
    const request = async (retry: boolean): Promise<Response> => {
      const headers = new Headers();
      const token = getAccessToken();
      if (token) {
        headers.set("Authorization", `Bearer ${token}`);
      }
      const response = await fetch(`${API_BASE_URL}${path}`, { headers });
      if (response.status === 401 && retry && getRefreshToken()) {
        const refreshed = await refreshAccessToken();
        if (refreshed) {
          return request(false);
        }
        clearTokens();
      }
      return response;
    };
    const response = await request(true);
    if (!response.ok) {
      throw await parseError(response);
    }
    const blob = await response.blob();
    const disposition = response.headers.get("content-disposition") ?? "";
    const encodedMatch = disposition.match(/filename\*=UTF-8''([^;]+)/i);
    const plainMatch = disposition.match(/filename="?([^";]+)"?/i);
    let filename = fallbackName;
    if (encodedMatch?.[1]) {
      try {
        filename = decodeURIComponent(encodedMatch[1]);
      } catch {
        filename = encodedMatch[1];
      }
    } else if (plainMatch?.[1]) {
      filename = plainMatch[1];
    }
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  }
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

export function isUnauthorized(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401;
}

export function parseUser(payload: unknown): AuthUser | null {
  return userFromPayload(payload);
}

export const api = new ApiClient();
