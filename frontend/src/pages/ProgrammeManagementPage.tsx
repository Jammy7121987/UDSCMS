import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, MenuItem,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import { programmeService } from '@/services/programmeService';
import { organizationService } from '@/services/organizationService';
import { DepartmentResponse, ProgrammeResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function ProgrammeManagementPage() {
  const [programmes, setProgrammes] = useState<ProgrammeResponse[]>([]);
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [departmentFilter, setDepartmentFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<ProgrammeResponse | null>(null);
  const [programmeCode, setProgrammeCode] = useState('');
  const [programmeName, setProgrammeName] = useState('');
  const [level, setLevel] = useState('');
  const [duration, setDuration] = useState('');
  const [formDepartmentId, setFormDepartmentId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<ProgrammeResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    programmeService
      .searchProgrammes(search || undefined, departmentFilter || undefined, page, rowsPerPage)
      .then((res) => {
        setProgrammes(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load programmes.'))
      .finally(() => setLoading(false));
  }, [search, departmentFilter, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { organizationService.listDepartments().then(setDepartments); }, []);

  const openCreateDialog = () => {
    setEditing(null);
    setProgrammeCode('');
    setProgrammeName('');
    setLevel('');
    setDuration('');
    setFormDepartmentId('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (programme: ProgrammeResponse) => {
    setEditing(programme);
    setProgrammeCode(programme.programmeCode);
    setProgrammeName(programme.programmeName);
    setLevel(programme.level ?? '');
    setDuration(programme.duration != null ? String(programme.duration) : '');
    setFormDepartmentId(programme.departmentId);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    const payload = {
      programmeCode,
      programmeName,
      level: level || null,
      duration: duration ? Number(duration) : null,
      departmentId: formDepartmentId,
    };
    try {
      if (editing) {
        await programmeService.updateProgramme(editing.id, payload);
      } else {
        await programmeService.createProgramme(payload);
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save programme.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await programmeService.deactivateProgramme(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate programme.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Programme Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-015-adjacent</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Programme
        </Button>
      </Stack>

      <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
        <TextField
          label="Search programmes"
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 320 }}
        />
        <TextField
          select
          label="Filter by Department"
          value={departmentFilter}
          onChange={(e) => { setDepartmentFilter(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 260 }}
        >
          <MenuItem value="">All Departments</MenuItem>
          {departments.map((d) => (
            <MenuItem key={d.id} value={d.id}>{d.departmentName}</MenuItem>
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
                  <TableCell>Programme Name</TableCell>
                  <TableCell>Department</TableCell>
                  <TableCell>Level</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {programmes.length === 0 && (
                  <TableRow><TableCell colSpan={6} align="center">No programmes found.</TableCell></TableRow>
                )}
                {programmes.map((prog) => (
                  <TableRow key={prog.id} hover>
                    <TableCell>{prog.programmeCode}</TableCell>
                    <TableCell>{prog.programmeName}</TableCell>
                    <TableCell>{prog.departmentName}</TableCell>
                    <TableCell>{prog.level ?? 'â€”'}</TableCell>
                    <TableCell>
                      <Chip label={prog.status} size="small" color={prog.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(prog)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(prog)} disabled={prog.status !== 'ACTIVE'}>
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
        <DialogTitle>{editing ? 'Edit Programme' : 'Add Programme'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Programme Code"
              value={programmeCode}
              onChange={(e) => setProgrammeCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="Programme Name" value={programmeName} onChange={(e) => setProgrammeName(e.target.value)} fullWidth required />
            <TextField label="Level" value={level} onChange={(e) => setLevel(e.target.value)} fullWidth placeholder="e.g. Undergraduate" />
            <TextField
              label="Duration (years)"
              value={duration}
              onChange={(e) => setDuration(e.target.value.replace(/\D/g, ''))}
              fullWidth
            />
            <TextField select label="Department" value={formDepartmentId} onChange={(e) => setFormDepartmentId(e.target.value)} fullWidth required>
              {departments.map((d) => (
                <MenuItem key={d.id} value={d.id}>{d.departmentName}</MenuItem>
              ))}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleSubmit}
            disabled={submitting || !programmeCode || !programmeName || !formDepartmentId}
          >
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate Programme"
        message={`Are you sure you want to deactivate "${deactivateTarget?.programmeName}"?`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </Box>
  );
}