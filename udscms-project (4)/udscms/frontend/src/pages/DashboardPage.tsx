import { useEffect, useState } from 'react';
import { Grid, Card, CardContent, Typography, CircularProgress, Box } from '@mui/material';
import { apiClient } from '@/services/apiClient';
import { useAppSelector } from '@/hooks/redux';

interface DashboardStats {
  totalStudents: number;
  activeClearanceRequests: number;
  clearedRequests: number;
  rejectedRequests: number;
  pendingWorkflowTasks: number;
  certificatesIssued: number;
}

function StatCard({ label, value, loading }: { label: string; value?: number; loading: boolean }) {
  return (
    <Card>
      <CardContent>
        <Typography variant="body2" color="text.secondary">{label}</Typography>
        {loading ? (
          <CircularProgress size={22} sx={{ mt: 1 }} />
        ) : (
          <Typography variant="h4" fontWeight={600}>{value ?? '—'}</Typography>
        )}
      </CardContent>
    </Card>
  );
}

export default function DashboardPage() {
  const user = useAppSelector((state) => state.auth.user);
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const canViewReports = user?.roles.some((r) =>
      ['REGISTRAR', 'FINANCE_OFFICER', 'DEPARTMENT_OFFICER', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'].includes(r)
    );
    if (!canViewReports) {
      setLoading(false);
      return;
    }
    apiClient
      .get<DashboardStats>('/reports/dashboard')
      .then((res) => setStats(res.data))
      .finally(() => setLoading(false));
  }, [user]);

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Welcome, {user?.name}
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        {user?.roles.join(', ')}
      </Typography>

      <Grid container spacing={2}>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Total Students" value={stats?.totalStudents} loading={loading} />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Active Requests" value={stats?.activeClearanceRequests} loading={loading} />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Cleared" value={stats?.clearedRequests} loading={loading} />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Rejected" value={stats?.rejectedRequests} loading={loading} />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Pending Tasks" value={stats?.pendingWorkflowTasks} loading={loading} />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Certificates Issued" value={stats?.certificatesIssued} loading={loading} />
        </Grid>
      </Grid>
    </Box>
  );
}
