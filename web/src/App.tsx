import { Routes, Route, Navigate, Link, useLocation } from 'react-router-dom'
import OrderForm from './pages/OrderForm'
import OrdersList from './pages/OrdersList'
import { CalendarView } from './components/CalendarView'
import { Settings } from './pages/Settings'
import { Clients } from './pages/Clients'
import { ClientSummary } from './pages/ClientSummary'
import { useAuth } from './contexts/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import { Calendar, Package, Settings as SettingsIcon, Users, TrendingUp, LogIn, LogOut } from 'lucide-react'
import { colors } from './lib/colors'

function CalendarPage() {
  return (
    <div className="space-y-3 sm:space-y-6">
      <h1 className="text-lg sm:text-2xl font-bold text-center">Calendario</h1>
      <CalendarView />
    </div>
  )
}

function Navbar() {
  const location = useLocation()
  const { user, isLoading, login, logout } = useAuth()
  const allLinks = [
    { to: '/orders', label: 'Pedidos', icon: Package },
    { to: '/calendar', label: 'Calendario', icon: Calendar },
    { to: '/clients', label: 'Clientes', icon: Users },
    { to: '/clients/ranking', label: 'Ranking', icon: TrendingUp },
    { to: '/settings', label: 'Config', icon: SettingsIcon },
  ]
  // Mobile shows fewer items to avoid crowding
  const mobileLinks = allLinks.filter(l => !['/clients/ranking'].includes(l.to))
  const firstRoute = allLinks[0]?.to ?? '/orders'

  return (
    <>
      {/* Top bar — logo only on mobile */}
      <nav className="border-b bg-white/90 backdrop-blur shadow-sm sticky top-0 z-40">
        <div className="px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-14">
            <Link to={firstRoute} className="flex items-center shrink-0">
              <img src="/logo.png" alt="Alba Sin Gluten" className="h-10 w-10 sm:h-12 sm:w-12" />
            </Link>
            {/* Desktop links */}
            <div className="hidden sm:flex items-center gap-1">
              {allLinks.map(({ to, label, icon: Icon }) => {
                const isActive = location.pathname === to || location.pathname.startsWith(to) || (to === firstRoute && location.pathname === '')
                return (
                  <Link
                    key={to}
                    to={to}
                    className={`flex items-center gap-2 px-3 py-2 rounded-md text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-secondary text-secondary-foreground'
                        : 'text-muted-foreground hover:text-foreground hover:bg-secondary/50'
                    }`}
                  >
                    <Icon className="h-4 w-4" />
                    {label}
                  </Link>
                )
              })}
              {/* Auth button */}
              {isLoading ? (
                <div className="px-3 py-2 text-sm text-muted-foreground">Cargando...</div>
              ) : user ? (
                <button
                  onClick={logout}
                  className="flex items-center gap-2 px-3 py-2 rounded-md text-sm font-medium text-muted-foreground hover:text-foreground hover:bg-secondary/50 transition-colors"
                >
                  <LogOut className="h-4 w-4" />
                  <span className="truncate max-w-[120px]">{user.name}</span>
                </button>
              ) : (
                <button
                  onClick={login}
                  className="flex items-center gap-2 px-3 py-2 rounded-md text-sm font-medium text-white transition-colors"
                  style={{ backgroundColor: colors.primary.DEFAULT }}
                >
                  <LogIn className="h-4 w-4" />
                  Iniciar sesión
                </button>
              )}
            </div>
            {/* Mobile auth button */}
            <div className="sm:hidden">
              {isLoading ? null : user ? (
                <button onClick={logout} className="p-2">
                  <LogOut className="h-5 w-5" style={{ color: colors.primary.DEFAULT }} />
                </button>
              ) : (
                <button onClick={login} className="p-2">
                  <LogIn className="h-5 w-5" style={{ color: colors.primary.DEFAULT }} />
                </button>
              )}
            </div>
          </div>
        </div>
      </nav>
      {/* Bottom tab bar — mobile only */}
      <nav className="sm:hidden fixed bottom-0 left-0 right-0 z-50 border-t bg-white/95 backdrop-blur shadow-[0_-2px_10px_rgba(0,0,0,0.08)]">
        <div className="flex items-center justify-around h-14">
          {mobileLinks.map(({ to, label, icon: Icon }) => {
            const isActive = location.pathname === to || location.pathname.startsWith(to) || (to === firstRoute && location.pathname === '')
            return (
              <Link
                key={to}
                to={to}
                className={`flex flex-col items-center justify-center gap-0.5 w-full h-full ${
                  isActive
                    ? 'text-primary-foreground'
                    : 'text-muted-foreground'
                }`}
                style={isActive ? { color: colors.primary.DEFAULT } : {}}
              >
                <Icon className="h-5 w-5" />
                <span className="text-[10px] font-medium">{label}</span>
              </Link>
            )
          })}
        </div>
      </nav>
    </>
  )
}

function App() {
  const { isLoading, user } = useAuth()

  if (isLoading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
      </div>
    )
  }

  // Si no está logueado, mostrar solo la página de login sin navbar
  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/oauth2/callback" element={<LoginPage />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    )
  }

  return (
    <div className="min-h-screen bg-background">
      <Navbar />
      <main className="px-4 sm:px-6 lg:px-8 py-4 pb-20 sm:pb-6">
        <Routes>
          <Route path="/" element={<Navigate to="/orders" replace />} />
          <Route path="/login" element={<Navigate to="/orders" replace />} />
          <Route path="/calendar" element={
            <ProtectedRoute>
              <CalendarPage />
            </ProtectedRoute>
          } />
          <Route path="/orders" element={
            <ProtectedRoute>
              <OrdersList />
            </ProtectedRoute>
          } />
          <Route path="/orders/new" element={
            <ProtectedRoute>
              <OrderForm />
            </ProtectedRoute>
          } />
          <Route path="/orders/:id/edit" element={
            <ProtectedRoute>
              <OrderForm />
            </ProtectedRoute>
          } />
          <Route path="/clients" element={
            <ProtectedRoute>
              <Clients />
            </ProtectedRoute>
          } />
          <Route path="/clients/ranking" element={
            <ProtectedRoute>
              <ClientSummary />
            </ProtectedRoute>
          } />
          <Route path="/settings" element={
            <ProtectedRoute>
              <Settings />
            </ProtectedRoute>
          } />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  )
}

export default App
