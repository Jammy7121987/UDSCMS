import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, TableSortLabel,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import DeleteIcon from '@mui/icons-material/Delete';
import { organizationService } from '@/services/organizationService';
import { SchoolResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

type SortField = 'schoolCode' | 'schoolName' | 'status';

export default function SchoolManagementPage() {
  const [schools, setSchools] = useState<SchoolResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [sortField, setSortField] = useState<SortField>('schoolName');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('asc');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<SchoolResponse | null>(null);
  const [schoolCode, setSchoolCode] = useState('');
  const [schoolName, setSchoolName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<SchoolResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<SchoolResponse | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    organizationService
      .searchSchools(search || undefined, page, rowsPerPage, `${sortField},${sortDir}`)
      .then((res) => {
        setSchools(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load schools.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage, sortField, sortDir]);

  useEffect(() => { load(); }, [load]);

  const toggleSort = (field: SortField) => {
    if (sortField === field) {
      setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortField(field);
      setSortDir('asc');
    }
    setPage(0);
  };

  const openCreateDialog = () => {
    setEditing(null);
    setSchoolCode('');
    setSchoolName('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (school: SchoolResponse) => {
    setEditing(school);
    setSchoolCode(school.schoolCode);
    setSchoolName(school.schoolName);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await organizationService.updateSchool(editing.id, { schoolCode, schoolName });
      } else {
        await organizationService.createSchool({ schoolCode, schoolName });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save school.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await organizationService.deactivateSchool(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate school.');
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    setDeleting(true);
    try {
      await organizationService.deleteSchool(deleteTarget.id);
      setDeleteTarget(null);
      load();
    } catch (err: any) {
      setDeleteError(err?.response?.data?.message ?? 'Unable to delete school.');
    } finally {
      setDeleting(false);
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>School Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-013</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add School
        </Button>
      </Stack>

      <TextField
        label="Search schools"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deactivateError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeactivateError(null)}>{deactivateError}</Alert>}
      {deleteError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeleteError(null)}>{deleteError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>
                    <TableSortLabel active={sortField === 'schoolCode'} direction={sortField === 'schoolCode' ? sortDir : 'asc'} onClick={() => toggleSort('schoolCode')}>
                      Code
                    </TableSortLabel>
                  </TableCell>
                  <TableCell>
                    <TableSortLabel active={sortField === 'schoolName'} direction={sortField === 'schoolName' ? sortDir : 'asc'} onClick={() => toggleSort('schoolName')}>
                      School Name
                    </TableSortLabel>
                  </TableCell>
                  <TableCell>
                    <TableSortLabel active={sortField === 'status'} direction={sortField === 'status' ? sortDir : 'asc'} onClick={() => toggleSort('status')}>
                      Status
                    </TableSortLabel>
                  </TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {schools.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No schools found.</TableCell></TableRow>
                )}
                {schools.map((school) => (
                  <TableRow key={school.id} hover>
                    <TableCell>{school.schoolCode}</TableCell>
                    <TableCell>{school.schoolName}</TableCell>
                    <TableCell>
                      <Chip label={school.status} size="small" color={school.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(school)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(school)} disabled={school.status !== 'ACTIVE'}>
                          <BlockIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => setDeleteTarget(school)} color="error">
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
        <DialogTitle>{editing ? 'Edit School' : 'Add School'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="School Code"
              value={schoolCode}
              onChange={(e) => setSchoolCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="School Name" value={schoolName} onChange={(e) => setSchoolName(e.target.value)} fullWidth required />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSubmit} disabled={submitting || !schoolCode || !schoolName}>
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate School"
        message={`Are you sure you want to deactivate "${deactivateTarget?.schoolName}"? It must have no active departments.`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete School"
        message={`Are you sure you want to permanently delete "${deleteTarget?.schoolName}"? This cannot be undone, and is only possible while no departments exist under this school.`}
        confirmLabel="Delete"
        confirmColor="error"
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
        submitting={deleting}
      />
    </Box>
  );
}
