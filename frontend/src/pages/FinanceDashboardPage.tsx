import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert,
} from '@mui/material';
import { apiClient } from '@/services/apiClient';
import { PageResponse } from '@/types/workflows';
import DecisionDialog from '@/components/DecisionDialog';

interface FinanceTaskResponse {
  taskId: string;
  registrationNumber: string;
  studentName: string;
  outstandingBalance: number;
  currency: string;
  status: string;
  assignedDate: string;
}

export default function FinanceDashboardPage() {
  const [tasks, setTasks] = useState<FinanceTaskResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogAction, setDialogAction] = useState<'APPROVED' | 'REJECTED' | null>(null);
  const [dialogTaskId, setDialogTaskId] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const loadTasks = useCallback(() => {
    setLoading(true);
    setError(null);
    apiClient
      .get<PageResponse<FinanceTaskResponse>>('/finance/tasks', { params: { size: 50 } })
      .then((res) => setTasks(res.data.content))
      .catch(() => setError('Unable to load the finance queue.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { loadTasks(); }, [loadTasks]);

  const openDialog = (taskId: string, action: 'APPROVED' | 'REJECTED') => {
    setDialogTaskId(taskId);
    setDialogAction(action);
    setDialogOpen(true);
  };

  const handleConfirm = async (remarks: string) => {
    if (!dialogTaskId) return;
    setSubmitting(true);
    try {
      const endpoint = dialogAction === 'APPROVED' ? 'approve' : 'reject';
      await apiClient.post(`/finance/tasks/${dialogTaskId}/${endpoint}`, { remarks });
      setDialogOpen(false);
      loadTasks();
    } catch {
      setError('Unable to process the decision. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Finance Dashboard
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Requests awaiting financial clearance
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Student</TableCell>
                <TableCell>Outstanding Balance</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {tasks.length === 0 && (
                <TableRow><TableCell colSpan={4} align="center">No pending finance reviews.</TableCell></TableRow>
              )}
              {tasks.map((task) => (
                <TableRow key={task.taskId} hover>
                  <TableCell>
                    <Typography variant="body2">{task.studentName}</Typography>
                    <Typography variant="caption" color="text.secondary">{task.registrationNumber}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={`${task.currency} ${task.outstandingBalance.toLocaleString()}`}
                      color={task.outstandingBalance > 0 ? 'error' : 'success'}
                      size="small"
                    />
                  </TableCell>
                  <TableCell>{task.status}</TableCell>
                  <TableCell align="right">
                    <Button size="small" color="success" onClick={() => openDialog(task.taskId, 'APPROVED')}>
                      Approve
                    </Button>
                    <Button size="small" color="error" onClick={() => openDialog(task.taskId, 'REJECTED')}>
                      Reject
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </Paper>

      <DecisionDialog
        open={dialogOpen}
        action={dialogAction}
        onClose={() => setDialogOpen(false)}
        onConfirm={handleConfirm}
        submitting={submitting}
      />
    </Box>
  );
}
