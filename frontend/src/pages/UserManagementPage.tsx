import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, Stack, MenuItem, Select, OutlinedInput, Checkbox,
  ListItemText, InputLabel, FormControl, IconButton, Tooltip, TablePagination,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import LockResetIcon from '@mui/icons-material/LockReset';
import BlockIcon from '@mui/icons-material/Block';
import { userAdminService } from '@/services/userAdminService';
import { UserResponse } from '@/types/administration';

const ALL_ROLES = ['STUDENT', 'DEPARTMENT_OFFICER', 'FINANCE_OFFICER', 'REGISTRAR', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'];

export default function UserManagementPage() {
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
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
    userAdminService
      .searchUsers(search || undefined, page, rowsPerPage)
      .then((res) => {
        setUsers(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load users.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { loadUsers(); }, [loadUsers]);

  const resetForm = () => {
    setUsername(''); setFullName(''); setEmail(''); setRoles([]);
  };

  const handleCreate = async () => {
    setSubmitting(true);
    setError(null);
    try {
      await userAdminService.createUser({ username, fullName, email, roles });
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
    await userAdminService.deactivateUser(id);
    loadUsers();
  };

  const handleResetPassword = async (id: string) => {
    const res = await userAdminService.resetPassword(id);
    setTempPassword(res.temporaryPassword);
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>User Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-061, FR-062, FR-067, SCR-013</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setDialogOpen(true)}>
          Add User
        </Button>
      </Stack>

      <TextField
        label="Search users"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {tempPassword && (
        <Alert severity="info" sx={{ mb: 2 }} onClose={() => setTempPassword(null)}>
          Temporary password: <strong>{tempPassword}</strong> â€” share this securely with the user.
        </Alert>
      )}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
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
                {users.length === 0 && (
                  <TableRow><TableCell colSpan={7} align="center">No users found.</TableCell></TableRow>
                )}
                {users.map((u) => (
                  <TableRow key={u.id} hover>
                    <TableCell>{u.username}</TableCell>
                    <TableCell>{u.fullName}</TableCell>
                    <TableCell>{u.email}</TableCell>
                    <TableCell>{u.departmentName ?? 'â€”'}</TableCell>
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
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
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