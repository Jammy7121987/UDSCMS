import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert,
} from '@mui/material';
import { apiClient } from '@/services/apiClient';
import { WorkflowTaskResponse, PageResponse } from '@/types/workflows';
import DecisionDialog from '@/components/DecisionDialog';

export default function RegistrarDashboardPage() {
  const [tasks, setTasks] = useState<WorkflowTaskResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogAction, setDialogAction] = useState<'APPROVED' | 'REJECTED' | null>(null);
  const [dialogTaskId, setDialogTaskId] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const loadTasks = useCallback(() => {
    setLoading(true);
    setError(null);
    apiClient
      .get<PageResponse<WorkflowTaskResponse>>('/registrar/tasks', { params: { size: 50 } })
      .then((res) => setTasks(res.data.content))
      .catch(() => setError('Unable to load pending registrar approvals.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { loadTasks(); }, [loadTasks]);

  const openDialog = (taskId: string, action: 'APPROVED' | 'REJECTED') => {
    setDialogTaskId(taskId);
    setDialogAction(action);
    setDialogOpen(true);
    setInfo(null);
  };

  const handleConfirm = async (remarks: string) => {
    if (!dialogTaskId) return;
    setSubmitting(true);
    try {
      const endpoint = dialogAction === 'APPROVED' ? 'approve' : 'reject';
      const { data } = await apiClient.post(`/registrar/tasks/${dialogTaskId}/${endpoint}`, { remarks });
      setDialogOpen(false);
      if (dialogAction === 'APPROVED' && data?.certificateNumber) {
        setInfo(`Certificate ${data.certificateNumber} generated successfully.`);
      }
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
        Registrar Dashboard
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Students awaiting final clearance approval
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {info && <Alert severity="success" sx={{ mb: 2 }}>{info}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Student</TableCell>
                <TableCell>Programme</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {tasks.length === 0 && (
                <TableRow><TableCell colSpan={4} align="center">No pending final approvals.</TableCell></TableRow>
              )}
              {tasks.map((task) => (
                <TableRow key={task.taskId} hover>
                  <TableCell>
                    <Typography variant="body2">{task.studentName}</Typography>
                    <Typography variant="caption" color="text.secondary">{task.registrationNumber}</Typography>
                  </TableCell>
                  <TableCell>{task.programmeName}</TableCell>
                  <TableCell><Chip size="small" label={task.status} /></TableCell>
                  <TableCell align="right">
                    <Button size="small" color="success" onClick={() => openDialog(task.taskId, 'APPROVED')}>
                      Approve &amp; Issue Certificate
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

      <Typography variant="caption" color="text.secondary" sx={{ mt: 2, display: 'block' }}>
        Once a certificate is issued, students can download it from their Clearance Status page.
      </Typography>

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
