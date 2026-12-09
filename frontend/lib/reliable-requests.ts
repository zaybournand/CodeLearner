import { api } from "./api";

export interface PendingRequest<T = unknown> {
  key: string;
  path: string;
  method: "post" | "put";
  payload: T;
}

export function readPending<T>(storageKey: string): PendingRequest<T> | null {
  const raw = localStorage.getItem(storageKey);
  if (!raw) return null;
  const value = JSON.parse(raw) as PendingRequest<T>;
  if (!value.key || !value.path || !["post", "put"].includes(value.method)) {
    throw new Error("The saved request could not be read. Do not resend it with a new ID.");
  }
  return value;
}

export function savePending<T>(storageKey: string, path: string, method: "post" | "put", payload: T): PendingRequest<T> {
  const existing = readPending<T>(storageKey);
  if (existing) return existing;
  const request = { key: crypto.randomUUID(), path, method, payload };
  // Persist BEFORE sending. If storage fails, do not submit an untrackable request.
  localStorage.setItem(storageKey, JSON.stringify(request));
  return request;
}

export async function submitPending<T>(storageKey: string, request: PendingRequest): Promise<T> {
  // Reuse this exact key after any uncertain result; never retry with a fresh key.
  const { data } = await api.request<T>({
    url: request.path,
    method: request.method,
    data: request.payload,
    headers: { "Idempotency-Key": request.key },
    timeout: 15000,
  });
  if (readPending(storageKey)?.key === request.key) localStorage.removeItem(storageKey);
  return data;
}
