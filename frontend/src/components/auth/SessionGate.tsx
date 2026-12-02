import { useEffect, useState, type ReactNode, type FormEvent } from "react";
import { apiFetch, API_BASE_URL } from "../../services/sessionApi";

export default function SessionGate({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState("owner");
  const [password, setPassword] = useState("");
  const [identity, setIdentity] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    const expired = () => setIdentity(null);
    window.addEventListener("isaac-session-expired", expired);
    void apiFetch(API_BASE_URL + "/api/auth/me", { signal: controller.signal, cache: "no-store" })
      .then(async response => {
        if (response.ok) {
          const user = await response.json() as { username: string };
          if (!controller.signal.aborted) setIdentity(user.username);
        }
      }).catch(() => {
        if (!controller.signal.aborted) setError("Cannot connect to Isaac AI.");
      }).finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => {
      controller.abort();
      window.removeEventListener("isaac-session-expired", expired);
    };
  }, []);

  async function login(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const response = await apiFetch(API_BASE_URL + "/api/auth/login", {
        method: "POST", body: new URLSearchParams({ username, password }),
      });
      if (!response.ok) throw new Error("Sign-in failed.");
      const me = await apiFetch(API_BASE_URL + "/api/auth/me", { cache: "no-store" });
      if (!me.ok) throw new Error("Session could not be established.");
      const user = await me.json() as { username: string };
      setIdentity(user.username);
    } catch (e) { setError(e instanceof Error ? e.message : "Sign-in failed."); }
    finally { setPassword(""); setBusy(false); }
  }

  async function logout() {
    setBusy(true);
    setError("");
    try {
      const response = await apiFetch(API_BASE_URL + "/api/auth/logout", { method: "POST" });
      if (!response.ok && response.status !== 401) throw new Error("Sign-out failed.");
      setIdentity(null);
    } catch { setError("Sign-out failed. Please retry."); }
    finally { setBusy(false); }
  }

  if (loading) return <p>Checking session…</p>;
  if (identity) return <>
    <header><span>Signed in as {identity}</span> <button disabled={busy} onClick={() => void logout()}>Sign out</button></header>
    {error && <p role="alert">{error}</p>}
    {children}
  </>;
  return <main className="login-screen">
    <form onSubmit={login}>
      <h1>Isaac AI</h1>
      <p>Sign in to your private assistant.</p>
      <label>Username <input autoComplete="username" required value={username} onChange={e => setUsername(e.target.value)} /></label>
      <label>Password <input type="password" autoComplete="current-password" required value={password} onChange={e => setPassword(e.target.value)} /></label>
      <button disabled={busy} type="submit">{busy ? "Signing in…" : "Sign in"}</button>
      {error && <p role="alert">{error}</p>}
    </form>
  </main>;
}
