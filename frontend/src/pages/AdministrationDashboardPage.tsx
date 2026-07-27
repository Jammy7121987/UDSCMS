import { Box, Typography, Grid, Card, CardActionArea, CardContent, Stack } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import PeopleIcon from '@mui/icons-material/People';
import AdminPanelSettingsIcon from '@mui/icons-material/AdminPanelSettings';
import VpnKeyIcon from '@mui/icons-material/VpnKey';
import ApartmentIcon from '@mui/icons-material/Apartment';
import AccountBalanceIcon from '@mui/icons-material/AccountBalance';
import SchoolIcon from '@mui/icons-material/School';
import AccountTreeIcon from '@mui/icons-material/AccountTree';

const cards = [
  { title: 'Users', description: 'Manage user accounts and role assignments', icon: <PeopleIcon fontSize="large" />, to: '/administration/users' },
  { title: 'Roles', description: 'Manage roles and their assigned permissions', icon: <AdminPanelSettingsIcon fontSize="large" />, to: '/administration/roles' },
  { title: 'Permissions', description: 'Manage the underlying permission catalogue', icon: <VpnKeyIcon fontSize="large" />, to: '/administration/permissions' },
  { title: 'Schools', description: "Manage the university's schools", icon: <AccountBalanceIcon fontSize="large" />, to: '/administration/schools' },
  { title: 'Departments', description: 'Manage departments and their parent school', icon: <ApartmentIcon fontSize="large" />, to: '/administration/departments' },
  { title: 'Programmes', description: 'Manage academic programmes', icon: <SchoolIcon fontSize="large" />, to: '/administration/programmes' },
  { title: 'Workflow', description: 'Configure clearance workflow definitions', icon: <AccountTreeIcon fontSize="large" />, to: '/administration/workflow' },
];

export default function AdministrationDashboardPage() {
  const navigate = useNavigate();

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Administration
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        SCR-012 â€” configure users, access control, and the academic organizational structure
      </Typography>

      <Grid container spacing={2}>
        {cards.map((card) => (
          <Grid item xs={12} sm={6} md={4} key={card.to}>
            <Card>
              <CardActionArea onClick={() => navigate(card.to)}>
                <CardContent>
                  <Stack direction="row" spacing={2} alignItems="center" sx={{ mb: 1 }}>
                    <Box sx={{ color: 'primary.main' }}>{card.icon}</Box>
                    <Typography variant="h6">{card.title}</Typography>
                  </Stack>
                  <Typography variant="body2" color="text.secondary">
                    {card.description}
                  </Typography>
                </CardContent>
              </CardActionArea>
            </Card>
          </Grid>
        ))}
      </Grid>
    </Box>
  );
}