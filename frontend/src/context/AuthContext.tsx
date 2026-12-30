
import {
  createContext,
  useContext,
  useState,
  type ReactNode,
} from 'react'

// User information
export interface User {
  userId: number
  name: string
  email: string
  role: string
}

// Authentication context type
interface AuthContextType {
  user: User | null
  token: string | null
  isAuthenticated: boolean
  setAuth: (token: string, user: User) => void
  logout: () => void
}

// Create context
const AuthContext = createContext<AuthContextType | undefined>(
  undefined
)

// Provider props
interface AuthProviderProps {
  children: ReactNode
}

// Auth Provider
export function AuthProvider({ children }: AuthProviderProps) {

  const [token, setToken] = useState<string | null>(
    () => localStorage.getItem('brewops_token')
  )

  const [user, setUser] = useState<User | null>(() => {
    try {
      const storedUser = localStorage.getItem('brewops_user')
      return storedUser ? JSON.parse(storedUser) as User : null
    } catch {
      return null
    }
  })

  // Save authentication details
  const setAuth = (newToken: string, newUser: User) => {
    localStorage.setItem('brewops_token', newToken)
    localStorage.setItem('brewops_user', JSON.stringify(newUser))

    setToken(newToken)
    setUser(newUser)
  }

  // Logout
  const logout = () => {
    localStorage.removeItem('brewops_token')
    localStorage.removeItem('brewops_user')

    setToken(null)
    setUser(null)
  }

  const isAuthenticated = Boolean(token && user)

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated,
        setAuth,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

// Custom hook
export function useAuth() {
  const context = useContext(AuthContext)

  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider')
  }

  return context
}
