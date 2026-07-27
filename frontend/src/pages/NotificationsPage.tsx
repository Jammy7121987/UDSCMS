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
