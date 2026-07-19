# update_scaffold.ps1
# UDSCMS - Notifications Module completion script
# Project root: E:\UDSCMS
#
# Behavior:
#   - Files that do not exist yet are created (missing scaffolds only).
#   - Files that already exist and already contain the required capability
#     (checked via a unique marker string) are left completely untouched.
#   - Two files (NotificationService.java, NotificationsPage.tsx) already
#     exist but were missing a specific required capability (audit logging
#     on read/delete; pagination controls). For those two only, if the
#     marker is absent, the existing file is backed up (timestamped) and
#     replaced with the complete corrected version. No other files are
#     ever overwritten.
#   - NOTE ON "AUTOMATIC REPAIR": a static script cannot analyze a compiler
#     error and rewrite source code - that requires a human or an AI
#     assistant in the loop. This script builds, reports pass/fail clearly,
#     retries once in case of a transient failure (e.g. dependency
#     download hiccup), and then stops if still failing. It will not loop
#     forever and will not fabricate a fix it cannot actually perform.

$ErrorActionPreference = "Stop"

$ProjectRoot = "E:\UDSCMS"
if (-not (Test-Path -Path $ProjectRoot)) {
    Write-Host "Project root not found: $ProjectRoot" -ForegroundColor Red
    exit 1
}
Set-Location $ProjectRoot

$BackupDir = Join-Path $ProjectRoot ("_backup_" + (Get-Date -Format "yyyyMMdd_HHmmss"))

function Write-IfMissing {
    param(
        [string]$RelativePath,
        [string]$Content
    )
    $FullPath = Join-Path $ProjectRoot $RelativePath
    if (Test-Path -Path $FullPath) {
        Write-Host "SKIP (already exists): $RelativePath"
        return
    }
    $Dir = Split-Path -Path $FullPath -Parent
    if (-not (Test-Path -Path $Dir)) {
        New-Item -ItemType Directory -Path $Dir -Force | Out-Null
        Write-Host "Created folder: $Dir"
    }
    $Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($FullPath, $Content, $Utf8NoBom)
    Write-Host "CREATED (was missing): $RelativePath" -ForegroundColor Cyan
}

function Write-IfMarkerAbsent {
    param(
        [string]$RelativePath,
        [string]$Content,
        [string]$Marker
    )
    $FullPath = Join-Path $ProjectRoot $RelativePath

    if (Test-Path -Path $FullPath) {
        $Existing = Get-Content -Path $FullPath -Raw
        if ($Existing -like "*$Marker*") {
            Write-Host "SKIP (capability already present): $RelativePath"
            return
        }
        if (-not (Test-Path -Path $BackupDir)) {
            New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
        }
        $BackupTarget = Join-Path $BackupDir $RelativePath
        $BackupTargetDir = Split-Path -Path $BackupTarget -Parent
        if (-not (Test-Path -Path $BackupTargetDir)) {
            New-Item -ItemType Directory -Path $BackupTargetDir -Force | Out-Null
        }
        Copy-Item -Path $FullPath -Destination $BackupTarget -Force
        Write-Host "BACKED UP (missing required capability, will update): $RelativePath -> $BackupTarget" -ForegroundColor Yellow
    } else {
        $Dir = Split-Path -Path $FullPath -Parent
        if (-not (Test-Path -Path $Dir)) {
            New-Item -ItemType Directory -Path $Dir -Force | Out-Null
            Write-Host "Created folder: $Dir"
        }
    }

    $Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($FullPath, $Content, $Utf8NoBom)
    Write-Host "UPDATED: $RelativePath" -ForegroundColor Cyan
}

$Content_backend_src_main_java_ke_university_udscms_notification_entity_Notification_java = @'
package ke.university.udscms.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * In-system notification (UDSCMS-010 Section 12, FR-052).
 */
@Entity
@Table(name = "NOTIFICATION")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @Column(name = "notificationid")
    private UUID notificationId;

    @Column(name = "userid", nullable = false)
    private UUID userId;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "readstatus")
    private Boolean readStatus = false;

    @Column(name = "sentdate")
    private LocalDateTime sentDate;

    @PrePersist
    public void prePersist() {
        if (notificationId == null) {
            notificationId = UUID.randomUUID();
        }
        if (sentDate == null) {
            sentDate = LocalDateTime.now();
        }
    }
}
'@
Write-IfMissing -RelativePath "backend\src\main\java\ke\university\udscms\notification\entity\Notification.java" -Content $Content_backend_src_main_java_ke_university_udscms_notification_entity_Notification_java

$Content_backend_src_main_java_ke_university_udscms_notification_repository_NotificationRepository_java = @'
package ke.university.udscms.notification.repository;

import ke.university.udscms.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByUserIdOrderBySentDateDesc(UUID userId, Pageable pageable);
    long countByUserIdAndReadStatusFalse(UUID userId);
}
'@
Write-IfMissing -RelativePath "backend\src\main\java\ke\university\udscms\notification\repository\NotificationRepository.java" -Content $Content_backend_src_main_java_ke_university_udscms_notification_repository_NotificationRepository_java

$Content_backend_src_main_java_ke_university_udscms_notification_controller_NotificationController_java = @'
package ke.university.udscms.notification.controller;

import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.notification.entity.Notification;
import ke.university.udscms.notification.repository.NotificationRepository;
import ke.university.udscms.notification.service.NotificationService;
import ke.university.udscms.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * UDSCMS-009 Section 14 — Notification API.
 */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    public NotificationController(NotificationRepository notificationRepository, NotificationService notificationService) {
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<Notification>> list(Pageable pageable) {
        UUID userId = CurrentUser.getCurrentUserId();
        return ResponseEntity.ok(PageResponse.from(notificationRepository.findByUserIdOrderBySentDateDesc(userId, pageable)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Long> unreadCount() {
        return ResponseEntity.ok(notificationRepository.countByUserIdAndReadStatusFalse(CurrentUser.getCurrentUserId()));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable UUID id) {
        notificationService.markRead(id, CurrentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        notificationService.delete(id, CurrentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
'@
Write-IfMissing -RelativePath "backend\src\main\java\ke\university\udscms\notification\controller\NotificationController.java" -Content $Content_backend_src_main_java_ke_university_udscms_notification_controller_NotificationController_java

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
Write-IfMissing -RelativePath "frontend\src\types\notification.ts" -Content $Content_frontend_src_types_notification_ts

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
Write-IfMissing -RelativePath "frontend\src\services\notificationService.ts" -Content $Content_frontend_src_services_notificationService_ts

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
Write-IfMissing -RelativePath "frontend\src\app\App.tsx" -Content $Content_frontend_src_app_App_tsx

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
Write-IfMissing -RelativePath "frontend\src\app\AppLayout.tsx" -Content $Content_frontend_src_app_AppLayout_tsx

$Content_backend_src_main_java_ke_university_udscms_notification_service_NotificationService_java = @'
package ke.university.udscms.notification.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.notification.entity.Notification;
import ke.university.udscms.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * SUC-005 "Send Notification" (UDSCMS-004 architect's review). Implements
 * FR-051 (email), FR-052 (in-app), and the workflow notification events
 * catalogued in UDSCMS-008 Section 16. Email failures are retried and
 * logged rather than failing the triggering business transaction
 * (UDSCMS-008 Section 19 "Notification failure: Retry and log failure").
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserAccountRepository userAccountRepository;
    private final JavaMailSender mailSender;
    private final AuditService auditService;

    public NotificationService(NotificationRepository notificationRepository,
                                UserAccountRepository userAccountRepository,
                                JavaMailSender mailSender,
                                AuditService auditService) {
        this.notificationRepository = notificationRepository;
        this.userAccountRepository = userAccountRepository;
        this.mailSender = mailSender;
        this.auditService = auditService;
    }

    @Transactional
    public void notifyUser(UUID userId, String subject, String message) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setSubject(subject);
        notification.setMessage(message);
        notificationRepository.save(notification);

        sendEmailAsync(userId, subject, message);
    }

    @Async
    public void sendEmailAsync(UUID userId, String subject, String message) {
        userAccountRepository.findById(userId).ifPresent(user -> sendEmail(user, subject, message));
    }

    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
    protected void sendEmail(UserAccount user, String subject, String message) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(user.getEmail());
            mail.setSubject(subject);
            mail.setText(message);
            mailSender.send(mail);
        } catch (Exception e) {
            log.warn("Failed to send email notification to {} (will retry): {}", user.getEmail(), e.getMessage());
            throw e;
        }
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setReadStatus(true);
                notificationRepository.save(n);
                auditService.record("NOTIFICATION", "NOTIFICATION_READ", "NOTIFICATION", notificationId);
            }
        });
    }

    @Transactional
    public void delete(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                notificationRepository.deleteById(notificationId);
                auditService.record("NOTIFICATION", "NOTIFICATION_DELETED", "NOTIFICATION", notificationId);
            }
        });
    }
}
'@
Write-IfMarkerAbsent -RelativePath "backend\src\main\java\ke\university\udscms\notification\service\NotificationService.java" -Content $Content_backend_src_main_java_ke_university_udscms_notification_service_NotificationService_java -Marker 'auditService.record("NOTIFICATION"'

$Content_frontend_src_pages_NotificationsPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, List, ListItem, ListItemText, ListItemSecondaryAction,
  IconButton, Chip, CircularProgress, Alert, Stack, Button, Divider, Pagination,
} from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import MarkEmailReadIcon from '@mui/icons-material/MarkEmailRead';
import DeleteIcon from '@mui/icons-material/Delete';
import { notificationService } from '@/services/notificationService';
import { NotificationItem } from '@/types/notification';

const PAGE_SIZE = 10;

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback((targetPage: number) => {
    setLoading(true);
    setError(null);
    notificationService
      .getNotifications(targetPage, PAGE_SIZE)
      .then((res) => {
        setNotifications(res.content);
        setTotalPages(res.totalPages);
      })
      .catch(() => setError('Unable to load notifications.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(page); }, [load, page]);

  const handlePageChange = (_event: React.ChangeEvent<unknown>, value: number) => {
    setPage(value - 1);
  };

  const handleRefresh = () => load(page);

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
    <Box sx={{ maxWidth: 720, width: '100%' }}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', sm: 'center' }}
        spacing={1}
        sx={{ mb: 2 }}
      >
        <Box>
          <Typography variant="h5" fontWeight={600}>Notifications</Typography>
          <Typography variant="body2" color="text.secondary">
            {unreadCount > 0 ? `${unreadCount} unread on this page` : 'All caught up'}
          </Typography>
        </Box>
        <Stack direction="row" spacing={1}>
          <IconButton onClick={handleRefresh} disabled={loading} aria-label="Refresh notifications">
            <RefreshIcon />
          </IconButton>
          <Button variant="outlined" disabled={unreadCount === 0} onClick={handleMarkAllRead}>
            Mark all as read
          </Button>
        </Stack>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper sx={{ width: '100%' }}>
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
                <ListItem
                  sx={{
                    bgcolor: n.readStatus ? 'transparent' : 'action.hover',
                    flexWrap: 'wrap',
                  }}
                >
                  <ListItemText
                    sx={{ pr: 8 }}
                    primary={
                      <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap">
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
                      <IconButton
                        edge="end"
                        size="small"
                        onClick={() => handleMarkRead(n.notificationId)}
                        sx={{ mr: 1 }}
                        aria-label="Mark as read"
                      >
                        <MarkEmailReadIcon fontSize="small" />
                      </IconButton>
                    )}
                    <IconButton
                      edge="end"
                      size="small"
                      onClick={() => handleDelete(n.notificationId)}
                      aria-label="Delete notification"
                    >
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </ListItemSecondaryAction>
                </ListItem>
              </Box>
            ))}
          </List>
        )}

        {totalPages > 1 && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 2 }}>
            <Pagination
              count={totalPages}
              page={page + 1}
              onChange={handlePageChange}
              color="primary"
              size="small"
            />
          </Box>
        )}
      </Paper>
    </Box>
  );
}
'@
Write-IfMarkerAbsent -RelativePath "frontend\src\pages\NotificationsPage.tsx" -Content $Content_frontend_src_pages_NotificationsPage_tsx -Marker 'const PAGE_SIZE = 10;'

Write-Host ""
Write-Host "=== Scaffold pass complete. Starting backend build. ===" -ForegroundColor Green

function Invoke-BuildStep {
    param(
        [string]$StepName,
        [string]$WorkingDirectory,
        [string]$Executable,
        [string[]]$Arguments
    )

    $MaxAttempts = 2
    for ($Attempt = 1; $Attempt -le $MaxAttempts; $Attempt++) {
        Write-Host ""
        Write-Host "--- $StepName (attempt $Attempt of $MaxAttempts) ---" -ForegroundColor Cyan
        Push-Location $WorkingDirectory
        try {
            & $Executable @Arguments
            $ExitCode = $LASTEXITCODE
        } finally {
            Pop-Location
        }

        if ($ExitCode -eq 0) {
            Write-Host "$StepName SUCCEEDED." -ForegroundColor Green
            return $true
        }

        Write-Host "$StepName FAILED (exit code $ExitCode)." -ForegroundColor Red
        if ($Attempt -lt $MaxAttempts) {
            Write-Host "Retrying once in case of a transient error (e.g. dependency download)..." -ForegroundColor Yellow
            Start-Sleep -Seconds 5
        }
    }

    Write-Host ""
    Write-Host "$StepName did not succeed after $MaxAttempts attempts." -ForegroundColor Red
    Write-Host "A script cannot diagnose and rewrite source code automatically - review the compiler output above and fix the reported errors, or share it for a scoped fix." -ForegroundColor Red
    return $false
}

$BackendOk = Invoke-BuildStep -StepName "Backend build (mvn clean package -DskipTests)" `
    -WorkingDirectory (Join-Path $ProjectRoot "backend") `
    -Executable "mvn" -Arguments @("clean", "package", "-DskipTests")

if (-not $BackendOk) {
    Write-Host "Stopping: backend build did not succeed. Frontend build and git commit will not run." -ForegroundColor Red
    exit 1
}

$NpmInstallOk = Invoke-BuildStep -StepName "Frontend dependency install (npm install)" `
    -WorkingDirectory (Join-Path $ProjectRoot "frontend") `
    -Executable "npm" -Arguments @("install")

if (-not $NpmInstallOk) {
    Write-Host "Stopping: npm install did not succeed. Frontend build and git commit will not run." -ForegroundColor Red
    exit 1
}

$FrontendOk = Invoke-BuildStep -StepName "Frontend build (npm run build)" `
    -WorkingDirectory (Join-Path $ProjectRoot "frontend") `
    -Executable "npm" -Arguments @("run", "build")

if (-not $FrontendOk) {
    Write-Host "Stopping: frontend build did not succeed. git commit will not run." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "=== Both builds succeeded. Checking git status. ===" -ForegroundColor Green

Push-Location $ProjectRoot
try {
    $IsGitRepo = $false
    try {
        git rev-parse --is-inside-work-tree *> $null
        if ($LASTEXITCODE -eq 0) { $IsGitRepo = $true }
    } catch {
        $IsGitRepo = $false
    }

    if (-not $IsGitRepo) {
        Write-Host "Not a git repository - skipping commit. Run 'git init' first if you want version control." -ForegroundColor Yellow
    } else {
        git add .
        $DiffCheck = git diff --cached --quiet
        if ($LASTEXITCODE -eq 0) {
            Write-Host "No changes to commit (working tree matches last commit)." -ForegroundColor Yellow
        } else {
            git commit -m "Complete Notifications Module"
            if ($LASTEXITCODE -eq 0) {
                Write-Host "Committed: Complete Notifications Module" -ForegroundColor Green
            } else {
                Write-Host "git commit failed - review the output above." -ForegroundColor Red
            }
        }
    }
} finally {
    Pop-Location
}

Write-Host ""
Write-Host "================================================================" -ForegroundColor Green
Write-Host " UDSCMS Notifications Module: scaffold + build complete." -ForegroundColor Green
if (Test-Path -Path $BackupDir) {
    Write-Host " Backups of any replaced files saved to: $BackupDir" -ForegroundColor Green
}
Write-Host "================================================================" -ForegroundColor Green
