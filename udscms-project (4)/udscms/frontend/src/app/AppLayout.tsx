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
import AdminPanelSettingsIcon from '@mui/icons-material/AdminPanelSettings';
import PeopleIcon from '@mui/icons-material/People';
import VpnKeyIcon from '@mui/icons-material/VpnKey';
import AccountBalanceIcon from '@mui/icons-material/AccountBalance';
import ApartmentIcon from '@mui/icons-material/Apartment';
import SchoolIcon from '@mui/icons-material/School';
import { useAppDispatch, useAppSelector } from '@/hooks/redux';
import { logout } from '@/authentication/authSlice';
import { notificationService } from '@/services/notificationService';

const DRAWER_WIDTH = 260;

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
    { label: 'Administration', icon: <AdminPanelSettingsIcon />, to: '/administration', roles: ['ADMINISTRATOR'] },
    { label: 'Users', icon: <PeopleIcon />, to: '/administration/users', roles: ['ADMINISTRATOR'] },
    { label: 'Roles', icon: <AdminPanelSettingsIcon />, to: '/administration/roles', roles: ['ADMINISTRATOR'] },
    { label: 'Permissions', icon: <VpnKeyIcon />, to: '/administration/permissions', roles: ['ADMINISTRATOR'] },
    { label: 'Schools', icon: <AccountBalanceIcon />, to: '/administration/schools', roles: ['ADMINISTRATOR'] },
    { label: 'Departments', icon: <ApartmentIcon />, to: '/administration/departments', roles: ['ADMINISTRATOR'] },
    { label: 'Programmes', icon: <SchoolIcon />, to: '/administration/programmes', roles: ['ADMINISTRATOR'] },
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
