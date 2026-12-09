import { Navigate, Route, Routes } from 'react-router-dom';
import './App.css';
import Plantilla from './components/Plantilla';
import RutaProtegida from './components/RutaProtegida';
import { PaginaInicioSesion } from './pages/PaginasAutenticacion';
import { PanelAdministrador } from './pages/Tableros';

/** Declara la portada, autenticación y única ruta privada de administración. */
function App() {
  return <Routes>
    <Route element={<Plantilla />}>
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/login" element={<PaginaInicioSesion />} />
      <Route element={<RutaProtegida roles={['ADMINISTRADOR']} />}>
        <Route path="/admin" element={<PanelAdministrador />} />
      </Route>
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Route>
  </Routes>;
}

export default App;