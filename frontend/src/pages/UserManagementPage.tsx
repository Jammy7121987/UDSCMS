import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, Stack, MenuItem, Select, OutlinedInput, Checkbox,
  ListItemText, InputLabel, FormControl, IconButton, Tooltip,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import LockResetIcon from '@mui/icons-material/LockReset';
import BlockIcon from '@mui/icons-material/Block';
import { apiClient } from '@/services/apiClient';
import { PageResponse } from '@/types/workflow';

interface UserResponse {
  id: string;
  username: string;
  fullName: string;
  email: string;
  departmentName: string | null;
  roles: string[];
  active: boolean;
  lastLogin: string | null;
}

const ALL_ROLES = ['STUDENT', 'DEPARTMENT_OFFICER', 'FINANCE_OFFICER', 'REGISTRAR', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'];

export default function UserManagementPage() {
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tempPassword, setTempPassword] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [roles, setRoles] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);

  const loadUsers = useCallback(() => {
    setLoading(true);
    apiClient
      .get<PageResponse<UserResponse>>('/users', { params: { size: 50 } })
      .then((res) => setUsers(res.data.content))
      .catch(() => setError('Unable to load users.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { loadUsers(); }, [loadUsers]);

  const resetForm = () => {
    setUsername(''); setFullName(''); setEmail(''); setRoles([]);
  };

  const handleCreate = async () => {
    setSubmitting(true);
    setError(null);
    try {
      await apiClient.post('/users', { username, fullName, email, roles });
      setDialogOpen(false);
      resetForm();
      loadUsers();
    } catch (err: any) {
      setError(err?.response?.data?.message ?? 'Unable to create user.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async (id: string) => {
    await apiClient.patch(`/users/${id}/deactivate`);
    loadUsers();
  };

  const handleResetPassword = async (id: string) => {
    const { data } = await apiClient.post<{ temporaryPassword: string }>(`/users/${id}/reset-password`);
    setTempPassword(data.temporaryPassword);
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>User Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-061, FR-062, FR-067</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setDialogOpen(true)}>
          Add User
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {tempPassword && (
        <Alert severity="info" sx={{ mb: 2 }} onClose={() => setTempPassword(null)}>
          Temporary password: <strong>{tempPassword}</strong> — share this securely with the user.
        </Alert>
      )}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Username</TableCell>
                <TableCell>Full Name</TableCell>
                <TableCell>Email</TableCell>
                <TableCell>Department</TableCell>
                <TableCell>Roles</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {users.map((u) => (
                <TableRow key={u.id} hover>
                  <TableCell>{u.username}</TableCell>
                  <TableCell>{u.fullName}</TableCell>
                  <TableCell>{u.email}</TableCell>
                  <TableCell>{u.departmentName ?? '—'}</TableCell>
                  <TableCell>
                    {u.roles.map((r) => <Chip key={r} label={r} size="small" sx={{ mr: 0.5, mb: 0.5 }} />)}
                  </TableCell>
                  <TableCell>
                    <Chip label={u.active ? 'Active' : 'Inactive'} color={u.active ? 'success' : 'default'} size="small" />
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Reset Password">
                      <IconButton size="small" onClick={() => handleResetPassword(u.id)}>
                        <LockResetIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Deactivate">
                      <IconButton size="small" onClick={() => handleDeactivate(u.id)} disabled={!u.active}>
                        <BlockIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>Add User</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            <TextField label="Username" value={username} onChange={(e) => setUsername(e.target.value)} fullWidth />
            <TextField label="Full Name" value={fullName} onChange={(e) => setFullName(e.target.value)} fullWidth />
            <TextField label="Email" value={email} onChange={(e) => setEmail(e.target.value)} fullWidth />
            <FormControl fullWidth>
              <InputLabel>Roles</InputLabel>
              <Select
                multiple
                value={roles}
                onChange={(e) => setRoles(typeof e.target.value === 'string' ? e.target.value.split(',') : e.target.value)}
                input={<OutlinedInput label="Roles" />}
                renderValue={(selected) => (selected as string[]).join(', ')}
              >
                {ALL_ROLES.map((role) => (
                  <MenuItem key={role} value={role}>
                    <Checkbox checked={roles.includes(role)} />
                    <ListItemText primary={role} />
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleCreate}
            disabled={submitting || !username || !fullName || !email || roles.length === 0}
          >
            Create
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
