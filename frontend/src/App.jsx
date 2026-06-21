import { useState, useEffect, useRef } from 'react'
import { login, getEvents } from './api'

const EVENT_COLORS = { appeared: 'var(--amber)', lingering: 'var(--danger)', left: 'var(--muted)' }

export default function App() {
  const [authed, setAuthed] = useState(false)
  const [error, setError] = useState('')
  const [events, setEvents] = useState([])
  const userRef = useRef(), passRef = useRef()

  async function handleLogin(e) {
    e.preventDefault()
    setError('')
    try {
      await login(userRef.current.value, passRef.current.value)
      setAuthed(true)
    } catch {
      setError('LOGIN FAILED')
    }
  }

  useEffect(() => {
    if (!authed) return
    const poll = async () => {
      try { setEvents(await getEvents()) } catch {}
    }
    poll()
    const interval = setInterval(poll, 3000)
    return () => clearInterval(interval)
  }, [authed])

  if (!authed) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <div className="scanline" />
        <form onSubmit={handleLogin} style={{ border: '1px solid var(--border)', background: 'var(--surface)', padding: 32, width: 320 }}>
          <div style={{ color: 'var(--amber)', fontSize: 13, letterSpacing: 2, marginBottom: 20 }}>
            ▣ CAMERA WATCHDOG — ACCESS
          </div>
          {error && <div style={{ color: 'var(--danger)', fontSize: 12, marginBottom: 12 }}>{error}</div>}
          <input ref={userRef} placeholder="USERNAME" style={inputStyle} autoFocus />
          <input ref={passRef} type="password" placeholder="PASSWORD" style={inputStyle} />
          <button style={btnStyle}>AUTHENTICATE</button>
        </form>
      </div>
    )
  }

  return (
    <div style={{ minHeight: '100vh', padding: 24 }}>
      <div className="scanline" />
      <div style={{ color: 'var(--amber)', fontSize: 14, letterSpacing: 2, marginBottom: 20, borderBottom: '1px solid var(--border)', paddingBottom: 12 }}>
        ▣ LIVE EVENT FEED — {events.length} TOTAL
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
        {events.map(e => (
          <div key={e.id} style={{
            border: '1px solid var(--border)', background: 'var(--surface)', padding: '10px 14px',
            display: 'flex', gap: 16, alignItems: 'center', fontSize: 13
          }}>
            <span style={{ color: EVENT_COLORS[e.eventType] || 'var(--text)', fontWeight: 'bold', width: 90 }}>
              [{e.eventType.toUpperCase()}]
            </span>
            <span style={{ width: 80 }}>{e.objectClass}</span>
            <span style={{ color: 'var(--muted)', width: 80 }}>{e.cameraId}</span>
            <span style={{ color: 'var(--muted)', flex: 1 }}>
              {new Date(e.occurredAt).toLocaleTimeString()}
            </span>
            {e.confidence && <span style={{ color: 'var(--amber-dim)' }}>{(e.confidence * 100).toFixed(0)}%</span>}
            {e.durationSeconds != null && <span style={{ color: 'var(--amber-dim)' }}>{e.durationSeconds}s</span>}
          </div>
        ))}
        {events.length === 0 && <div style={{ color: 'var(--muted)' }}>NO EVENTS RECORDED</div>}
      </div>
    </div>
  )
}

const inputStyle = {
  width: '100%', background: 'var(--surface2)', border: '1px solid var(--border)',
  color: 'var(--text)', padding: 10, marginBottom: 12, fontFamily: 'inherit', fontSize: 13
}
const btnStyle = {
  width: '100%', background: 'var(--amber)', color: '#000', border: 'none',
  padding: 10, fontFamily: 'inherit', fontWeight: 'bold', letterSpacing: 1, cursor: 'pointer'
}