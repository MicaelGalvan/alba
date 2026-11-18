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

const AuthContext = createContext<AuthContextType | null>(null)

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

  // Check for login success params (from backend redirect after Google OAuth)
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const email = params.get('email')
    const name = params.get('name')
    const token = params.get('token')
    if (email && token) {
      localStorage.setItem(TOKEN_KEY, token)
      setUser({ email, name: name || email })
      setIsLoading(false)
      // Clean URL
      window.history.replaceState({}, '', window.location.pathname)
    }
  }, [])

  const login = () => {
    window.location.href = '/login'
  }

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY)
    fetch('/logout', { method: 'POST' })
      .then(() => {
        setUser(null)
        window.location.href = '/'
      })
      .catch(() => {
        window.location.href = '/logout'
      })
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
