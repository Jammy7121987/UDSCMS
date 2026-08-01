import { useState } from 'react';
import {
  Box, Paper, TextField, Button, Typography, Alert, Stack, LinearProgress, Chip,
} from '@mui/material';
import { apiClient } from '@/services/apiClient';

interface ClearanceStatus {
  requestId: string;
  registrationNumber: string;
  studentName: string;
  currentState: string;
  progress: number;
  status: string;
  tasks: { departmentName: string; stepStatus: string; remarks: string | null }[];
}

const statusColor = (status: string) => {
  if (status === 'APPROVED') return 'success';
  if (status === 'REJECTED') return 'error';
  return 'warning';
};

export default function ClearancePage() {
  const [registrationNumber, setRegistrationNumber] = useState('');
  const [status, setStatus] = useState<ClearanceStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const submit = async () => {
    setError(null);
    setLoading(true);
    try {
      const { data } = await apiClient.post('/clearance-requests', { registrationNumber });
      const statusRes = await apiClient.get<ClearanceStatus>(`/clearance-requests/${data.requestId}`);
      setStatus(statusRes.data);
    } catch (err: any) {
      setError(err?.response?.data?.message ?? 'Unable to submit clearance request.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Box maxWidth={640}>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Clearance Request
      </Typography>

      <Paper sx={{ p: 3, mb: 3 }}>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            label="Registration Number"
            value={registrationNumber}
            onChange={(e) => setRegistrationNumber(e.target.value)}
            fullWidth
          />
          <Button variant="contained" onClick={submit} disabled={loading || !registrationNumber}>
            Submit Clearance Request
          </Button>
        </Stack>
      </Paper>

      {status && (
        <Paper sx={{ p: 3 }}>
          <Typography variant="h6">{status.studentName}</Typography>
          <Typography variant="body2" color="text.secondary" gutterBottom>
            {status.registrationNumber} · {status.currentState}
          </Typography>
          <LinearProgress variant="determinate" value={status.progress} sx={{ my: 2, height: 8, borderRadius: 4 }} />
          <Stack spacing={1}>
            {status.tasks.map((task, idx) => (
              <Stack key={idx} direction="row" justifyContent="space-between" alignItems="center">
                <Typography variant="body2">{task.departmentName}</Typography>
                <Chip label={task.stepStatus} color={statusColor(task.stepStatus) as any} size="small" />
              </Stack>
            ))}
          </Stack>
          {status.currentState === 'CLEARED' && (
            <Button
              variant="contained"
              color="success"
              sx={{ mt: 3 }}
              href={`/api/v1/certificates/${status.requestId}`}
              target="_blank"
            >
              Download Clearance Certificate
            </Button>
          )}
        </Paper>
      )}
    </Box>
  );
}
