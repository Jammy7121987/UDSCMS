import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Checkbox, Button, Stack, Chip, CircularProgress, Alert, Toolbar,
} from '@mui/material';
import { departmentService } from '@/services/departmentService';
import { WorkflowTaskResponse } from '@/types/workflows';
import DecisionDialog from '@/components/DecisionDialog';

const statusColor = (status: string): 'success' | 'error' | 'warning' | 'default' => {
  if (status === 'APPROVED') return 'success';
  if (status === 'REJECTED') return 'error';
  if (status === 'PENDING') return 'warning';
  return 'default';
};

/**
 * SCR-005 Department Dashboard / SCR-006 Department Review.
 * Displays pending clearance tasks assigned to the logged-in officer's
 * department (DEP-001) with single and bulk approve/reject actions
 * (DEP-003..DEP-006). All API calls go through departmentService — this
 * component holds no request/response wiring itself.
 */
export default function DepartmentDashboardPage() {
  const [tasks, setTasks] = useState<WorkflowTaskResponse[]>([]);
  const [selected, setSelected] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogAction, setDialogAction] = useState<'APPROVED' | 'REJECTED' | null>(null);
  const [dialogTaskId, setDialogTaskId] = useState<string | null>(null); // null => bulk action
  const [submitting, setSubmitting] = useState(false);

  const loadTasks = useCallback(() => {
    setLoading(true);
    setError(null);
    departmentService
      .getPendingTasks()
      .then((page) => setTasks(page.content))
      .catch(() => setError('Unable to load pending department tasks.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadTasks();
  }, [loadTasks]);

  const toggleSelected = (taskId: string) => {
    setSelected((prev) => (prev.includes(taskId) ? prev.filter((id) => id !== taskId) : [...prev, taskId]));
  };

  const toggleSelectAll = () => {
    setSelected(selected.length === tasks.length ? [] : tasks.map((t) => t.taskId));
  };

  const openSingleDialog = (taskId: string, action: 'APPROVED' | 'REJECTED') => {
    setDialogTaskId(taskId);
    setDialogAction(action);
    setDialogOpen(true);
  };

  const openBulkDialog = (action: 'APPROVED' | 'REJECTED') => {
    setDialogTaskId(null);
    setDialogAction(action);
    setDialogOpen(true);
  };

  const handleConfirm = async (remarks: string) => {
    setSubmitting(true);
    try {
      if (dialogTaskId) {
        if (dialogAction === 'APPROVED') {
          await departmentService.approveTask(dialogTaskId, { remarks });
        } else {
          await departmentService.rejectTask(dialogTaskId, { remarks });
        }
      } else if (dialogAction === 'APPROVED') {
        await departmentService.bulkApproveTasks({ taskIds: selected, remarks });
        setSelected([]);
      } else {
        await departmentService.bulkRejectTasks({ taskIds: selected, remarks });
        setSelected([]);
      }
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
        Department Dashboard
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Pending clearance tasks assigned to your department
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper>
        <Toolbar sx={{ justifyContent: 'space-between' }}>
          <Typography variant="subtitle1">{selected.length} selected</Typography>
          <Stack direction="row" spacing={1}>
            <Button
              variant="contained"
              color="success"
              disabled={selected.length === 0}
              onClick={() => openBulkDialog('APPROVED')}
            >
              Bulk Approve
            </Button>
            <Button
              variant="outlined"
              color="error"
              disabled={selected.length === 0}
              onClick={() => openBulkDialog('REJECTED')}
            >
              Bulk Reject
            </Button>
          </Stack>
        </Toolbar>

        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table>
            <TableHead>
              <TableRow>
                <TableCell padding="checkbox">
                  <Checkbox
                    checked={tasks.length > 0 && selected.length === tasks.length}
                    indeterminate={selected.length > 0 && selected.length < tasks.length}
                    onChange={toggleSelectAll}
                  />
                </TableCell>
                <TableCell>Student</TableCell>
                <TableCell>Programme</TableCell>
                <TableCell>Submitted</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {tasks.length === 0 && (
                <TableRow><TableCell colSpan={6} align="center">No pending tasks.</TableCell></TableRow>
              )}
              {tasks.map((task) => (
                <TableRow key={task.taskId} hover selected={selected.includes(task.taskId)}>
                  <TableCell padding="checkbox">
                    <Checkbox checked={selected.includes(task.taskId)} onChange={() => toggleSelected(task.taskId)} />
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2">{task.studentName}</Typography>
                    <Typography variant="caption" color="text.secondary">{task.registrationNumber}</Typography>
                  </TableCell>
                  <TableCell>{task.programmeName}</TableCell>
                  <TableCell>{new Date(task.assignedDate).toLocaleDateString()}</TableCell>
                  <TableCell><Chip size="small" label={task.status} color={statusColor(task.status)} /></TableCell>
                  <TableCell align="right">
                    <Button size="small" color="success" onClick={() => openSingleDialog(task.taskId, 'APPROVED')}>
                      Approve
                    </Button>
                    <Button size="small" color="error" onClick={() => openSingleDialog(task.taskId, 'REJECTED')}>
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
