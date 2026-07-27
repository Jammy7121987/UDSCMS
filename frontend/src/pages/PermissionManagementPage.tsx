import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, Chip,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import DeleteIcon from '@mui/icons-material/Delete';
import { permissionService } from '@/services/permissionService';
import { PermissionResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function PermissionManagementPage() {
  const [permissions, setPermissions] = useState<PermissionResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<PermissionResponse | null>(null);
  const [permissionName, setPermissionName] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<PermissionResponse | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    permissionService
      .searchPermissions(search || undefined, page, rowsPerPage)
      .then((res) => {
        setPermissions(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load permissions.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);

  const openCreateDialog = () => {
    setEditing(null);
    setPermissionName('');
    setDescription('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (permission: PermissionResponse) => {
    setEditing(permission);
    setPermissionName(permission.permissionName);
    setDescription(permission.description ?? '');
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await permissionService.updatePermission(editing.id, { permissionName, description });
      } else {
        await permissionService.createPermission({ permissionName, description });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save permission.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    try {
      await permissionService.deletePermission(deleteTarget.id);
      setDeleteTarget(null);
      load();
    } catch (err: any) {
      setDeleteError(err?.response?.data?.message ?? 'Unable to delete permission.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Permission Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-014</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Permission
        </Button>
      </Stack>

      <TextField
        label="Search permissions"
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
                  <TableCell>Permission Name</TableCell>
                  <TableCell>Description</TableCell>
                  <TableCell>Roles Assigned</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {permissions.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No permissions found.</TableCell></TableRow>
                )}
                {permissions.map((perm) => (
                  <TableRow key={perm.id} hover>
                    <TableCell><Chip label={perm.permissionName} size="small" /></TableCell>
                    <TableCell>{perm.description ?? 'â€”'}</TableCell>
                    <TableCell>{perm.assignedRoleCount}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(perm)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => setDeleteTarget(perm)}>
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
        <DialogTitle>{editing ? 'Edit Permission' : 'Add Permission'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField label="Permission Name" value={permissionName} onChange={(e) => setPermissionName(e.target.value)} fullWidth required />
            <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)} fullWidth multiline minRows={2} />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSubmit} disabled={submitting || !permissionName}>
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Permission"
        message={`Are you sure you want to delete "${deleteTarget?.permissionName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Box>
  );
}