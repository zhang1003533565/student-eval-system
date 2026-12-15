import { createBrowserRouter, Navigate } from 'react-router-dom';
import { AppLayout } from '@/layouts/AppLayout';
import { LoginPage } from '@/pages/auth/LoginPage';
import { CompositeSnapshotPage } from '@/pages/composite/CompositeSnapshotPage';
import { ExtraApplicationPage } from '@/pages/extra/ExtraApplicationPage';
import { OrgStudentPage } from '@/pages/org/OrgStudentPage';
import { ScoreImportPage } from '@/pages/score/ScoreImportPage';
import { SystemOverviewPage } from '@/pages/system/SystemOverviewPage';
import { AuthGuard } from '@/router/AuthGuard';

export const router = createBrowserRouter([
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    path: '/',
    element: (
      <AuthGuard>
        <AppLayout />
      </AuthGuard>
    ),
    children: [
      { index: true, element: <Navigate to="/org/students" replace /> },
      { path: 'system/overview', element: <SystemOverviewPage /> },
      { path: 'org/students', element: <OrgStudentPage /> },
      { path: 'score/imports', element: <ScoreImportPage /> },
      { path: 'extra/applications', element: <ExtraApplicationPage /> },
      { path: 'composite/snapshots', element: <CompositeSnapshotPage /> },
    ],
  },
]);
