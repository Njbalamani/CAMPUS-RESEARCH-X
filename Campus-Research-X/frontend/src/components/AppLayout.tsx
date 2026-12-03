import { useCallback, useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { initials } from "../utils/format";
import { isRecord, primaryRoleLabel, userHasAnyRole } from "../utils/data";
import { API_BASE_URL, api } from "../services/api";
import { Icon } from "./Icon";
import type { IconName } from "./Icon";

interface NavItem {
  label: string;
  path: string;
  icon: IconName;
  roles?: string[];
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

const NAV_GROUPS: NavGroup[] = [
  {
    label: "Workspace",
    items: [{ label: "Dashboard", path: "/dashboard", icon: "dashboard" }]
  },
  {
    label: "Research",
    items: [
      {
        label: "Researchers",
        path: "/researchers",
        icon: "users",
        roles: [
          "SUPER_ADMIN",
          "RESEARCH_DIRECTOR",
          "RESEARCH_COORDINATOR",
          "PRINCIPAL_INVESTIGATOR",
          "FACULTY_RESEARCHER",
          "EXTERNAL_RESEARCH_COLLABORATOR"
        ]
      },
      {
        label: "Departments",
        path: "/departments",
        icon: "building",
        roles: [
          "SUPER_ADMIN",
          "RESEARCH_DIRECTOR",
          "RESEARCH_COORDINATOR",
          "PRINCIPAL_INVESTIGATOR",
          "FACULTY_RESEARCHER",
          "EXTERNAL_RESEARCH_COLLABORATOR"
        ]
      },
      { label: "Projects", path: "/projects", icon: "folder" },
      { label: "Milestones", path: "/milestones", icon: "flag" },
      { label: "Collaborations", path: "/collaboration-groups", icon: "handshake" }
    ]
  },
  {
    label: "Funding",
    items: [
      { label: "Grant Opportunities", path: "/grant-opportunities", icon: "award" },
      { label: "Grant Applications", path: "/grant-applications", icon: "clipboard" },
      {
        label: "Budgets",
        path: "/budgets",
        icon: "wallet",
        roles: [
          "SUPER_ADMIN",
          "RESEARCH_DIRECTOR",
          "RESEARCH_COORDINATOR",
          "FINANCE_OFFICER",
          "PRINCIPAL_INVESTIGATOR",
          "FACULTY_RESEARCHER"
        ]
      },
      {
        label: "Funding",
        path: "/funding",
        icon: "wallet",
        roles: ["SUPER_ADMIN", "RESEARCH_DIRECTOR", "RESEARCH_COORDINATOR", "FINANCE_OFFICER"]
      }
    ]
  },
  {
    label: "Outputs",
    items: [
      { label: "Publications", path: "/publications", icon: "book" },
      { label: "Patents", path: "/patents", icon: "shield" },
      { label: "Innovations", path: "/innovations", icon: "bulb" },
      { label: "Documents", path: "/documents", icon: "file" }
    ]
  },
  {
    label: "Administration",
    items: [
      { label: "Notifications", path: "/notifications", icon: "bell" },
      {
        label: "Audit Logs",
        path: "/audit-logs",
        icon: "clipboard",
        roles: ["SUPER_ADMIN", "RESEARCH_DIRECTOR"]
      },
      { label: "Profile", path: "/profile", icon: "profile" }
    ]
  }
];

function parseUnreadCount(payload: unknown): number {
  if (typeof payload === "number") {
    return Number.isFinite(payload) ? Math.max(0, Math.floor(payload)) : 0;
  }
  if (typeof payload === "string" && payload.trim() !== "") {
    return parseUnreadCount(Number(payload));
  }
  if (isRecord(payload)) {
    const candidate =
      payload.count ?? payload.unreadCount ?? payload.unread ?? payload.total ?? payload.data;
    if (candidate !== undefined) {
      return parseUnreadCount(candidate);
    }
  }
  return 0;
}

function apiHost(): string {
  try {
    return new URL(API_BASE_URL).host;
  } catch {
    return API_BASE_URL;
  }
}

export function AppLayout() {
  const { user, logout } = useAuth();
  const toast = useToast();
  const location = useLocation();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    setMobileOpen(false);
  }, [location.pathname]);

  const loadUnreadCount = useCallback(async () => {
    try {
      const payload = await api.get<unknown>("/notifications/unread-count");
      setUnreadCount(parseUnreadCount(payload));
    } catch {
      return;
    }
  }, []);

  useEffect(() => {
    if (location.pathname === "/notifications") {
      setUnreadCount(0);
      return;
    }
    void loadUnreadCount();
    const interval = window.setInterval(() => {
      void loadUnreadCount();
    }, 60000);
    return () => window.clearInterval(interval);
  }, [location.pathname, loadUnreadCount]);

  const visibleGroups = NAV_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter((item) => !item.roles || userHasAnyRole(user, item.roles))
  })).filter((group) => group.items.length > 0);

  const allItems = visibleGroups.flatMap((group) => group.items);
  const currentItem = allItems.find((item) => item.path === location.pathname);
  const pageTitle = currentItem?.label ?? "CampusResearchX";

  const handleLogout = async () => {
    setLoggingOut(true);
    try {
      await logout();
      toast.info("You have been signed out.");
      navigate("/login", { replace: true });
    } finally {
      setLoggingOut(false);
    }
  };

  return (
    <div className={`app-shell ${mobileOpen ? "nav-open" : ""}`}>
      <aside className="sidebar" id="app-sidebar" aria-label="Main navigation">
        <div className="brand">
          <span className="brand-mark" aria-hidden="true">
            CR
          </span>
          <span className="brand-text">
            <strong>CampusResearchX</strong>
            <small>Research management</small>
          </span>
        </div>
        <nav className="sidebar-nav">
          {visibleGroups.map((group) => (
            <div className="nav-group" key={group.label}>
              <span className="nav-group-label">{group.label}</span>
              {group.items.map((item) => (
                <NavLink
                  key={item.path}
                  to={item.path}
                  className={({ isActive }) => `nav-link ${isActive ? "is-active" : ""}`}
                  onClick={() => setMobileOpen(false)}
                >
                  <Icon name={item.icon} size={18} />
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
        <div className="sidebar-footer">
          <div className="sidebar-user">
            <span className="avatar avatar-dark" aria-hidden="true">
              {initials(user?.fullName ?? "User")}
            </span>
            <span>
              <strong>{user?.fullName ?? "Signed in"}</strong>
              <small>{primaryRoleLabel(user)}</small>
            </span>
          </div>
          <div className="sidebar-status" title={API_BASE_URL}>
            <span className="status-dot" aria-hidden="true" />
            <span>{apiHost()}</span>
          </div>
        </div>
      </aside>
      <button
        type="button"
        className="sidebar-scrim"
        aria-label="Close navigation"
        onClick={() => setMobileOpen(false)}
      />
      <div className="app-main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="icon-button menu-button"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation"
              aria-controls="app-sidebar"
              aria-expanded={mobileOpen}
            >
              <Icon name="menu" size={20} />
            </button>
            <div>
              <span className="topbar-eyebrow">CampusResearchX</span>
              <h1 className="topbar-title">{pageTitle}</h1>
            </div>
          </div>
          <div className="topbar-right">
            <NavLink
              to="/notifications"
              className="icon-button topbar-icon notification-link"
              aria-label={
                unreadCount > 0 ? `Notifications, ${unreadCount} unread` : "Notifications, no unread notifications"
              }
            >
              <Icon name="bell" size={19} />
              {unreadCount > 0 ? (
                <span className="notification-badge" aria-hidden="true">
                  {unreadCount > 99 ? "99+" : unreadCount}
                </span>
              ) : null}
            </NavLink>
            <NavLink to="/profile" className="topbar-profile">
              <span className="avatar" aria-hidden="true">
                {initials(user?.fullName ?? "User")}
              </span>
              <span className="topbar-profile-text">
                <strong>{user?.fullName ?? "User"}</strong>
                <small>{user?.email ?? ""}</small>
              </span>
            </NavLink>
            <button
              type="button"
              className="button button-ghost button-small topbar-logout"
              onClick={handleLogout}
              disabled={loggingOut}
            >
              {loggingOut ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="logout" size={16} />}
              <span>{loggingOut ? "Signing out" : "Sign out"}</span>
            </button>
          </div>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
