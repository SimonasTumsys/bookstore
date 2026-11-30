import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import '@ibm/plex-sans/css/ibm-plex-sans-default.css';
import '@ibm/plex-mono/css/ibm-plex-mono-default.css';
import './styles/global.scss';
import { App } from './App';
import { AuthProvider } from './context/AuthProvider';
import { CartProvider } from './context/CartProvider';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <CartProvider>
          <App />
        </CartProvider>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
);
