import { useState } from 'react';
import './App.css';

function App() {
  const [isLoggedIn, setIsLoggedIn] = useState(false);
  const [activeTab, setActiveTab] = useState('calendar');

  const handleLogin = (e: React.FormEvent) => {
    e.preventDefault();
    setIsLoggedIn(true);
  };

  if (!isLoggedIn) {
    return (
      <div className="login-wrapper">
        <div className="login-glass-card">
          <div className="brand">
            <span className="logo-icon">⚽</span>
            <h1>Sportivo</h1>
          </div>
          <p className="subtitle">Gestión inteligente para tu club</p>
          
          <form className="login-form" onSubmit={handleLogin}>
            <div className="input-group">
              <input type="email" placeholder="ejemplo@sportivo.com" defaultValue="manager@sportivo.com" required />
            </div>
            <div className="input-group">
              <input type="password" placeholder="••••••••" defaultValue="password" required />
            </div>
            <button type="submit" className="primary-btn pulse-anim">Entrar al Demo</button>
          </form>
          
          <p className="demo-notice">
            * Backend inactivo. Haz clic en "Entrar al Demo" para ver la interfaz (bypasea el login real).
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="dashboard-layout">
      {/* Sidebar */}
      <aside className="sidebar">
        <div className="sidebar-brand">
          <span className="logo-icon">⚽</span>
          <h2>Sportivo</h2>
        </div>
        <nav className="nav-menu">
          <button className={`nav-item ${activeTab === 'calendar' ? 'active' : ''}`} onClick={() => setActiveTab('calendar')}>
            📅 Calendario
          </button>
          <button className={`nav-item ${activeTab === 'team' ? 'active' : ''}`} onClick={() => setActiveTab('team')}>
            👥 Mi Equipo
          </button>
          <button className={`nav-item ${activeTab === 'callups' ? 'active' : ''}`} onClick={() => setActiveTab('callups')}>
            📋 Convocatorias
          </button>
        </nav>
        <div className="sidebar-footer">
          <div className="user-profile">
            <div className="avatar">M</div>
            <div className="user-info">
              <span className="user-name">Manager Demo</span>
              <span className="user-role">Entrenador</span>
            </div>
          </div>
          <button className="logout-btn" onClick={() => setIsLoggedIn(false)}>Salir</button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="main-content">
        <header className="topbar">
          <h2>{activeTab === 'calendar' ? 'Calendario de Temporada' : activeTab === 'team' ? 'Mi Equipo' : 'Convocatorias'}</h2>
          <div className="topbar-actions">
            <button className="action-btn">🔔 Notificaciones (2)</button>
          </div>
        </header>

        <div className="content-area">
          {activeTab === 'calendar' && (
            <div className="dashboard-grid">
              <div className="glass-card stat-card">
                <h3>Próximo Partido</h3>
                <div className="match-info">
                  <span className="date">Sáb, 24 Oct - 10:00 AM</span>
                  <div className="teams">
                    <strong>Sportivo FC</strong> vs <strong>Real San José</strong>
                  </div>
                  <span className="venue">📍 Campo Municipal (Local)</span>
                </div>
                <button className="secondary-btn mt-3">Ver Convocatoria</button>
              </div>

              <div className="glass-card stat-card">
                <h3>Asistencia (Entrenamiento Hoy)</h3>
                <div className="attendance-stats">
                  <div className="stat">
                    <span className="value success">18</span>
                    <span className="label">Disponibles</span>
                  </div>
                  <div className="stat">
                    <span className="value danger">3</span>
                    <span className="label">Ausentes</span>
                  </div>
                  <div className="stat">
                    <span className="value warning">1</span>
                    <span className="label">Duda</span>
                  </div>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'team' && (
            <div className="glass-card">
              <h3>Plantilla Principal</h3>
              <p>Aquí se mostrará la lista de jugadores y sus padres asociados.</p>
              <div className="player-list-mock">
                <div className="player-row"><span>Carlos López</span> <span className="status available">Disponible</span></div>
                <div className="player-row"><span>Andrés Silva</span> <span className="status injured">Lesionado (2 semanas)</span></div>
                <div className="player-row"><span>Miguel García</span> <span className="status available">Disponible</span></div>
              </div>
            </div>
          )}

          {activeTab === 'callups' && (
            <div className="glass-card">
              <h3>Diseñar Convocatoria</h3>
              <p>Arrastra jugadores disponibles a la convocatoria y al once titular.</p>
              <div className="pitch-mock">
                <div className="pitch-overlay">Gestor de Alineaciones (Próximamente)</div>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}

export default App;
