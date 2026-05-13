import { useEffect, useState } from 'react'
import { BrowserRouter, Route, Routes, useLocation } from 'react-router-dom'
import Header from '@/components/layout/Header'
import Footer from '@/components/layout/Footer'
import AIChatbot from '@/components/layout/AIChatbot'
import Home from '@/pages/Home'
import Trial from '@/pages/Trial'
import Features from '@/pages/Features'
import Solutions from '@/pages/Solutions'
import Cases from '@/pages/Cases'
import About from '@/pages/About'
import Partner from '@/pages/Partner'
import UserAgreementPage from '@/pages/UserAgreementPage'
import PrivacyPolicyPage from '@/pages/PrivacyPolicyPage'
import logoLight from '../logo_v1.png'
import logoDark from '../logo_dark.png'

type ThemeMode = 'light' | 'dark'

const THEME_STORAGE_KEY = 'xiaoyi-theme'

function getPreferredTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'light'

  const storedTheme = window.localStorage.getItem(THEME_STORAGE_KEY)
  if (storedTheme === 'light' || storedTheme === 'dark') return storedTheme

  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

function applyTheme(theme: ThemeMode) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
  document.documentElement.style.colorScheme = theme
}

function ScrollToTop() {
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'auto' })
  }, [pathname])

  return null
}

function App() {
  const [theme, setTheme] = useState<ThemeMode>(() => getPreferredTheme())

  useEffect(() => {
    applyTheme(theme)
    window.localStorage.setItem(THEME_STORAGE_KEY, theme)
  }, [theme])

  const toggleTheme = () => {
    setTheme((current) => (current === 'light' ? 'dark' : 'light'))
  }

  const activeLogo = theme === 'dark' ? logoDark : logoLight

  return (
    <BrowserRouter>
      <ScrollToTop />
      <div className="min-h-screen bg-background text-foreground transition-colors duration-300">
        <Header theme={theme} logoSrc={activeLogo} onToggleTheme={toggleTheme} />
        <main>
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/trial" element={<Trial />} />
            <Route path="/features" element={<Features />} />
            <Route path="/solutions" element={<Solutions />} />
            <Route path="/cases" element={<Cases />} />
            <Route path="/about" element={<About />} />
            <Route path="/partner" element={<Partner />} />
            <Route path="/user-agreement" element={<UserAgreementPage />} />
            <Route path="/privacy-policy" element={<PrivacyPolicyPage />} />
          </Routes>
        </main>
        <Footer logoSrc={activeLogo} />
        <AIChatbot />
      </div>
    </BrowserRouter>
  )
}

export default App
