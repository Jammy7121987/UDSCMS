import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, Select, MenuItem, OutlinedInput, Checkbox, ListItemText,
  InputLabel, FormControl, IconButton, Tooltip, TablePagination,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import DeleteIcon from '@mui/icons-material/Delete';
import { roleService } from '@/services/roleService';
import { permissionService } from '@/services/permissionService';
import { PermissionResponse, RoleResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function RoleManagementPage() {
  const [roles, setRoles] = useState<RoleResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [allPermissions, setAllPermissions] = useState<PermissionResponse[]>([]);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingRole, setEditingRole] = useState<RoleResponse | null>(null);
  const [roleName, setRoleName] = useState('');
  const [description, setDescription] = useState('');
  const [permissionNames, setPermissionNames] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<RoleResponse | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    roleService
      .searchRoles(search || undefined, page, rowsPerPage)
      .then((res) => {
        setRoles(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load roles.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { permissionService.listPermissions().then(setAllPermissions); }, []);

  const openCreateDialog = () => {
    setEditingRole(null);
    setRoleName('');
    setDescription('');
    setPermissionNames([]);
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (role: RoleResponse) => {
    setEditingRole(role);
    setRoleName(role.roleName);
    setDescription(role.description ?? '');
    setPermissionNames(role.permissions);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editingRole) {
        await roleService.updateRole(editingRole.id, { roleName, description, permissionNames });
      } else {
        await roleService.createRole({ roleName, description, permissionNames });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save role.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    try {
      await roleService.deleteRole(deleteTarget.id);
      setDeleteTarget(null);
      load();
    } catch (err: any) {
      setDeleteError(err?.response?.data?.message ?? 'Unable to delete role.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Role Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-062, SCR-014</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Role
        </Button>
      </Stack>

      <TextField
        label="Search roles"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deleteError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeleteError(null)}>{deleteError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Role Name</TableCell>
                  <TableCell>Description</TableCell>
                  <TableCell>Permissions</TableCell>
                  <TableCell>Users Assigned</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {roles.length === 0 && (
                  <TableRow><TableCell colSpan={5} align="center">No roles found.</TableCell></TableRow>
                )}
                {roles.map((role) => (
                  <TableRow key={role.id} hover>
                    <TableCell>{role.roleName}</TableCell>
                    <TableCell>{role.description ?? 'â€”'}</TableCell>
                    <TableCell>
                      {role.permissions.slice(0, 3).map((p) => (
                        <Chip key={p} label={p} size="small" sx={{ mr: 0.5, mb: 0.5 }} />
                      ))}
                      {role.permissions.length > 3 && (
                        <Chip label={`+${role.permissions.length - 3} more`} size="small" variant="outlined" />
                      )}
                    </TableCell>
                    <TableCell>{role.assignedUserCount}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(role)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => setDeleteTarget(role)}>
                          <DeleteIcon fontSize="small" />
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
        <DialogTitle>{editingRole ? 'Edit Role' : 'Add Role'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField label="Role Name" value={roleName} onChange={(e) => setRoleName(e.target.value)} fullWidth required />
            <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)} fullWidth multiline minRows={2} />
            <FormControl fullWidth>
              <InputLabel>Permissions</InputLabel>
              <Select
                multiple
                value={permissionNames}
                onChange={(e) => setPermissionNames(typeof e.target.value === 'string' ? e.target.value.split(',') : e.target.value)}
                input={<OutlinedInput label="Permissions" />}
                renderValue={(selected) => (selected as string[]).join(', ')}
              >
                {allPermissions.map((perm) => (
                  <MenuItem key={perm.id} value={perm.permissionName}>
                    <Checkbox checked={permissionNames.includes(perm.permissionName)} />
                    <ListItemText primary={perm.permissionName} secondary={perm.description} />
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
            onClick={handleSubmit}
            disabled={submitting || !roleName || permissionNames.length === 0}
          >
            {editingRole ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Role"
        message={`Are you sure you want to delete "${deleteTarget?.roleName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Box>
  );
}