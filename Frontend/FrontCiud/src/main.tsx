import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import { registrarInicioSesion } from './servicios/sesion';

/** Recibe la sesión derivada desde FrontAdmin y limpia el fragmento de la URL tras guardarla. */
const sesionTransferida = new URLSearchParams(window.location.hash.slice(1)).get('sesion');
if (sesionTransferida) {
  if (/^[\w-]+\.[\w-]+\.[\w-]+$/.test(sesionTransferida)) localStorage.setItem('almavota_token', sesionTransferida);
  registrarInicioSesion();
  window.history.replaceState(null, '', `${window.location.pathname}${window.location.search}`);
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
