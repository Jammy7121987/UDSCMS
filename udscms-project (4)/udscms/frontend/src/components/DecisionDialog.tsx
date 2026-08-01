import { useState } from 'react';
import {
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, Button, Typography,
} from '@mui/material';

interface DecisionDialogProps {
  open: boolean;
  action: 'APPROVED' | 'REJECTED' | null;
  onClose: () => void;
  onConfirm: (remarks: string) => void;
  submitting?: boolean;
}

export default function DecisionDialog({ open, action, onClose, onConfirm, submitting }: DecisionDialogProps) {
  const [remarks, setRemarks] = useState('');
  const isReject = action === 'REJECTED';

  const handleConfirm = () => {
    onConfirm(remarks);
    setRemarks('');
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle>{isReject ? 'Reject request' : 'Approve request'}</DialogTitle>
      <DialogContent>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          {isReject
            ? 'Remarks are required when rejecting (VR-005).'
            : 'Remarks are optional for approvals.'}
        </Typography>
        <TextField
          label="Remarks"
          value={remarks}
          onChange={(e) => setRemarks(e.target.value)}
          multiline
          minRows={3}
          fullWidth
          required={isReject}
          autoFocus
        />
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button
          variant="contained"
          color={isReject ? 'error' : 'success'}
          disabled={submitting || (isReject && !remarks.trim())}
          onClick={handleConfirm}
        >
          {isReject ? 'Reject' : 'Approve'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
