import { Navigate, Route, Routes } from "react-router-dom";
import { AppLayout } from "./components/AppLayout";
import { RequireAuth } from "./components/RequireAuth";
import AuditLogsPage from "./pages/AuditLogsPage";
import BudgetsPage from "./pages/BudgetsPage";
import CollaborationGroupsPage from "./pages/CollaborationGroupsPage";
import DashboardPage from "./pages/DashboardPage";
import DepartmentsPage from "./pages/DepartmentsPage";
import DocumentsPage from "./pages/DocumentsPage";
import FundingPage from "./pages/FundingPage";
import GrantApplicationsPage from "./pages/GrantApplicationsPage";
import GrantOpportunitiesPage from "./pages/GrantOpportunitiesPage";
import InnovationsPage from "./pages/InnovationsPage";
import LoginPage from "./pages/LoginPage";
import MilestonesPage from "./pages/MilestonesPage";
import NotFoundPage from "./pages/NotFoundPage";
import NotificationsPage from "./pages/NotificationsPage";
import PatentsPage from "./pages/PatentsPage";
import ProfilePage from "./pages/ProfilePage";
import ProjectsPage from "./pages/ProjectsPage";
import PublicationsPage from "./pages/PublicationsPage";
import ResearchersPage from "./pages/ResearchersPage";

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="researchers" element={<ResearchersPage />} />
          <Route path="departments" element={<DepartmentsPage />} />
          <Route path="projects" element={<ProjectsPage />} />
          <Route path="grant-opportunities" element={<GrantOpportunitiesPage />} />
          <Route path="grant-applications" element={<GrantApplicationsPage />} />
          <Route path="budgets" element={<BudgetsPage />} />
          <Route path="milestones" element={<MilestonesPage />} />
          <Route path="publications" element={<PublicationsPage />} />
          <Route path="patents" element={<PatentsPage />} />
          <Route path="innovations" element={<InnovationsPage />} />
          <Route path="collaboration-groups" element={<CollaborationGroupsPage />} />
          <Route path="documents" element={<DocumentsPage />} />
          <Route path="funding" element={<FundingPage />} />
          <Route path="notifications" element={<NotificationsPage />} />
          <Route path="audit-logs" element={<AuditLogsPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
