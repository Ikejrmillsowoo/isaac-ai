export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export async function apiFetch(url: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  const method = (init.method ?? "GET").toUpperCase();
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const response = await fetch(API_BASE_URL + "/api/auth/csrf", {
      credentials: "include", cache: "no-store", signal: init.signal,
    });
    if (!response.ok) throw new Error("Unable to initialize secure request.");
    const csrf = await response.json() as { token: string; headerName: string };
    headers.set(csrf.headerName, csrf.token);
  }
  const response = await fetch(url, { ...init, headers, credentials: "include" });
  if (response.status === 401 && !url.endsWith("/api/auth/login")) {
    window.dispatchEvent(new Event("isaac-session-expired"));
  }
  return response;
}
