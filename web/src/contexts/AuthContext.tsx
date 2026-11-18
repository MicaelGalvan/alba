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

const AuthContext = createContext<AuthContextType | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  // Check if user is already logged in on mount
  useEffect(() => {
    getMe()
      .then(data => {
        setUser({ email: data.email, name: data.name || data.email })
      })
      .catch(() => {
        // Not authenticated
      })
      .finally(() => {
        setIsLoading(false)
      })
  }, [])

  // Check for login success params (from backend redirect after Google OAuth)
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const email = params.get('email')
    const name = params.get('name')
    if (email) {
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
