import { ChangeEvent, FormEvent, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  FormControl,
  Grid,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import CloudUploadIcon from '@mui/icons-material/CloudUpload';
import DownloadIcon from '@mui/icons-material/Download';
import RefreshIcon from '@mui/icons-material/Refresh';
import { AxiosError } from 'axios';
import { apiClient } from '@/services/apiClient';

interface GraduationCohort {
  cohortId: string;
  cohortName: string;
  academicYear: string;
  graduationDate: string;
  status: string;
}

interface ImportSummary {
  batchId: string;
  fileName: string;
  totalRecords: number;
  successfulRecords: number;
  failedRecords: number;
  importedDate: string;
  errors: Array<{ rowNumber: number; message: string }>;
}

interface ImportBatch {
  batchId: string;
  batchType: string;
  fileName: string;
  totalRecords: number;
  successfulRecords: number;
  failedRecords: number;
  importedDate: string;
  status: string;
}

interface PageResponse<T> {
  content: T[];
  totalElements: number;
}

function getErrorMessage(error: unknown) {
  const axiosError = error as AxiosError<{ message?: string; error?: string }>;
  return axiosError.response?.data?.message
    ?? axiosError.response?.data?.error
    ?? axiosError.message
    ?? 'Request failed.';
}

export default function DataExchangePage() {
  const [cohorts, setCohorts] = useState<GraduationCohort[]>([]);
  const [cohortId, setCohortId] = useState('');
  const [studentFile, setStudentFile] = useState<File | null>(null);
  const [financeFile, setFinanceFile] = useState<File | null>(null);
  const [history, setHistory] = useState<ImportBatch[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState<'students' | 'finance' | null>(null);
  const [downloading, setDownloading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [lastSummary, setLastSummary] = useState<ImportSummary | null>(null);

  const selectedCohort = useMemo(
    () => cohorts.find((cohort) => cohort.cohortId === cohortId),
    [cohorts, cohortId],
  );

  const loadData = async () => {
    setLoading(true);
    try {
      const [cohortResponse, historyResponse] = await Promise.all([
        apiClient.get<GraduationCohort[]>('/graduation-cohorts'),
        apiClient.get<PageResponse<ImportBatch>>('/imports', { params: { size: 10 } }),
      ]);
      setCohorts(cohortResponse.data);
      setHistory(historyResponse.data.content);
      setCohortId((current) => current || cohortResponse.data[0]?.cohortId || '');
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleFileChange = (
    event: ChangeEvent<HTMLInputElement>,
    setter: (file: File | null) => void,
  ) => {
    setter(event.target.files?.[0] ?? null);
    setMessage(null);
  };

  const uploadStudents = async (event: FormEvent) => {
    event.preventDefault();
    if (!cohortId || !studentFile) {
      setMessage({ type: 'error', text: 'Select a graduation cohort and a student .xlsx file.' });
      return;
    }

    const formData = new FormData();
    formData.append('cohortId', cohortId);
    formData.append('file', studentFile);

    setSubmitting('students');
    setMessage(null);
    try {
      const response = await apiClient.post<ImportSummary>('/imports/students', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setLastSummary(response.data);
      setStudentFile(null);
      setMessage({ type: 'success', text: `Imported ${response.data.successfulRecords} student records.` });
      await loadData();
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error) });
    } finally {
      setSubmitting(null);
    }
  };

  const uploadFinance = async (event: FormEvent) => {
    event.preventDefault();
    if (!financeFile) {
      setMessage({ type: 'error', text: 'Select a finance .xlsx file.' });
      return;
    }

    const formData = new FormData();
    formData.append('file', financeFile);

    setSubmitting('finance');
    setMessage(null);
    try {
      const response = await apiClient.post<ImportSummary>('/imports/finance', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setLastSummary(response.data);
      setFinanceFile(null);
      setMessage({ type: 'success', text: `Imported ${response.data.successfulRecords} finance records.` });
      await loadData();
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error) });
    } finally {
      setSubmitting(null);
    }
  };

  const downloadDepartmentExport = async () => {
    setDownloading(true);
    setMessage(null);
    try {
      const response = await apiClient.get('/reports/departments/export', { responseType: 'blob' });
      const url = URL.createObjectURL(response.data);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'department-performance.xlsx';
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error) });
    } finally {
      setDownloading(false);
    }
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Data Exchange</Typography>
        <Typography color="text.secondary">
          Import student and finance Excel files, review recent batches, and export available reports.
        </Typography>
      </Box>

      {message && <Alert severity={message.type}>{message.text}</Alert>}

      <Grid container spacing={2}>
        <Grid item xs={12} md={6}>
          <Card variant="outlined">
            <CardContent>
              <Stack component="form" spacing={2} onSubmit={uploadStudents}>
                <Typography variant="h6">Student Import</Typography>
                <FormControl fullWidth size="small">
                  <InputLabel id="cohort-label">Graduation cohort</InputLabel>
                  <Select
                    labelId="cohort-label"
                    value={cohortId}
                    label="Graduation cohort"
                    onChange={(event) => setCohortId(event.target.value)}
                  >
                    {cohorts.map((cohort) => (
                      <MenuItem key={cohort.cohortId} value={cohort.cohortId}>
                        {cohort.cohortName} ({cohort.academicYear})
                      </MenuItem>
                    ))}
                  </Select>
                </FormControl>
                <Button component="label" variant="outlined" startIcon={<CloudUploadIcon />}>
                  {studentFile ? studentFile.name : 'Choose student .xlsx'}
                  <input hidden type="file" accept=".xlsx" onChange={(event) => handleFileChange(event, setStudentFile)} />
                </Button>
                {selectedCohort && (
                  <Typography variant="body2" color="text.secondary">
                    Selected cohort: {selectedCohort.cohortName}
                  </Typography>
                )}
                <Button
                  type="submit"
                  variant="contained"
                  disabled={submitting !== null || loading}
                  startIcon={submitting === 'students' ? <CircularProgress size={18} /> : <CloudUploadIcon />}
                >
                  Upload Students
                </Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={6}>
          <Card variant="outlined">
            <CardContent>
              <Stack component="form" spacing={2} onSubmit={uploadFinance}>
                <Typography variant="h6">Finance Import</Typography>
                <Button component="label" variant="outlined" startIcon={<CloudUploadIcon />}>
                  {financeFile ? financeFile.name : 'Choose finance .xlsx'}
                  <input hidden type="file" accept=".xlsx" onChange={(event) => handleFileChange(event, setFinanceFile)} />
                </Button>
                <Typography variant="body2" color="text.secondary">
                  Upload fee balance records from an Excel workbook.
                </Typography>
                <Button
                  type="submit"
                  variant="contained"
                  disabled={submitting !== null}
                  startIcon={submitting === 'finance' ? <CircularProgress size={18} /> : <CloudUploadIcon />}
                >
                  Upload Finance
                </Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card variant="outlined">
            <CardContent>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems={{ sm: 'center' }}>
                <Box sx={{ flexGrow: 1 }}>
                  <Typography variant="h6">Exports</Typography>
                  <Typography variant="body2" color="text.secondary">
                    Department performance is currently available as an Excel export.
                  </Typography>
                </Box>
                <Button
                  variant="outlined"
                  startIcon={downloading ? <CircularProgress size={18} /> : <DownloadIcon />}
                  onClick={downloadDepartmentExport}
                  disabled={downloading}
                >
                  Department Performance
                </Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {lastSummary && (
        <Alert severity={lastSummary.failedRecords > 0 ? 'warning' : 'success'}>
          Batch {lastSummary.batchId}: {lastSummary.successfulRecords} successful, {lastSummary.failedRecords} failed.
        </Alert>
      )}

      <Card variant="outlined">
        <CardContent>
          <Stack direction="row" alignItems="center" justifyContent="space-between" sx={{ mb: 2 }}>
            <Typography variant="h6">Recent Import Batches</Typography>
            <Button size="small" startIcon={<RefreshIcon />} onClick={loadData} disabled={loading}>
              Refresh
            </Button>
          </Stack>
          <TableContainer>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>File</TableCell>
                  <TableCell>Type</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Successful</TableCell>
                  <TableCell align="right">Failed</TableCell>
                  <TableCell>Date</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {history.map((batch) => (
                  <TableRow key={batch.batchId}>
                    <TableCell>{batch.fileName}</TableCell>
                    <TableCell>{batch.batchType}</TableCell>
                    <TableCell>
                      <Chip size="small" label={batch.status} color={batch.failedRecords > 0 ? 'warning' : 'success'} />
                    </TableCell>
                    <TableCell align="right">{batch.successfulRecords}</TableCell>
                    <TableCell align="right">{batch.failedRecords}</TableCell>
                    <TableCell>{new Date(batch.importedDate).toLocaleString()}</TableCell>
                  </TableRow>
                ))}
                {!loading && history.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6}>No import batches found.</TableCell>
                  </TableRow>
                )}
                {loading && (
                  <TableRow>
                    <TableCell colSpan={6}>
                      <Stack direction="row" alignItems="center" spacing={1}>
                        <CircularProgress size={18} />
                        <span>Loading import history</span>
                      </Stack>
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </TableContainer>
        </CardContent>
      </Card>
    </Stack>
  );
}
