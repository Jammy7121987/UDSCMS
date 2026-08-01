import { useEffect, useState } from 'react';
import {
  Box, Typography, Paper, Button, Stack, Alert, Table, TableHead, TableRow,
  TableCell, TableBody, Chip, MenuItem, TextField,
} from '@mui/material';
import UploadFileIcon from '@mui/icons-material/UploadFile';
import { apiClient } from '@/services/apiClient';

interface ImportSummary {
  batchId: string;
  fileName: string;
  totalRecords: number;
  successfulRecords: number;
  failedRecords: number;
  errors: { rowNumber: number; message: string }[];
}

interface GraduationCohort {
  cohortId: string;
  academicYear: string;
  graduationName: string;
  status: string;
}

export default function StudentImportPage() {
  const [cohorts, setCohorts] = useState<GraduationCohort[]>([]);
  const [cohortId, setCohortId] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [summary, setSummary] = useState<ImportSummary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    apiClient.get<GraduationCohort[]>('/graduation-cohorts').then((res) => setCohorts(res.data));
  }, []);

  const handleUpload = async () => {
    if (!file || !cohortId) return;
    setLoading(true);
    setError(null);
    const formData = new FormData();
    formData.append('file', file);
    try {
      const { data } = await apiClient.post<ImportSummary>('/imports/students', formData, {
        params: { cohortId },
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setSummary(data);
    } catch (err: any) {
      setError(err?.response?.data?.message ?? 'Import failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Box maxWidth={760}>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Student Import
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Upload an .xlsx file with columns: RegistrationNumber, FirstName, LastName,
        ProgrammeCode (required), plus AdmissionNumber, NationalID, MiddleName, Gender,
        Email, PhoneNumber (optional).
      </Typography>

      <Paper sx={{ p: 3, mb: 3 }}>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            select
            label="Graduation Cohort"
            value={cohortId}
            onChange={(e) => setCohortId(e.target.value)}
            fullWidth
          >
            {cohorts.map((c) => (
              <MenuItem key={c.cohortId} value={c.cohortId}>
                {c.graduationName} ({c.academicYear}) — {c.status}
              </MenuItem>
            ))}
          </TextField>
          <Button component="label" variant="outlined" startIcon={<UploadFileIcon />}>
            {file ? file.name : 'Choose Excel File'}
            <input type="file" hidden accept=".xlsx" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
          </Button>
          <Button variant="contained" onClick={handleUpload} disabled={!file || !cohortId || loading}>
            {loading ? 'Importing…' : 'Import'}
          </Button>
        </Stack>
      </Paper>

      {summary && (
        <Paper sx={{ p: 3 }}>
          <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
            <Chip label={`Total: ${summary.totalRecords}`} />
            <Chip label={`Successful: ${summary.successfulRecords}`} color="success" />
            <Chip label={`Failed: ${summary.failedRecords}`} color={summary.failedRecords > 0 ? 'error' : 'default'} />
          </Stack>
          {summary.errors.length > 0 && (
            <Table size="small">
              <TableHead>
                <TableRow><TableCell>Row</TableCell><TableCell>Error</TableCell></TableRow>
              </TableHead>
              <TableBody>
                {summary.errors.map((e, idx) => (
                  <TableRow key={idx}>
                    <TableCell>{e.rowNumber}</TableCell>
                    <TableCell>{e.message}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Paper>
      )}
    </Box>
  );
}
