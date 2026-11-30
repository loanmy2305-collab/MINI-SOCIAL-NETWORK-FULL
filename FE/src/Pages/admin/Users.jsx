import { useCallback, useEffect, useState } from "react";
import { NavLink } from "react-router-dom";
import { useAuth } from "../../context/auth";
import { toUserView } from "../../api/adapters";
import { getApiErrorMessage } from "../../api/http";
import { pageContent } from "../../api/apiResponse";
import {
  activateUser,
  getAdminAuditLogs,
  getAdminUsers,
  deleteAdminUser,
  resetUserPassword,
  suspendUser,
  warnUser,
} from "../../api/admin";

const ACTIONS = {
  SUSPENDED: "Khóa tài khoản",
  ACTIVATED: "Mở khóa",
  WARNED: "Cảnh báo",
  DELETED: "Xóa tài khoản",
  PASSWORD_RESET: "Đặt lại mật khẩu",
};

function Users() {
  const { logout, user } = useAuth();
  const currentAdmin = toUserView(user);
  const [query, setQuery] = useState("");
  const [role, setRole] = useState("");
  const [active, setActive] = useState("");
  const [users, setUsers] = useState([]);
  const [logs, setLogs] = useState([]);
  const [actionFilter, setActionFilter] = useState("");
  const [pending, setPending] = useState(null);
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(true);

  const refresh = useCallback(async () => {
    setIsLoading(true);
    setError("");
    try {
      const [userPage, logPage] = await Promise.all([
        getAdminUsers({
          q: query.trim(),
          role: role || undefined,
          active: active === "" ? undefined : active === "true",
          page: 0,
          size: 50,
        }),
        getAdminAuditLogs({ action: actionFilter || undefined, page: 0, size: 30 }),
      ]);
      setUsers(pageContent(userPage));
      setLogs(pageContent(logPage));
    } catch (loadError) {
      setError(getApiErrorMessage(loadError));
    } finally {
      setIsLoading(false);
    }
  }, [query, role, active, actionFilter]);

  useEffect(() => {
    const timer = window.setTimeout(refresh, 250);
    return () => window.clearTimeout(timer);
  }, [refresh]);

  const submitAction = async (event) => {
    event.preventDefault();
    if (!pending) return;
    const trimmed = reason.trim();
    if (!trimmed) {
      alert("Vui lòng nhập lý do.");
      return;
    }
    const action = pending.action;
    const target = pending.user;
    setPending(null);
    setReason("");
    try {
      if (action === "suspend") await suspendUser(target.id, trimmed);
      else if (action === "activate") await activateUser(target.id, trimmed);
      else if (action === "delete") {
        await deleteAdminUser(target.id, trimmed);
        alert("Đã xóa tài khoản. Người này không đăng nhập được nữa.");
      } else if (action === "reset") {
        const result = await resetUserPassword(target.id, trimmed);
        alert(result?.emailSent
          ? `Đã gửi mật khẩu tạm tới ${result.email}.\nMật khẩu: ${result.temporaryPassword}\nNgười dùng phải đổi mật khẩu ngay lần đăng nhập sau.`
          : `Máy chưa gửi được email.\nMật khẩu tạm của ${result?.email || target.email}: ${result?.temporaryPassword}\nĐưa mật khẩu này cho người dùng. Họ phải đổi mật khẩu ngay lần đăng nhập sau.`);
      } else await warnUser(target.id, trimmed);
      try {
        await refresh();
      } catch (reloadError) {
        alert(getApiErrorMessage(reloadError, "Đã xử lý, nhưng chưa tải lại được danh sách."));
      }
    } catch (actionError) {
      alert(getApiErrorMessage(actionError));
    }
  };

  const manageable = (account) =>
    account.role !== "ADMIN" && String(account.id) !== String(currentAdmin?.id);

  const handleLogout = async () => {
    if (!window.confirm("Bạn có chắc chắn muốn đăng xuất không?")) return;
    try {
      await logout();
      window.location.replace("/login");
    } catch (logoutError) {
      alert(getApiErrorMessage(logoutError, "Không thể đăng xuất. Vui lòng thử lại."));
    }
  };

  const activeCount = users.filter((account) => account.isActive).length;

  return (
    <div className="admin-reports-page">
      <header className="admin-reports-header">
        <div className="admin-heading">
          <span className="admin-brand">🦋 MSN ADMIN</span>
          <h1>Quản lý người dùng</h1>
          <nav className="admin-nav">
            <NavLink to="/admin/reports">Báo cáo</NavLink>
            <NavLink to="/admin/users">Người dùng</NavLink>
          </nav>
          <p>Khóa, mở khóa, đặt lại mật khẩu, xóa và gửi cảnh báo cho tài khoản người dùng.</p>
        </div>
        <div className="admin-header-right">
          <div className="admin-account-info">
            <div className="admin-account-avatar">🛡️</div>
            <div>
              <strong>{currentAdmin?.fullName}</strong>
              <small>{currentAdmin?.email}</small>
              <span className="admin-role-label">ADMIN</span>
            </div>
          </div>
          <button type="button" className="admin-logout-button" onClick={handleLogout}>🚪 Đăng xuất</button>
        </div>
      </header>

      {error && <p role="alert" className="report-empty">{error}</p>}

      <div className="report-statistics">
        <div className="report-stat-card">
          <span>Trong danh sách</span>
          <strong>{users.length}</strong>
        </div>
        <div className="report-stat-card resolved">
          <span>Đang hoạt động</span>
          <strong>{activeCount}</strong>
        </div>
        <div className="report-stat-card rejected">
          <span>Đã khóa</span>
          <strong>{users.length - activeCount}</strong>
        </div>
      </div>

      <div className="report-toolbar">
        <input
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Tìm tên, email, username"
          aria-label="Tìm người dùng"
        />
        <select value={role} onChange={(event) => setRole(event.target.value)} aria-label="Vai trò">
          <option value="">Mọi vai trò</option>
          <option value="USER">USER</option>
          <option value="ADMIN">ADMIN</option>
        </select>
        <select value={active} onChange={(event) => setActive(event.target.value)} aria-label="Trạng thái">
          <option value="">Mọi trạng thái</option>
          <option value="true">Đang hoạt động</option>
          <option value="false">Đã khóa</option>
        </select>
      </div>

      <div className="admin-user-table-wrap">
        <table className="admin-user-table">
          <thead>
            <tr>
              <th>Tên</th>
              <th>Username</th>
              <th>Email</th>
              <th>Vai trò</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {users.map((account) => (
              <tr key={account.id}>
                <td>{account.fullName}</td>
                <td>@{account.username || account.email}</td>
                <td>{account.email}</td>
                <td>{account.role}</td>
                <td>
                  <span className={`admin-user-status ${account.isActive ? "active" : "locked"}`}>
                    {account.isActive ? "Đang hoạt động" : "Đã khóa"}
                  </span>
                </td>
                <td>
                  {manageable(account) ? (
                    <div className="admin-user-actions">
                      {account.isActive ? (
                        <button type="button" onClick={() => setPending({ user: account, action: "suspend" })}>Khóa</button>
                      ) : (
                        <button type="button" onClick={() => setPending({ user: account, action: "activate" })}>Mở khóa</button>
                      )}
                      <button type="button" onClick={() => setPending({ user: account, action: "warn" })}>Cảnh báo</button>
                      <button type="button" onClick={() => setPending({ user: account, action: "reset" })}>Gửi mật khẩu mới</button>
                      <button type="button" onClick={() => setPending({ user: account, action: "delete" })}>Xóa</button>
                    </div>
                  ) : (
                    <span>Không quản lý</span>
                  )}
                </td>
              </tr>
            ))}
            {!isLoading && users.length === 0 && (
              <tr><td colSpan={6}>Không có người dùng phù hợp.</td></tr>
            )}
          </tbody>
        </table>
      </div>

      <section className="admin-audit">
        <div className="admin-audit-heading">
          <h2>Nhật ký</h2>
          <select value={actionFilter} onChange={(event) => setActionFilter(event.target.value)} aria-label="Lọc nhật ký">
            <option value="">Mọi hành động</option>
            <option value="SUSPENDED">Khóa</option>
            <option value="ACTIVATED">Mở khóa</option>
            <option value="WARNED">Cảnh báo</option>
            <option value="DELETED">Xóa</option>
            <option value="PASSWORD_RESET">Đặt lại mật khẩu</option>
          </select>
        </div>
        <ul>
          {logs.map((log) => (
            <li key={log.id}>
              <strong>{ACTIONS[log.action] || log.action}</strong>
              <small>
                {log.actor?.fullName || "Quản trị"}
                {" → "}
                {log.targetUser?.fullName || "Người dùng"}
                {log.reason ? ` · ${log.reason}` : ""}
              </small>
            </li>
          ))}
        </ul>
      </section>

      {pending && (
        <form className="admin-reason-dialog" onSubmit={submitAction}>
          <h2>
            {pending.action === "suspend" ? "Khóa" : pending.action === "activate" ? "Mở khóa" : pending.action === "delete" ? "Xóa" : pending.action === "reset" ? "Gửi mật khẩu tạm thời qua email" : "Cảnh báo"} {pending.user.fullName}
          </h2>
          {pending.action === "reset" && (
            <p>Người dùng sẽ nhận mật khẩu tạm thời qua email và phải đổi mật khẩu ngay lần đăng nhập sau.</p>
          )}
          <textarea
            value={reason}
            maxLength={450}
            onChange={(event) => setReason(event.target.value)}
            placeholder="Lý do"
            required
          />
          <button type="submit">Xác nhận</button>
          <button type="button" onClick={() => { setPending(null); setReason(""); }}>Hủy</button>
        </form>
      )}
    </div>
  );
}

export default Users;
