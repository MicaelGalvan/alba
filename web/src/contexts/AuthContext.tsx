import { createContext, useContext, useState, useEffect, ReactNode } from 'react'
import { getMe } from '../services/api'

interface User {
  email: string
  name: string
}

interface AuthContextType {
  user: User | null
  isLoading: boolean
  login: () => void
  logout: () => void
}

const TOKEN_KEY = 'alba_jwt_token'
const CODE_VERIFIER_KEY = 'alba_code_verifier'

// Backend URL - read from environment or fallback
const BACKEND_URL = (import.meta as any).env?.VITE_BACKEND_URL || 'https://alba-gflb.onrender.com'

const GOOGLE_CLIENT_ID = '345342163237-59cmt3u5rt5ku5ficopps26firs2paek.apps.googleusercontent.com'
const REDIRECT_URI = `${window.location.origin}/oauth2/callback`

const AuthContext = createContext<AuthContextType | null>(null)

// PKCE helpers
async function generateCodeVerifier(): Promise<string> {
  const array = new Uint8Array(32)
  crypto.getRandomValues(array)
  return Array.from(array, b => b.toString(16).padStart(2, '0')).join('')
}

async function generateCodeChallenge(codeVerifier: string): Promise<string> {
  const encoder = new TextEncoder()
  const data = encoder.encode(codeVerifier)
  const hash = await crypto.subtle.digest('SHA-256', data)
  return btoa(String.fromCharCode(...new Uint8Array(hash)))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '')
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  // Check if user is already logged in on mount
  useEffect(() => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      getMe()
        .then(data => {
          setUser({ email: data.email, name: data.name || data.email })
        })
        .catch(() => {
          // Token invalid, clear it
          localStorage.removeItem(TOKEN_KEY)
        })
        .finally(() => {
          setIsLoading(false)
        })
    } else {
      setIsLoading(false)
    }
  }, [])

  // Handle OAuth2 callback from Google (PKCE flow)
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const code = params.get('code')
    const codeVerifier = localStorage.getItem(CODE_VERIFIER_KEY)

    if (code && codeVerifier) {
      // Exchange the code for a JWT token via backend API
      localStorage.removeItem(CODE_VERIFIER_KEY)

      fetch(`${BACKEND_URL}/api/auth/google/token`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        body: JSON.stringify({ code, codeVerifier }),
      })
        .then(async res => {
          if (!res.ok) {
            const error = await res.text()
            throw new Error(error)
          }
          return res.json()
        })
        .then(data => {
          localStorage.setItem(TOKEN_KEY, data.token)
          setUser({ email: data.email, name: data.name || data.email })
          setIsLoading(false)
          // Redirect to orders page
          window.history.replaceState({}, '', '/orders')
        })
        .catch(error => {
          console.error('Login failed:', error)
          localStorage.removeItem(TOKEN_KEY)
          setIsLoading(false)
          window.history.replaceState({}, '', '/login?error=true')
        })
      } else if (code) {
        // Code without verifier - something went wrong
        setIsLoading(false)
        window.history.replaceState({}, '', '/login?error=true')
      }
  }, [])

  // Check for legacy login success params (from backend redirect after Google OAuth)
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const email = params.get('email')
    const name = params.get('name')
    const token = params.get('token')
    if (email && token && !params.get('code')) {
      localStorage.setItem(TOKEN_KEY, token)
      setUser({ email, name: name || email })
      setIsLoading(false)
      // Clean URL
      window.history.replaceState({}, '', window.location.pathname)
    }
  }, [])

  const login = async () => {
    // Generate PKCE code verifier and challenge
    const codeVerifier = await generateCodeVerifier()
    const codeChallenge = await generateCodeChallenge(codeVerifier)

    // Store the verifier for later exchange
    localStorage.setItem(CODE_VERIFIER_KEY, codeVerifier)

    // Build Google OAuth2 URL with PKCE
    const authUrl = new URL('https://accounts.google.com/o/oauth2/v2/auth')
    authUrl.searchParams.set('client_id', GOOGLE_CLIENT_ID)
    authUrl.searchParams.set('redirect_uri', REDIRECT_URI)
    authUrl.searchParams.set('response_type', 'code')
    authUrl.searchParams.set('scope', 'openid email profile')
    authUrl.searchParams.set('code_challenge', codeChallenge)
    authUrl.searchParams.set('code_challenge_method', 'S256')
    authUrl.searchParams.set('access_type', 'offline')

    window.location.href = authUrl.toString()
  }

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY)
    setUser(null)
    window.location.href = '/'
  }

  return (
    <AuthContext.Provider value={{ user, isLoading, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
