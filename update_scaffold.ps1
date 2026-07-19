# update_scaffold.ps1
# UDSCMS - Notifications Module frontend scaffold
# Backend (Notification entity, NotificationRepository, NotificationService,
# NotificationController) already exists in full and already exposes:
#   GET    /notifications
#   GET    /notifications/unread-count
#   PATCH  /notifications/{id}/read
#   DELETE /notifications/{id}
# and is reused unchanged - no backend files are written by this script.
# Run from the UDSCMS project root (folder containing 'backend' and 'frontend').

$ErrorActionPreference = "Stop"

$ProjectRoot = Get-Location
$BackupDir = Join-Path $ProjectRoot ("_backup_" + (Get-Date -Format "yyyyMMdd_HHmmss"))

function Write-ProjectFile {
    param(
        [string]$RelativePath,
        [string]$Content
    )

    $FullPath = Join-Path $ProjectRoot $RelativePath
    $Dir = Split-Path -Path $FullPath -Parent

    if (-not (Test-Path -Path $Dir)) {
        New-Item -ItemType Directory -Path $Dir -Force | Out-Null
        Write-Host "Created folder: $Dir"
    }

    if (Test-Path -Path $FullPath) {
        if (-not (Test-Path -Path $BackupDir)) {
            New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
        }
        $BackupTarget = Join-Path $BackupDir $RelativePath
        $BackupTargetDir = Split-Path -Path $BackupTarget -Parent
        if (-not (Test-Path -Path $BackupTargetDir)) {
            New-Item -ItemType Directory -Path $BackupTargetDir -Force | Out-Null
        }
        Copy-Item -Path $FullPath -Destination $BackupTarget -Force
        Write-Host "Backed up: $RelativePath -> $BackupTarget"
    }

    $Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($FullPath, $Content, $Utf8NoBom)
    Write-Host "Wrote: $RelativePath"
}

$Content_frontend_src_types_notification_ts = @'
export interface NotificationItem {
  notificationId: string;
  userId: string;
  subject: string;
  message: string;
  readStatus: boolean;
  sentDate: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
'@
Write-ProjectFile -RelativePath "frontend\src\types\notification.ts" -Content $Content_frontend_src_types_notification_ts

$Content_frontend_src_services_notificationService_ts = @'
import { apiClient } from '@/services/apiClient';
import { NotificationItem, PageResponse } from '@/types/notification';

const BASE_PATH = '/notifications';

export function getNotifications(page = 0, size = 20) {
  return apiClient
    .get<PageResponse<NotificationItem>>(BASE_PATH, { params: { page, size } })
    .then((res) => res.data);
}

export function getUnreadCount() {
  return apiClient.get<number>(`${BASE_PATH}/unread-count`).then((res) => res.data);
}

export function markRead(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/read`);
}

export function deleteNotification(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const notificationService = {
  getNotifications,
  getUnreadCount,
  markRead,
  deleteNotification,
};

export default notificationService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\notificationService.ts" -Content $Content_frontend_src_services_notificationService_ts

$Content_frontend_src_pages_NotificationsPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, List, ListItem, ListItemText, ListItemSecondaryAction,
  IconButton, Chip, CircularProgress, Alert, Stack, Button, Divider,
} from '@mui/material';
import MarkEmailReadIcon from '@mui/icons-material/MarkEmailRead';
import DeleteIcon from '@mui/icons-material/Delete';
import { notificationService } from '@/services/notificationService';
import { NotificationItem } from '@/types/notification';

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    notificationService
      .getNotifications(0, 50)
      .then((page) => setNotifications(page.content))
      .catch(() => setError('Unable to load notifications.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleMarkRead = async (id: string) => {
    await notificationService.markRead(id);
    setNotifications((prev) => prev.map((n) => (n.notificationId === id ? { ...n, readStatus: true } : n)));
  };

  const handleDelete = async (id: string) => {
    await notificationService.deleteNotification(id);
    setNotifications((prev) => prev.filter((n) => n.notificationId !== id));
  };

  const handleMarkAllRead = async () => {
    const unread = notifications.filter((n) => !n.readStatus);
    await Promise.all(unread.map((n) => notificationService.markRead(n.notificationId)));
    setNotifications((prev) => prev.map((n) => ({ ...n, readStatus: true })));
  };

  const unreadCount = notifications.filter((n) => !n.readStatus).length;

  return (
    <Box maxWidth={720}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Notifications</Typography>
          <Typography variant="body2" color="text.secondary">
            {unreadCount > 0 ? `${unreadCount} unread` : 'All caught up'}
          </Typography>
        </Box>
        <Button variant="outlined" disabled={unreadCount === 0} onClick={handleMarkAllRead}>
          Mark all as read
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <List disablePadding>
            {notifications.length === 0 && (
              <ListItem>
                <ListItemText primary="No notifications yet." />
              </ListItem>
            )}
            {notifications.map((n, idx) => (
              <Box key={n.notificationId}>
                {idx > 0 && <Divider component="li" />}
                <ListItem sx={{ bgcolor: n.readStatus ? 'transparent' : 'action.hover' }}>
                  <ListItemText
                    primary={
                      <Stack direction="row" spacing={1} alignItems="center">
                        <Typography variant="subtitle2" fontWeight={n.readStatus ? 400 : 700}>
                          {n.subject}
                        </Typography>
                        {!n.readStatus && <Chip label="New" size="small" color="warning" />}
                      </Stack>
                    }
                    secondary={
                      <>
                        <Typography variant="body2" color="text.secondary" component="span" display="block">
                          {n.message}
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          {new Date(n.sentDate).toLocaleString()}
                        </Typography>
                      </>
                    }
                  />
                  <ListItemSecondaryAction>
                    {!n.readStatus && (
                      <IconButton edge="end" size="small" onClick={() => handleMarkRead(n.notificationId)} sx={{ mr: 1 }}>
                        <MarkEmailReadIcon fontSize="small" />
                      </IconButton>
                    )}
                    <IconButton edge="end" size="small" onClick={() => handleDelete(n.notificationId)}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </ListItemSecondaryAction>
                </ListItem>
              </Box>
            ))}
          </List>
        )}
      </Paper>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\NotificationsPage.tsx" -Content $Content_frontend_src_pages_NotificationsPage_tsx

$Content_frontend_src_app_App_tsx = @'
import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from '@/routes/ProtectedRoute';
import AppLayout from '@/app/AppLayout';
import LoginPage from '@/pages/LoginPage';
import DashboardPage from '@/pages/DashboardPage';
import ClearancePage from '@/pages/ClearancePage';
import DepartmentDashboardPage from '@/pages/DepartmentDashboardPage';
import FinanceDashboardPage from '@/pages/FinanceDashboardPage';
import RegistrarDashboardPage from '@/pages/RegistrarDashboardPage';
import StudentImportPage from '@/pages/StudentImportPage';
import FinanceImportPage from '@/pages/FinanceImportPage';
import UserManagementPage from '@/pages/UserManagementPage';
import AuditDashboardPage from '@/pages/AuditDashboardPage';
import UserProfilePage from '@/pages/UserProfilePage';
import NotificationsPage from '@/pages/NotificationsPage';
import PlaceholderPage from '@/pages/PlaceholderPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/clearance" element={<ClearancePage />} />

          <Route element={<ProtectedRoute allowedRoles={['DEPARTMENT_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/department" element={<DepartmentDashboardPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['FINANCE_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/finance" element={<FinanceDashboardPage />} />
            <Route path="/imports/finance" element={<FinanceImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['REGISTRAR', 'ADMINISTRATOR']} />}>
            <Route path="/registrar" element={<RegistrarDashboardPage />} />
            <Route path="/imports/students" element={<StudentImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['ADMINISTRATOR']} />}>
            <Route path="/administration/users" element={<UserManagementPage />} />
            <Route path="/administration/workflow" element={<PlaceholderPage title="Workflow Configuration" />} />
            <Route path="/administration/departments" element={<PlaceholderPage title="Department Management" />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['INTERNAL_AUDITOR', 'ADMINISTRATOR']} />}>
            <Route path="/audit" element={<AuditDashboardPage />} />
          </Route>

          <Route path="/reports" element={<PlaceholderPage title="Reports" />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/settings" element={<UserProfilePage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\app\App.tsx" -Content $Content_frontend_src_app_App_tsx

$Content_frontend_src_app_AppLayout_tsx = @'
import { useEffect, useState } from 'react';
import { Outlet, useNavigate, Link as RouterLink } from 'react-router-dom';
import {
  AppBar, Toolbar, Typography, IconButton, Drawer, List, ListItemButton,
  ListItemIcon, ListItemText, Box, Menu, MenuItem, Avatar, Badge,
} from '@mui/material';
import MenuIcon from '@mui/icons-material/Menu';
import DashboardIcon from '@mui/icons-material/Dashboard';
import AssignmentIcon from '@mui/icons-material/Assignment';
import NotificationsIcon from '@mui/icons-material/Notifications';
import BarChartIcon from '@mui/icons-material/BarChart';
import SettingsIcon from '@mui/icons-material/Settings';
import LogoutIcon from '@mui/icons-material/Logout';
import { useAppDispatch, useAppSelector } from '@/hooks/redux';
import { logout } from '@/authentication/authSlice';
import { notificationService } from '@/services/notificationService';

const DRAWER_WIDTH = 240;

export default function AppLayout() {
  const [drawerOpen, setDrawerOpen] = useState(true);
  const [anchorEl, setAnchorEl] = useState<null | HTMLElement>(null);
  const [unreadCount, setUnreadCount] = useState(0);
  const user = useAppSelector((state) => state.auth.user);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  useEffect(() => {
    let cancelled = false;
    const loadUnreadCount = () => {
      notificationService
        .getUnreadCount()
        .then((count) => { if (!cancelled) setUnreadCount(count); })
        .catch(() => { /* non-fatal: header badge simply stays at last known value */ });
    };
    loadUnreadCount();
    const interval = setInterval(loadUnreadCount, 60000);
    return () => { cancelled = true; clearInterval(interval); };
  }, []);

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  const navItems = [
    { label: 'Dashboard', icon: <DashboardIcon />, to: '/dashboard', roles: null },
    { label: 'My Clearance', icon: <AssignmentIcon />, to: '/clearance', roles: ['STUDENT'] },
    { label: 'Department Queue', icon: <AssignmentIcon />, to: '/department', roles: ['DEPARTMENT_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Finance Queue', icon: <AssignmentIcon />, to: '/finance', roles: ['FINANCE_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Registrar Queue', icon: <AssignmentIcon />, to: '/registrar', roles: ['REGISTRAR', 'ADMINISTRATOR'] },
    { label: 'Import Students', icon: <AssignmentIcon />, to: '/imports/students', roles: ['REGISTRAR', 'ADMINISTRATOR'] },
    { label: 'Import Finance', icon: <AssignmentIcon />, to: '/imports/finance', roles: ['FINANCE_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Reports', icon: <BarChartIcon />, to: '/reports', roles: ['REGISTRAR', 'FINANCE_OFFICER', 'DEPARTMENT_OFFICER', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'] },
    { label: 'Users', icon: <SettingsIcon />, to: '/administration/users', roles: ['ADMINISTRATOR'] },
    { label: 'Audit Log', icon: <SettingsIcon />, to: '/audit', roles: ['INTERNAL_AUDITOR', 'ADMINISTRATOR'] },
    { label: 'Notifications', icon: <NotificationsIcon />, to: '/notifications', roles: null },
    { label: 'My Profile', icon: <SettingsIcon />, to: '/settings', roles: null },
  ].filter((item) => !item.roles || item.roles.some((r) => user?.roles.includes(r)));

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar position="fixed" sx={{ zIndex: (t) => t.zIndex.drawer + 1 }}>
        <Toolbar>
          <IconButton color="inherit" onClick={() => setDrawerOpen(!drawerOpen)} edge="start" sx={{ mr: 2 }}>
            <MenuIcon />
          </IconButton>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>
            UDSCMS
          </Typography>
          <IconButton color="inherit" onClick={() => navigate('/notifications')}>
            <Badge color="warning" badgeContent={unreadCount} max={99}>
              <NotificationsIcon />
            </Badge>
          </IconButton>
          <IconButton onClick={(e) => setAnchorEl(e.currentTarget)} sx={{ ml: 1 }}>
            <Avatar sx={{ width: 32, height: 32, bgcolor: 'secondary.main' }}>
              {user?.name?.charAt(0) ?? 'U'}
            </Avatar>
          </IconButton>
          <Menu anchorEl={anchorEl} open={!!anchorEl} onClose={() => setAnchorEl(null)}>
            <MenuItem disabled>{user?.name}</MenuItem>
            <MenuItem onClick={handleLogout}>
              <LogoutIcon fontSize="small" sx={{ mr: 1 }} /> Logout
            </MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>

      <Drawer
        variant="persistent"
        open={drawerOpen}
        sx={{ width: drawerOpen ? DRAWER_WIDTH : 0, flexShrink: 0,
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' } }}
      >
        <Toolbar />
        <List>
          {navItems.map((item) => (
            <ListItemButton key={item.to} component={RouterLink} to={item.to}>
              <ListItemIcon>{item.icon}</ListItemIcon>
              <ListItemText primary={item.label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>

      <Box component="main" sx={{ flexGrow: 1, p: 3 }}>
        <Toolbar />
        <Outlet />
      </Box>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\app\AppLayout.tsx" -Content $Content_frontend_src_app_AppLayout_tsx

Write-Host ""
Write-Host "================================================================" -ForegroundColor Green
Write-Host " UDSCMS Notifications Module frontend scaffold complete." -ForegroundColor Green
Write-Host " Backend reused unchanged (Notification entity/repository/service/controller already existed)." -ForegroundColor Green
Write-Host " Files written:" -ForegroundColor Green
Write-Host "   - frontend/src/types/notification.ts (new)" -ForegroundColor Green
Write-Host "   - frontend/src/services/notificationService.ts (new)" -ForegroundColor Green
Write-Host "   - frontend/src/pages/NotificationsPage.tsx (new)" -ForegroundColor Green
Write-Host "   - frontend/src/app/App.tsx (updated)" -ForegroundColor Green
Write-Host "   - frontend/src/app/AppLayout.tsx (updated)" -ForegroundColor Green
if (Test-Path -Path $BackupDir) {
    Write-Host " Backups of replaced files saved to: $BackupDir" -ForegroundColor Green
}
Write-Host "================================================================" -ForegroundColor Green
