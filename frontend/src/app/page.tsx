"use client";

import {
  ArrowDownToLine,
  ArrowRight,
  Check,
  ChevronDown,
  CircleAlert,
  Code2,
  Copy,
  FileCode2,
  FileUp,
  Github,
  LoaderCircle,
  LockKeyhole,
  Play,
  Plus,
  SearchCheck,
  ShieldCheck,
  Sparkles,
  Terminal,
  WandSparkles,
  X,
  Zap,
} from "lucide-react";
import { ChangeEvent, FormEvent, useEffect, useMemo, useRef, useState } from "react";

type Finding = {
  severity: string;
  category: string;
  title: string;
  description: string;
  line: number | null;
  suggestion: string;
  code: string;
};

type Review = {
  summary: string;
  findings: Finding[];
  model: string;
  reviewedAt: string;
};

type ApiStatus = "connecting" | "ready" | "missing-key" | "offline";
type SessionStatus = "checking" | "required" | "authenticated" | "unconfigured" | "offline";

const API_URL = process.env.NEXT_PUBLIC_API_URL
  ?? (process.env.NODE_ENV === "development" ? "http://localhost:9090" : "");
const DEFAULT_MODEL = "openai/gpt-oss-120b";
const MAX_SOURCE_LENGTH = 40000;
const INITIAL_SOURCE = `import java.util.Arrays;
import java.util.List;

public class UserService {
    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public User findUser(String id) {
        User user = repository.findById(id);
        if (user == null) {
            throw new RuntimeException("User not found: " + id);
        }
        return user;
    }

    public List<User> findActiveUsers() {
        List<User> users = repository.findAll();
        return users.stream()
            .filter(user -> user.getStatus().equals("ACTIVE"))
            .toList();
    }
}`;

const FOCUS_OPTIONS = [
  { value: "balanced review", label: "Balanced" },
  { value: "prioritize security vulnerabilities and unsafe input handling", label: "Security" },
  { value: "prioritize performance bottlenecks and resource usage", label: "Performance" },
  { value: "prioritize correctness, edge cases, and maintainability", label: "Correctness" },
];
const LANGUAGES = ["Auto-detect", "Java", "TypeScript", "JavaScript", "Python", "Go", "Rust", "C#", "C++", "SQL"];
const SEVERITY_ORDER = ["critical", "high", "medium", "low", "info"];

function severityName(value: string) {
  return value?.toLowerCase() || "info";
}

function errorText(value: unknown) {
  return value instanceof Error ? value.message : "Something went wrong. Please try again.";
}

export default function Home() {
  const [source, setSource] = useState(INITIAL_SOURCE);
  const [language, setLanguage] = useState("Java");
  const [focus, setFocus] = useState(FOCUS_OPTIONS[0].value);
  const [review, setReview] = useState<Review | null>(null);
  const [activeFilter, setActiveFilter] = useState("all");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [apiStatus, setApiStatus] = useState<ApiStatus>("connecting");
  const [sessionStatus, setSessionStatus] = useState<SessionStatus>("checking");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState("");
  const [authLoading, setAuthLoading] = useState(false);
  const [modelName, setModelName] = useState(DEFAULT_MODEL);
  const [setupDismissed, setSetupDismissed] = useState(false);
  const [copied, setCopied] = useState(false);
  const [fileName, setFileName] = useState("UserService.java");
  const fileInput = useRef<HTMLInputElement>(null);
  const lineNumbers = useRef<HTMLDivElement>(null);

  useEffect(() => {
    fetch(`${API_URL}/api/health`)
      .then((response) => {
        if (!response.ok) throw new Error("The review API is unavailable.");
        return response.json();
      })
      .then(async (data: { groqConfigured?: boolean; model?: string; accessControlConfigured?: boolean }) => {
        setApiStatus(data.groqConfigured ? "ready" : "missing-key");
        setModelName(data.model || DEFAULT_MODEL);
        if (!data.accessControlConfigured) {
          setSessionStatus("unconfigured");
          return;
        }
        const sessionResponse = await fetch(`${API_URL}/api/auth/session`, { credentials: "include" });
        if (!sessionResponse.ok) throw new Error("Could not verify your session.");
        const session = await sessionResponse.json() as { authenticated?: boolean };
        setSessionStatus(session.authenticated ? "authenticated" : "required");
      })
      .catch(() => {
        setApiStatus("offline");
        setSessionStatus("offline");
      });
  }, []);

  useEffect(() => {
    const handleShortcut = (event: KeyboardEvent) => {
      if (sessionStatus === "authenticated" && (event.metaKey || event.ctrlKey) && event.key === "Enter") {
        event.preventDefault();
        void runReview();
      }
    };
    window.addEventListener("keydown", handleShortcut);
    return () => window.removeEventListener("keydown", handleShortcut);
  }, [source, loading, language, focus, sessionStatus]);

  const findings = review?.findings ?? [];
  const filteredFindings = useMemo(
    () => activeFilter === "all" ? findings : findings.filter((item) => severityName(item.severity) === activeFilter),
    [activeFilter, findings],
  );
  const counts = useMemo(
    () => Object.fromEntries(SEVERITY_ORDER.map((severity) => [
      severity,
      findings.filter((item) => severityName(item.severity) === severity).length,
    ])) as Record<string, number>,
    [findings],
  );
  const lines = source.split("\n").length;
  const modelLabel = modelName.split("/").pop()?.replaceAll("-", " ").toUpperCase() ?? "GROQ MODEL";

  async function signIn(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAuthLoading(true);
    setAuthError("");
    try {
      const response = await fetch(`${API_URL}/api/auth/login`, {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ password }),
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error ?? "Could not sign in.");
      setPassword("");
      setError("");
      setSessionStatus("authenticated");
    } catch (cause) {
      setAuthError(errorText(cause));
    } finally {
      setAuthLoading(false);
    }
  }

  async function signOut() {
    try {
      const response = await fetch(`${API_URL}/api/auth/logout`, { method: "POST", credentials: "include" });
      if (!response.ok) throw new Error("Could not sign out. Please try again.");
      setSessionStatus("required");
      setReview(null);
    } catch (cause) {
      setError(errorText(cause));
    }
  }

  async function runReview() {
    if (!source.trim()) {
      setError("Add some code before starting a review.");
      return;
    }
    if (source.length > MAX_SOURCE_LENGTH) {
      setError("Your code is over the 40,000 character limit. Split it into smaller sections.");
      return;
    }
    setLoading(true);
    setError("");
    setActiveFilter("all");
    try {
      const response = await fetch(`${API_URL}/api/reviews`, {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code: source, language, focus }),
      });
      const data = await response.json();
      if (response.status === 401) {
        setSessionStatus("required");
        throw new Error("Your session expired. Sign in again.");
      }
      if (!response.ok) throw new Error(data.error ?? "The review could not be completed.");
      setReview(data as Review);
    } catch (cause) {
      setError(errorText(cause));
    } finally {
      setLoading(false);
    }
  }

  async function loadFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) return;
    if (file.size > 200000) {
      setError("That file is over 200 KB. Choose a smaller file or paste a focused section.");
      event.target.value = "";
      return;
    }
    try {
      const text = await file.text();
      if (text.length > MAX_SOURCE_LENGTH) {
        setError("That file is over the 40,000 character review limit.");
        return;
      }
      setSource(text);
      setFileName(file.name);
      const extension = file.name.split(".").pop()?.toLowerCase();
      const detected: Record<string, string> = {
        java: "Java", ts: "TypeScript", tsx: "TypeScript", js: "JavaScript", jsx: "JavaScript",
        py: "Python", go: "Go", rs: "Rust", cs: "C#", cpp: "C++", sql: "SQL",
      };
      setLanguage(detected[extension ?? ""] ?? "Auto-detect");
      setReview(null);
      setError("");
    } catch {
      setError("This file could not be read as text.");
    }
    event.target.value = "";
  }

  async function copyReview() {
    if (!review) return;
    try {
      await navigator.clipboard.writeText(JSON.stringify(review, null, 2));
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setError("Clipboard access is unavailable in this browser.");
    }
  }

  function downloadReview() {
    if (!review) return;
    const blob = new Blob([JSON.stringify(review, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `${fileName.replace(/\.[^.]+$/, "")}-review.json`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  function resetWorkspace() {
    setSource("");
    setFileName("Untitled.java");
    setReview(null);
    setError("");
    setLanguage("Auto-detect");
  }

  if (sessionStatus !== "authenticated") {
    return (
      <main className="login-shell">
        <section className="login-card">
          <a className="brand login-brand" href="#" aria-label="Reviewly home">
            <span className="brand-mark"><Code2 size={20} strokeWidth={2.5} /></span>
            <span>reviewly<span className="brand-period">.</span></span>
          </a>
          <div className="login-lock"><LockKeyhole size={21} /></div>
          {sessionStatus === "checking" && <><h1>Checking your session</h1><p>Connecting to your private review workspace…</p><LoaderCircle className="spin login-spinner" size={19} /></>}
          {sessionStatus === "offline" && <><h1>Can’t reach the review app</h1><p>Check that the backend is running, then refresh this page.</p></>}
          {sessionStatus === "unconfigured" && <><h1>Access password not configured</h1><p>Set <code>APP_ACCESS_PASSWORD</code> to a unique password with at least 16 characters in the server environment, then restart the app.</p></>}
          {sessionStatus === "required" && (
            <>
              <h1>Your private code review space</h1>
              <p>Enter the shared password to continue. Your password is never saved in this browser.</p>
              <form className="login-form" onSubmit={signIn}>
                <label htmlFor="access-password">Workspace password</label>
                <input id="access-password" type="password" autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} required autoFocus />
                {authError && <p role="alert" className="login-error">{authError}</p>}
                <button className="run-button login-submit" type="submit" disabled={authLoading || !password}>
                  {authLoading ? <><LoaderCircle size={16} className="spin" /> Signing in</> : <>Unlock workspace <ArrowRight size={15} /></>}
                </button>
              </form>
            </>
          )}
          <div className="login-footer"><LockKeyhole size={12} /> Private workspace · Sessions expire after 12 hours</div>
        </section>
      </main>
    );
  }

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" aria-label="Reviewly home">
          <span className="brand-mark"><Code2 size={20} strokeWidth={2.5} /></span>
          <span>reviewly<span className="brand-period">.</span></span>
        </a>
        <div className="workspace-switcher">
          <div className="workspace-avatar">N</div>
          <div className="workspace-copy"><strong>Private workspace</strong><span>No project storage on server</span></div>
          <ChevronDown size={15} />
        </div>
        <div className="sidebar-section-label">WORKSPACE</div>
        <button className="nav-item active"><SearchCheck size={17} /> Code review <span className="nav-count">⌘1</span></button>
        <button className="nav-item muted" onClick={resetWorkspace}><Plus size={17} /> New review</button>
        <div className="sidebar-section-label recent-label">YOUR TOOLS</div>
        <button className="nav-item muted" onClick={() => setFocus(FOCUS_OPTIONS[1].value)}><ShieldCheck size={17} /> Security pass</button>
        <button className="nav-item muted" onClick={() => setFocus(FOCUS_OPTIONS[2].value)}><Zap size={17} /> Performance pass</button>
        <div className="sidebar-bottom">
          <div className="upgrade-card">
            <div className="upgrade-icon"><Sparkles size={16} /></div>
            <strong>Thoughtful reviews,<br />without the busywork.</strong>
            <p>Find the issues that matter. Get back to building.</p>
            <div className="upgrade-foot"><span>Powered by Groq</span><ArrowRight size={14} /></div>
          </div>
          <div className="profile-button">
            <span className="profile-avatar">NJ</span>
            <span className="profile-name"><strong>Workspace owner</strong><small>Single-user workspace</small></span>
            <button className="logout-button" onClick={signOut}>Sign out</button>
          </div>
        </div>
      </aside>

      <section className="main-column">
        <header className="topbar">
          <div className="breadcrumbs"><span>Workspace</span><span className="crumb-slash">/</span><strong>Code review</strong></div>
          <div className="topbar-actions">
            <span className={`connection-pill ${apiStatus === "missing-key" || apiStatus === "offline" ? "offline" : ""}`}>
              <i /> {apiStatus === "connecting" ? "Connecting" : apiStatus === "ready" ? "Groq connected" : apiStatus === "offline" ? "API offline" : "Setup needed"}
            </span>
            <a className="icon-button" href="https://github.com/nitin1053/Code-reviewer" aria-label="GitHub repository" title="GitHub repository" target="_blank" rel="noreferrer"><Github size={17} /></a>
            <button className="help-button" onClick={() => setSetupDismissed(false)} aria-label="Show setup help" title="Show setup help">?</button>
          </div>
        </header>

        <div className="content-area">
          <div className="page-heading">
            <div>
              <div className="eyebrow"><span className="eyebrow-line" /> YOUR REVIEW WORKSPACE</div>
              <h1>Make every line <span>better.</span></h1>
              <p>Thoughtful code reviews, powered by AI. Paste a snippet or open a file to begin.</p>
            </div>
            <div className="heading-badge"><WandSparkles size={15} /> Built for better code</div>
          </div>

          {apiStatus !== "ready" && apiStatus !== "connecting" && !setupDismissed && (
            <div className="setup-notice">
              <span className="notice-icon"><LockKeyhole size={16} /></span>
              <div>
                <strong>{apiStatus === "offline" ? "The review API is unavailable" : "Connect your Groq API key to start reviewing"}</strong>
                <p>{apiStatus === "offline" ? <>Start the Java backend at <code>{API_URL}</code>, then refresh this page.</> : <>Set <code>GROQ_API_KEY</code> in the backend environment, then restart the Java server. Your key stays on the server.</>}</p>
              </div>
              <button onClick={() => setSetupDismissed(true)} aria-label="Dismiss setup message"><X size={16} /></button>
            </div>
          )}

          <div className="workspace-grid">
            <section className="editor-panel panel">
              <div className="panel-heading editor-heading">
                <div className="panel-title"><span className="title-icon code-icon"><Terminal size={16} /></span><div><h2>Code to review</h2><p>Editor snippets aren’t saved by Reviewly.</p></div></div>
                <button className="subtle-icon" title="Clear code" aria-label="Clear code" onClick={resetWorkspace}><X size={16} /></button>
              </div>
              <div className="editor-toolbar">
                <div className="file-tab"><FileCode2 size={14} /><span>{fileName}</span><button aria-label="Close file" onClick={resetWorkspace}><X size={13} /></button></div>
                <div className="editor-tools">
                  <input ref={fileInput} className="visually-hidden" type="file" accept=".java,.js,.jsx,.ts,.tsx,.py,.go,.rs,.cs,.cpp,.c,.h,.html,.css,.sql,.json,.yaml,.yml,.md,.txt" onChange={loadFile} />
                  <button className="tool-button" onClick={() => fileInput.current?.click()}><FileUp size={14} /> Open file</button>
                  <span className="tool-divider" />
                  <label className="select-wrap"><span className="visually-hidden">Language</span><select value={language} onChange={(event) => setLanguage(event.target.value)}>{LANGUAGES.map((item) => <option key={item}>{item}</option>)}</select><ChevronDown size={13} /></label>
                </div>
              </div>
              <div className="code-editor">
                <div ref={lineNumbers} className="line-numbers" aria-hidden="true">{Array.from({ length: Math.max(lines, 1) }, (_, index) => <span key={index}>{index + 1}</span>)}</div>
                <textarea
                  aria-label="Source code to review"
                  spellCheck={false}
                  autoCapitalize="off"
                  autoComplete="off"
                  autoCorrect="off"
                  placeholder="Paste or type your code here..."
                  value={source}
                  onChange={(event) => { setSource(event.target.value); setReview(null); }}
                  onScroll={(event) => { if (lineNumbers.current) lineNumbers.current.scrollTop = event.currentTarget.scrollTop; }}
                />
              </div>
              <div className="editor-footer"><span><span className="green-dot" /> Ready for review</span><span>{lines} lines <i /> {source.length.toLocaleString()} / 40,000 chars</span></div>
              <div className="review-options">
                <div className="focus-control">
                  <span className="option-label">REVIEW FOCUS</span>
                  <label className="select-wrap focus-select"><select value={focus} onChange={(event) => setFocus(event.target.value)} aria-label="Review focus">{FOCUS_OPTIONS.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}</select><ChevronDown size={14} /></label>
                </div>
                <div className="review-action">
                  <span className="model-note"><Sparkles size={13} /> {modelLabel} · Groq</span>
                  <button className="run-button" onClick={runReview} disabled={loading || !source.trim()}>
                    {loading ? <><LoaderCircle size={16} className="spin" /> Reviewing</> : <><Play size={15} fill="currentColor" /> Review code <span className="button-shortcut">⌘ ↵</span></>}
                  </button>
                </div>
              </div>
              {error && <div role="alert" className="error-message"><CircleAlert size={16} />{error}</div>}
            </section>

            <section className="results-panel panel">
              <div className="panel-heading results-heading">
                <div className="panel-title"><span className="title-icon result-icon"><Sparkles size={16} /></span><div><h2>Review results</h2><p>{review ? `Completed ${new Date(review.reviewedAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}` : "Your insights will appear here"}</p></div></div>
                {review && <div className="result-actions"><button className="subtle-icon" aria-label="Copy review JSON" title="Copy review JSON" onClick={copyReview}>{copied ? <Check size={15} /> : <Copy size={15} />}</button><button className="subtle-icon" aria-label="Download review JSON" title="Download review JSON" onClick={downloadReview}><ArrowDownToLine size={16} /></button></div>}
              </div>

              {!review && !loading && (
                <div className="empty-state">
                  <div className="empty-art"><div className="empty-orbit orbit-one" /><div className="empty-orbit orbit-two" /><div className="empty-code"><Code2 size={30} /></div><span className="sparkle sparkle-a">✳</span><span className="sparkle sparkle-b">✳</span><span className="sparkle sparkle-c">✦</span></div>
                  <h3>A fresh set of eyes.<br /><span>On every line.</span></h3>
                  <p>Run a review to uncover bugs, security gaps, and easy wins—with suggestions you can actually use.</p>
                  <div className="empty-points"><span><Check size={13} /> Actionable findings</span><span><Check size={13} /> Clear explanations</span></div>
                  <button className="try-example" onClick={() => { setSource(INITIAL_SOURCE); setFileName("UserService.java"); setLanguage("Java"); }}><Sparkles size={14} /> Try the sample code <ArrowRight size={14} /></button>
                </div>
              )}
              {loading && <div className="loading-state"><div className="loading-orb"><Sparkles size={24} /></div><h3>Reading between the lines</h3><p>Checking for bugs, security gaps, and ways to make this code even better.</p><div className="loading-track"><span /></div><small>Usually takes a few seconds</small></div>}
              {review && !loading && (
                <div className="review-content">
                  <div className="review-summary"><div className="summary-topline"><span className="summary-label">REVIEW SUMMARY</span><span className="model-tag"><Sparkles size={11} /> {review.model}</span></div><p>{review.summary}</p></div>
                  <div className="finding-overview">
                    <div className="finding-total"><strong>{findings.length}</strong><span>{findings.length === 1 ? "finding" : "findings"}</span></div>
                    <div className="severity-stats">{SEVERITY_ORDER.filter((severity) => counts[severity]).map((severity) => <span className={`severity-count ${severity}`} key={severity}><i />{counts[severity]} {severity}</span>)}</div>
                  </div>
                  <div className="findings-toolbar"><strong>Findings <span>{filteredFindings.length}</span></strong><label className="select-wrap filter-select"><select value={activeFilter} onChange={(event) => setActiveFilter(event.target.value)} aria-label="Filter findings"><option value="all">All severity</option>{SEVERITY_ORDER.map((severity) => <option key={severity} value={severity}>{severity[0].toUpperCase() + severity.slice(1)}</option>)}</select><ChevronDown size={13} /></label></div>
                  <div className="finding-list">
                    {filteredFindings.map((item, index) => (
                      <article className={`finding-card ${severityName(item.severity)}`} key={`${item.title}-${index}`}>
                        <div className="finding-card-top"><span className={`severity-pill ${severityName(item.severity)}`}><i />{severityName(item.severity)}</span><span className="category-label">{item.category}</span>{item.line && <span className="line-pill">Line {item.line}</span>}</div>
                        <h3>{item.title}</h3>
                        <p>{item.description}</p>
                        {item.suggestion && <div className="suggestion"><span className="suggestion-label"><WandSparkles size={12} /> SUGGESTION</span><p>{item.suggestion}</p>{item.code && <pre><code>{item.code}</code></pre>}</div>}
                      </article>
                    ))}
                    {filteredFindings.length === 0 && <div className="no-findings"><ShieldCheck size={22} /><strong>{findings.length ? "No findings at this severity" : "Looking good!"}</strong><span>{findings.length ? "Try another filter to see more results." : "No actionable issues were found in this snippet."}</span></div>}
                  </div>
                </div>
              )}
            </section>
          </div>
          <footer className="page-footer"><span><LockKeyhole size={12} /> Your code is sent securely to Groq for analysis and isn’t stored by Reviewly.</span><span>Made for people who care about quality <span className="footer-heart">✳</span></span></footer>
        </div>
      </section>
    </main>
  );
}
