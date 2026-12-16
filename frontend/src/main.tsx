import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './adapters/in/ui/App'
import { registerServiceWorker } from './adapters/in/ui/registerServiceWorker'
import { createUseCases } from './bootstrap/container'
import { UseCaseProvider } from './bootstrap/UseCaseProvider'
import './index.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <UseCaseProvider useCases={createUseCases()}>
      <App />
    </UseCaseProvider>
  </StrictMode>,
)

registerServiceWorker()
