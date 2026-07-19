import { Paper, Typography } from '@mui/material';

export default function NotificationsPage() {
  return (
    <Paper sx={{ p: 3 }}>
      <Typography variant="h4" gutterBottom>
        Notifications
      </Typography>

      <Typography color="text.secondary">
        Notification Center
      </Typography>
    </Paper>
  );
}