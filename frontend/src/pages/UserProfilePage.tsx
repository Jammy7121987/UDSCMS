import { useEffect, useState } from 'react';
import {
  Box, Typography, Paper, Grid, Chip, TextField, Button, Stack, Alert, Divider, CircularProgress,
} from '@mui/material';
import { profileService, UserProfile } from '@/services/profileService';

export default function UserProfilePage() {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [pwError, setPwError] = useState<string | null>(null);
  const [pwSuccess, setPwSuccess] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    profileService
      .getMyProfile()
      .then(setProfile)
      .catch(() => setLoadError('Unable to load your profile.'))
      .finally(() => setLoading(false));
  }, []);

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwError(null);
    setPwSuccess(false);

    if (newPassword.length < 12) {
      setPwError('New password must be at least 12 characters long.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setPwError('New password and confirmation do not match.');
      return;
    }

    setSubmitting(true);
    try {
      await profileService.changePassword({ currentPassword, newPassword });
      setPwSuccess(true);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err: any) {
      setPwError(err?.response?.data?.message ?? 'Unable to change password. Check your current password.');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>;
  }

  return (
    <Box maxWidth={640}>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        My Profile
      </Typography>

      {loadError && <Alert severity="error" sx={{ mb: 2 }}>{loadError}</Alert>}

      {profile && (
        <Paper sx={{ p: 3, mb: 3 }}>
          <Grid container spacing={2}>
            <Grid item xs={6}><Typography variant="caption" color="text.secondary">Username</Typography>
              <Typography variant="body1">{profile.username}</Typography></Grid>
            <Grid item xs={6}><Typography variant="caption" color="text.secondary">Full Name</Typography>
              <Typography variant="body1">{profile.fullName}</Typography></Grid>
            <Grid item xs={6}><Typography variant="caption" color="text.secondary">Email</Typography>
              <Typography variant="body1">{profile.email}</Typography></Grid>
            <Grid item xs={6}><Typography variant="caption" color="text.secondary">Department</Typography>
              <Typography variant="body1">{profile.departmentName ?? '—'}</Typography></Grid>
            <Grid item xs={12}>
              <Typography variant="caption" color="text.secondary" display="block" sx={{ mb: 0.5 }}>Roles</Typography>
              {profile.roles.map((r) => <Chip key={r} label={r} size="small" sx={{ mr: 0.5 }} />)}
            </Grid>
          </Grid>
        </Paper>
      )}

      <Paper sx={{ p: 3 }}>
        <Typography variant="h6" gutterBottom>Change Password</Typography>
        <Divider sx={{ mb: 2 }} />
        <form onSubmit={handleChangePassword}>
          <Stack spacing={2}>
            {pwError && <Alert severity="error">{pwError}</Alert>}
            {pwSuccess && <Alert severity="success">Password changed successfully.</Alert>}
            <TextField
              label="Current Password"
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              required
              fullWidth
            />
            <TextField
              label="New Password"
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              helperText="Minimum 12 characters"
              required
              fullWidth
            />
            <TextField
              label="Confirm New Password"
              type="password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              required
              fullWidth
            />
            <Button type="submit" variant="contained" disabled={submitting} sx={{ alignSelf: 'flex-start' }}>
              {submitting ? 'Updating…' : 'Change Password'}
            </Button>
          </Stack>
        </form>
      </Paper>
    </Box>
  );
}
