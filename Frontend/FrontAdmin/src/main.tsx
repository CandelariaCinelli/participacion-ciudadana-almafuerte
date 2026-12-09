import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { BrowserRouter } from 'react-router-dom';
import { registrarInicioSesion } from './autenticacion';

/** Recibe el JWT en el fragmento local y lo quita de la barra de direcciones enseguida. */
const sesionTransferida = new URLSearchParams(window.location.hash.slice(1)).get('sesion');
if (sesionTransferida) {
  if (/^[\w-]+\.[\w-]+\.[\w-]+$/.test(sesionTransferida)) localStorage.setItem('almavota_token', sesionTransferida);
  registrarInicioSesion();
  window.history.replaceState(null, '', `${window.location.pathname}${window.location.search}`);
}

/** Monta la aplicación administrativa bajo el enrutador de páginas web. */
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
)
