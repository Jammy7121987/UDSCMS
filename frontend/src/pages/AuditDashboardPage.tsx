import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  TextField, Stack, Button, CircularProgress, Chip,
} from '@mui/material';
import { apiClient } from '@/services/apiClient';
import { PageResponse } from '@/types/workflows';

interface AuditLog {
  auditId: string;
  userId: string | null;
  module: string;
  action: string;
  entityName: string | null;
  recordId: string | null;
  ipAddress: string | null;
  actionDate: string;
}

export default function AuditDashboardPage() {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [action, setAction] = useState('');
  const [module, setModule] = useState('');

  const loadLogs = useCallback(() => {
    setLoading(true);
    apiClient
      .get<PageResponse<AuditLog>>('/audit', {
        params: { action: action || undefined, module: module || undefined, size: 50 },
      })
      .then((res) => setLogs(res.data.content))
      .finally(() => setLoading(false));
  }, [action, module]);

  useEffect(() => { loadLogs(); }, [loadLogs]);

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Audit Log
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Every login, approval, import, and configuration change (FR-068..FR-073)
      </Typography>

      <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
        <TextField label="Module" value={module} onChange={(e) => setModule(e.target.value)} size="small" />
        <TextField label="Action" value={action} onChange={(e) => setAction(e.target.value)} size="small" />
        <Button variant="outlined" onClick={loadLogs}>Search</Button>
      </Stack>

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Timestamp</TableCell>
                <TableCell>Module</TableCell>
                <TableCell>Action</TableCell>
                <TableCell>Entity</TableCell>
                <TableCell>IP Address</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {logs.length === 0 && (
                <TableRow><TableCell colSpan={5} align="center">No matching audit records.</TableCell></TableRow>
              )}
              {logs.map((log) => (
                <TableRow key={log.auditId} hover>
                  <TableCell>{new Date(log.actionDate).toLocaleString()}</TableCell>
                  <TableCell><Chip size="small" label={log.module} /></TableCell>
                  <TableCell>{log.action}</TableCell>
                  <TableCell>{log.entityName ?? '—'}</TableCell>
                  <TableCell>{log.ipAddress ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </Paper>
    </Box>
  );
}
