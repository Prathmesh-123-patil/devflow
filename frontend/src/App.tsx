
import { useEffect, useState } from "react";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";

import Login from "./pages/Login";
import Register from "./pages/Register";
import ForgotPassword from "./pages/ForgotPassword";
import ResetPassword from "./pages/ResetPassword";
import AcceptInvitation from "./pages/AcceptInvitation";
import Dashboard from "./components/Dashboard";
import Projects from "./pages/Projects";
import Tasks from "./pages/Tasks";
import Sprints from "./pages/Sprints";
import Team from "./pages/Team";
import Settings from "./pages/Settings";
import { NotificationProvider } from "./context/NotificationContext";

function App() {
  const [isLoggedIn, setIsLoggedIn] = useState(
    () => Boolean(localStorage.getItem("accessToken"))
  );

  useEffect(() => {
    const handleAuthChange = () => {
      setIsLoggedIn(Boolean(localStorage.getItem("accessToken")));
    };

    window.addEventListener("devflow-auth-changed", handleAuthChange);
    window.addEventListener("storage", handleAuthChange);

    return () => {
      window.removeEventListener("devflow-auth-changed", handleAuthChange);
      window.removeEventListener("storage", handleAuthChange);
    };
  }, []);

  return (
    <BrowserRouter basename={import.meta.env.BASE_URL}>
      <NotificationProvider>
        <Routes>
          {/* Authentication */}
          <Route path="/" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />

          {/* Invitation acceptance */}
          <Route path="/accept-invitation" element={<AcceptInvitation />} />

          {/* Protected pages */}
          <Route
            path="/dashboard"
            element={isLoggedIn ? <Dashboard /> : <Navigate to="/" replace />}
          />

          <Route
            path="/projects"
            element={isLoggedIn ? <Projects /> : <Navigate to="/" replace />}
          />

          <Route
            path="/tasks"
            element={isLoggedIn ? <Tasks /> : <Navigate to="/" replace />}
          />

          <Route
            path="/sprints"
            element={isLoggedIn ? <Sprints /> : <Navigate to="/" replace />}
          />

          <Route
            path="/team"
            element={isLoggedIn ? <Team /> : <Navigate to="/" replace />}
          />

          <Route
            path="/settings"
            element={isLoggedIn ? <Settings /> : <Navigate to="/" replace />}
          />

          {/* Unknown routes */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </NotificationProvider>
    </BrowserRouter>
  );
}

export default App;
