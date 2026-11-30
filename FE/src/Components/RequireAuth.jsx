import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/auth";

function getHomePath(role) {
  return role === "ADMIN" ? "/admin/reports" : role === "USER" ? "/feed" : "/login";
}

function AuthLoading() {
  return (
    <div className="auth-container" role="status" aria-live="polite">
      <div className="auth-card">Đang khôi phục phiên đăng nhập…</div>
    </div>
  );
}

function RequireAuth({ children, adminOnly = false, userOnly = false }) {
  const { isAuthenticated, isInitializing, user } = useAuth();
  const location = useLocation();
  const role = user?.role;

  if (isInitializing) return <AuthLoading />;
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  if (user?.mustChangePassword && location.pathname !== "/change-password") {
    return <Navigate to="/change-password" replace />;
  }
  if (adminOnly && role !== "ADMIN") {
    return <Navigate to={getHomePath(role)} replace />;
  }
  if (userOnly && role !== "USER") {
    return <Navigate to={getHomePath(role)} replace />;
  }

  return children || <Outlet />;
}

export function PublicOnly() {
  const { isAuthenticated, isInitializing, user } = useAuth();

  if (isInitializing) return <AuthLoading />;
  if (isAuthenticated) {
    return <Navigate to={user?.mustChangePassword ? "/change-password" : getHomePath(user?.role)} replace />;
  }
  return <Outlet />;
}

export function HomeRoute() {
  const { isAuthenticated, isInitializing, user } = useAuth();

  if (isInitializing) return <AuthLoading />;
  return <Navigate to={getHomePath(isAuthenticated ? user?.role : null)} replace />;
}

export default RequireAuth;
