import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, MenuItem,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import { organizationService } from '@/services/organizationService';
import { DepartmentResponse, SchoolResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function DepartmentManagementPage() {
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [schools, setSchools] = useState<SchoolResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [schoolFilter, setSchoolFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<DepartmentResponse | null>(null);
  const [departmentCode, setDepartmentCode] = useState('');
  const [departmentName, setDepartmentName] = useState('');
  const [formSchoolId, setFormSchoolId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<DepartmentResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    organizationService
      .searchDepartments(search || undefined, schoolFilter || undefined, page, rowsPerPage)
      .then((res) => {
        setDepartments(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load departments.'))
      .finally(() => setLoading(false));
  }, [search, schoolFilter, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { organizationService.listSchools().then(setSchools); }, []);

  const openCreateDialog = () => {
    setEditing(null);
    setDepartmentCode('');
    setDepartmentName('');
    setFormSchoolId('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (department: DepartmentResponse) => {
    setEditing(department);
    setDepartmentCode(department.departmentCode);
    setDepartmentName(department.departmentName);
    setFormSchoolId(department.schoolId);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await organizationService.updateDepartment(editing.id, { departmentCode, departmentName, schoolId: formSchoolId });
      } else {
        await organizationService.createDepartment({ departmentCode, departmentName, schoolId: formSchoolId });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save department.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await organizationService.deactivateDepartment(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate department.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Department Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-063, SCR-015</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Department
        </Button>
      </Stack>

      <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
        <TextField
          label="Search departments"
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 320 }}
        />
        <TextField
          select
          label="Filter by School"
          value={schoolFilter}
          onChange={(e) => { setSchoolFilter(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 260 }}
        >
          <MenuItem value="">All Schools</MenuItem>
          {schools.map((s) => (
            <MenuItem key={s.id} value={s.id}>{s.schoolName}</MenuItem>
          ))}
        </TextField>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deactivateError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeactivateError(null)}>{deactivateError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Code</TableCell>
                  <TableCell>Department Name</TableCell>
                  <TableCell>School</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {departments.length === 0 && (
                  <TableRow><TableCell colSpan={5} align="center">No departments found.</TableCell></TableRow>
                )}
                {departments.map((dept) => (
                  <TableRow key={dept.id} hover>
                    <TableCell>{dept.departmentCode}</TableCell>
                    <TableCell>{dept.departmentName}</TableCell>
                    <TableCell>{dept.schoolName}</TableCell>
                    <TableCell>
                      <Chip label={dept.status} size="small" color={dept.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(dept)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(dept)} disabled={dept.status !== 'ACTIVE'}>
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
        <DialogTitle>{editing ? 'Edit Department' : 'Add Department'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Department Code"
              value={departmentCode}
              onChange={(e) => setDepartmentCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="Department Name" value={departmentName} onChange={(e) => setDepartmentName(e.target.value)} fullWidth required />
            <TextField select label="School" value={formSchoolId} onChange={(e) => setFormSchoolId(e.target.value)} fullWidth required>
              {schools.map((s) => (
                <MenuItem key={s.id} value={s.id}>{s.schoolName}</MenuItem>
              ))}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleSubmit}
            disabled={submitting || !departmentCode || !departmentName || !formSchoolId}
          >
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate Department"
        message={`Are you sure you want to deactivate "${deactivateTarget?.departmentName}"?`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </Box>
  );
}
