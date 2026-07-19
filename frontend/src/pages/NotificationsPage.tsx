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