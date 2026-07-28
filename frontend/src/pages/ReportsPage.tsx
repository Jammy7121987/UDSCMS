import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Tabs, Tab, Grid, Card, CardContent, CircularProgress,
  Table, TableHead, TableRow, TableCell, TableBody, TextField, MenuItem, Stack,
  Button, Alert, TablePagination, Chip, TableSortLabel,
} from '@mui/material';
import DownloadIcon from '@mui/icons-material/Download';
import { reportService } from '@/services/reportService';
import { apiClient } from '@/services/apiClient';
import {
  AuditSummary, ClearanceReportItem, DashboardStats, DepartmentPerformance, FinanceSummary,
} from '@/types/reporting';

interface GraduationCohortOption {
  cohortId: string;
  graduationName: string;
  academicYear: string;
}

function StatCard({ label, value }: { label: string; value: number | string }) {
  return (
    <Card>
      <CardContent>
        <Typography variant="body2" color="text.secondary">{label}</Typography>
        <Typography variant="h4" fontWeight={600}>{value}</Typography>
      </CardContent>
    </Card>
  );
}

function TabPanel({ value, index, children }: { value: number; index: number; children: React.ReactNode }) {
  if (value !== index) return null;
  return <Box sx={{ pt: 2 }}>{children}</Box>;
}

export default function ReportsPage() {
  const [tab, setTab] = useState(0);

  // Overview
  const [dashboard, setDashboard] = useState<DashboardStats | null>(null);
  const [dashboardLoading, setDashboardLoading] = useState(true);

  // Clearance report
  const [cohorts, setCohorts] = useState<GraduationCohortOption[]>([]);
  const [status, setStatus] = useState('');
  const [cohortId, setCohortId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [sortField, setSortField] = useState('requestDate');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [clearanceRows, setClearanceRows] = useState<ClearanceReportItem[]>([]);
  const [clearanceTotal, setClearanceTotal] = useState(0);
  const [clearancePage, setClearancePage] = useState(0);
  const [clearanceRowsPerPage, setClearanceRowsPerPage] = useState(10);
  const [clearanceLoading, setClearanceLoading] = useState(true);
  const [clearanceError, setClearanceError] = useState<string | null>(null);

  // Department performance
  const [departments, setDepartments] = useState<DepartmentPerformance[]>([]);
  const [departmentsLoading, setDepartmentsLoading] = useState(true);

  // Finance
  const [finance, setFinance] = useState<FinanceSummary | null>(null);
  const [financeLoading, setFinanceLoading] = useState(true);

  // Audit
  const [audit, setAudit] = useState<AuditSummary | null>(null);
  const [auditLoading, setAuditLoading] = useState(true);

  useEffect(() => {
    reportService.getDashboard().then(setDashboard).finally(() => setDashboardLoading(false));
    reportService.getDepartmentPerformance().then(setDepartments).finally(() => setDepartmentsLoading(false));
    reportService.getFinanceSummary().then(setFinance).finally(() => setFinanceLoading(false));
    reportService.getAuditSummary().then(setAudit).finally(() => setAuditLoading(false));

    // Cohort filter is a convenience lookup from the Graduation module; if the
    // current role isn't authorized for it (e.g. Finance Officer, Auditor),
    // fail quietly and simply omit the cohort dropdown rather than break the page.
    apiClient.get<GraduationCohortOption[]>('/graduation-cohorts')
      .then((res) => setCohorts(res.data))
      .catch(() => setCohorts([]));
  }, []);

  const loadClearanceReport = useCallback(() => {
    setClearanceLoading(true);
    setClearanceError(null);
    reportService
      .searchClearanceReport({
        status: status || undefined,
        cohortId: cohortId || undefined,
        startDate: startDate ? `${startDate}T00:00:00` : undefined,
        endDate: endDate ? `${endDate}T23:59:59` : undefined,
        page: clearancePage,
        size: clearanceRowsPerPage,
        sort: `${sortField},${sortDir}`,
      })
      .then((res) => {
        setClearanceRows(res.content);
        setClearanceTotal(res.totalElements);
      })
      .catch((err) => setClearanceError(err?.response?.data?.message ?? 'Unable to load the clearance report.'))
      .finally(() => setClearanceLoading(false));
  }, [status, cohortId, startDate, endDate, clearancePage, clearanceRowsPerPage, sortField, sortDir]);

  useEffect(() => { loadClearanceReport(); }, [loadClearanceReport]);

  const toggleSort = (field: string) => {
    if (sortField === field) {
      setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortField(field);
      setSortDir('asc');
    }
  };

  const statusColor = (s: string): 'success' | 'error' | 'warning' | 'default' => {
    if (s === 'COMPLETED') return 'success';
    if (s === 'REJECTED') return 'error';
    if (s === 'ACTIVE') return 'warning';
    return 'default';
  };

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Reports
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        SCR-019 â€” operational and management reporting (REP-001..REP-005)
      </Typography>

      <Paper sx={{ mb: 2 }}>
        <Tabs value={tab} onChange={(_e, v) => setTab(v)} variant="scrollable" scrollButtons="auto">
          <Tab label="Overview" />
          <Tab label="Clearance Report" />
          <Tab label="Department Performance" />
          <Tab label="Finance Summary" />
          <Tab label="Audit Summary" />
        </Tabs>
      </Paper>

      <TabPanel value={tab} index={0}>
        {dashboardLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Total Students" value={dashboard?.totalStudents ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Active Requests" value={dashboard?.activeClearanceRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Cleared" value={dashboard?.clearedRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Rejected" value={dashboard?.rejectedRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Pending Tasks" value={dashboard?.pendingWorkflowTasks ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Certificates Issued" value={dashboard?.certificatesIssued ?? 0} /></Grid>
          </Grid>
        )}
      </TabPanel>

      <TabPanel value={tab} index={1}>
        <Stack direction="row" spacing={2} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
          <TextField select label="Status" value={status} onChange={(e) => { setStatus(e.target.value); setClearancePage(0); }} size="small" sx={{ width: 180 }}>
            <MenuItem value="">All</MenuItem>
            <MenuItem value="ACTIVE">Active</MenuItem>
            <MenuItem value="COMPLETED">Completed</MenuItem>
            <MenuItem value="REJECTED">Rejected</MenuItem>
          </TextField>
          {cohorts.length > 0 && (
            <TextField select label="Cohort" value={cohortId} onChange={(e) => { setCohortId(e.target.value); setClearancePage(0); }} size="small" sx={{ width: 220 }}>
              <MenuItem value="">All Cohorts</MenuItem>
              {cohorts.map((c) => (
                <MenuItem key={c.cohortId} value={c.cohortId}>{c.graduationName} ({c.academicYear})</MenuItem>
              ))}
            </TextField>
          )}
          <TextField
            label="From"
            type="date"
            value={startDate}
            onChange={(e) => { setStartDate(e.target.value); setClearancePage(0); }}
            size="small"
            InputLabelProps={{ shrink: true }}
          />
          <TextField
            label="To"
            type="date"
            value={endDate}
            onChange={(e) => { setEndDate(e.target.value); setClearancePage(0); }}
            size="small"
            InputLabelProps={{ shrink: true }}
          />
        </Stack>

        {clearanceError && <Alert severity="error" sx={{ mb: 2 }}>{clearanceError}</Alert>}

        <Paper>
          {clearanceLoading ? (
            <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
          ) : (
            <>
              <Table>
                <TableHead>
                  <TableRow>
                    <TableCell>
                      <TableSortLabel active={sortField === 'student.registrationNumber'} direction={sortDir} onClick={() => toggleSort('student.registrationNumber')}>
                        Student
                      </TableSortLabel>
                    </TableCell>
                    <TableCell>Cohort</TableCell>
                    <TableCell>
                      <TableSortLabel active={sortField === 'currentState'} direction={sortDir} onClick={() => toggleSort('currentState')}>
                        State
                      </TableSortLabel>
                    </TableCell>
                    <TableCell>Progress</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>
                      <TableSortLabel active={sortField === 'requestDate'} direction={sortDir} onClick={() => toggleSort('requestDate')}>
                        Requested
                      </TableSortLabel>
                    </TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {clearanceRows.length === 0 && (
                    <TableRow><TableCell colSpan={6} align="center">No clearance requests match these filters.</TableCell></TableRow>
                  )}
                  {clearanceRows.map((row) => (
                    <TableRow key={row.requestId} hover>
                      <TableCell>
                        <Typography variant="body2">{row.studentName}</Typography>
                        <Typography variant="caption" color="text.secondary">{row.registrationNumber}</Typography>
                      </TableCell>
                      <TableCell>{row.cohortName}</TableCell>
                      <TableCell>{row.currentState}</TableCell>
                      <TableCell>{row.progress}%</TableCell>
                      <TableCell><Chip size="small" label={row.status} color={statusColor(row.status)} /></TableCell>
                      <TableCell>{new Date(row.requestDate).toLocaleDateString()}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
              <TablePagination
                component="div"
                count={clearanceTotal}
                page={clearancePage}
                onPageChange={(_e, newPage) => setClearancePage(newPage)}
                rowsPerPage={clearanceRowsPerPage}
                onRowsPerPageChange={(e) => { setClearanceRowsPerPage(parseInt(e.target.value, 10)); setClearancePage(0); }}
                rowsPerPageOptions={[5, 10, 25, 50]}
              />
            </>
          )}
        </Paper>
      </TabPanel>

      <TabPanel value={tab} index={2}>
        <Stack direction="row" justifyContent="flex-end" sx={{ mb: 2 }}>
          <Button variant="outlined" startIcon={<DownloadIcon />} onClick={() => reportService.exportDepartmentPerformance()}>
            Export to Excel
          </Button>
        </Stack>
        <Paper>
          {departmentsLoading ? (
            <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
          ) : (
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Department</TableCell>
                  <TableCell>Approved</TableCell>
                  <TableCell>Rejected</TableCell>
                  <TableCell>Pending</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {departments.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No department activity yet.</TableCell></TableRow>
                )}
                {departments.map((d) => (
                  <TableRow key={d.departmentId} hover>
                    <TableCell>{d.departmentName}</TableCell>
                    <TableCell>{d.approvedCount}</TableCell>
                    <TableCell>{d.rejectedCount}</TableCell>
                    <TableCell>{d.pendingCount}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Paper>
      </TabPanel>

      <TabPanel value={tab} index={3}>
        {financeLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6}>
              <StatCard label="Students with Outstanding Balance" value={finance?.studentsWithOutstandingBalance ?? 0} />
            </Grid>
            <Grid item xs={12} sm={6}>
              <StatCard
                label="Total Outstanding Balance"
                value={(finance?.totalOutstandingBalance ?? 0).toLocaleString(undefined, { style: 'currency', currency: 'KES' })}
              />
            </Grid>
          </Grid>
        )}
      </TabPanel>

      <TabPanel value={tab} index={4}>
        {auditLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Grid container spacing={2} sx={{ mb: 2 }}>
              <Grid item xs={12} sm={6}><StatCard label="Total Audit Events" value={audit?.totalEvents ?? 0} /></Grid>
              <Grid item xs={12} sm={6}><StatCard label="Events in Last 24 Hours" value={audit?.eventsLast24Hours ?? 0} /></Grid>
            </Grid>
            <Paper>
              <Table>
                <TableHead>
                  <TableRow>
                    <TableCell>Module</TableCell>
                    <TableCell>Event Count</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {(audit?.eventsByModule ?? []).map((m) => (
                    <TableRow key={m.module} hover>
                      <TableCell><Chip size="small" label={m.module} /></TableCell>
                      <TableCell>{m.count}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Paper>
          </>
        )}
      </TabPanel>
    </Box>
  );
}