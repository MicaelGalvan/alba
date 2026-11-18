import { useAuth } from '../contexts/AuthContext'
import { LogIn } from 'lucide-react'
import { colors } from '../lib/colors'

export default function LoginPage() {
  const { login, isLoading } = useAuth()

  if (isLoading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
      </div>
    )
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-background px-4">
      <div className="max-w-md w-full text-center space-y-8">
        {/* Logo */}
        <div className="flex justify-center">
          <img src="/logo.png" alt="Alba Sin Gluten" className="h-24 w-24" />
        </div>

        {/* Title */}
        <div className="space-y-2">
          <h1 className="text-3xl font-bold text-foreground">Alba Sin Gluten</h1>
          <p className="text-muted-foreground text-lg">
            Iniciá sesión para continuar
          </p>
        </div>

        {/* Login Button */}
        <div className="pt-4">
          <button
            onClick={login}
            className="flex items-center justify-center gap-3 w-full px-6 py-4 rounded-lg text-white font-medium text-lg transition-opacity hover:opacity-90"
            style={{ backgroundColor: colors.primary.DEFAULT }}
          >
            <LogIn className="h-6 w-6" />
            Iniciar sesión con Google
          </button>
        </div>

        {/* Footer */}
        <p className="text-sm text-muted-foreground pt-8">
          Necesitás una cuenta autorizada para acceder a la aplicación.
        </p>
      </div>
    </div>
  )
}
