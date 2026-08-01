import { useEffect, useState, useCallback, Fragment } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, Collapse,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import PublishIcon from '@mui/icons-material/Publish';
import ContentCopyIcon from '@mui/icons-material/ContentCopy';
import KeyboardArrowDownIcon from '@mui/icons-material/KeyboardArrowDown';
import KeyboardArrowUpIcon from '@mui/icons-material/KeyboardArrowUp';
import { workflowConfigService } from '@/services/workflowConfigService';
import { WorkflowDefinition, WorkflowStep } from '@/types/workflowConfig';
import ConfirmDialog from '@/components/ConfirmDialog';

const statusColor = (status: string): 'success' | 'warning' | 'default' => {
  if (status === 'PUBLISHED') return 'success';
  if (status === 'DRAFT') return 'warning';
  return 'default';
};

function StepsRow({ workflowId }: { workflowId: string }) {
  const [steps, setSteps] = useState<WorkflowStep[] | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    workflowConfigService.getSteps(workflowId).then(setSteps).finally(() => setLoading(false));
  }, [workflowId]);

  if (loading) {
    return <Box sx={{ p: 2, textAlign: 'center' }}><CircularProgress size={20} /></Box>;
  }

  if (!steps || steps.length === 0) {
    return <Typography variant="body2" color="text.secondary" sx={{ p: 2 }}>No steps configured yet.</Typography>;
  }

  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Sequence</TableCell>
          <TableCell>Step Name</TableCell>
          <TableCell>Department</TableCell>
          <TableCell>Parallel Group</TableCell>
          <TableCell>Required</TableCell>
          <TableCell>SLA (hrs)</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {steps
          .slice()
          .sort((a, b) => a.sequenceNo - b.sequenceNo)
          .map((step) => (
            <TableRow key={step.stepId}>
              <TableCell>{step.sequenceNo}</TableCell>
              <TableCell>{step.stepName}</TableCell>
              <TableCell>{step.departmentName}</TableCell>
              <TableCell>{step.parallelGroup ?? '—'}</TableCell>
              <TableCell>{step.required ? 'Yes' : 'No'}</TableCell>
              <TableCell>{step.slaHours}</TableCell>
            </TableRow>
          ))}
      </TableBody>
    </Table>
  );
}

export default function WorkflowConfigurationPage() {
  const [definitions, setDefinitions] = useState<WorkflowDefinition[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [expandedId, setExpandedId] = useState<string | null>(null);

  const [createDialogOpen, setCreateDialogOpen] = useState(false);
  const [newWorkflowName, setNewWorkflowName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [publishTarget, setPublishTarget] = useState<WorkflowDefinition | null>(null);
  const [publishError, setPublishError] = useState<string | null>(null);
  const [publishing, setPublishing] = useState(false);

  const [cloneError, setCloneError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    workflowConfigService
      .listWorkflowDefinitions()
      .then(setDefinitions)
      .catch(() => setError('Unable to load workflow definitions.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleCreate = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      await workflowConfigService.createDraft({ workflowName: newWorkflowName });
      setCreateDialogOpen(false);
      setNewWorkflowName('');
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to create workflow draft.');
    } finally {
      setSubmitting(false);
    }
  };

  const handlePublish = async () => {
    if (!publishTarget) return;
    setPublishing(true);
    setPublishError(null);
    try {
      await workflowConfigService.publishWorkflow(publishTarget.workflowId);
      setPublishTarget(null);
      load();
    } catch (err: any) {
      setPublishError(err?.response?.data?.message ?? 'Unable to publish workflow.');
    } finally {
      setPublishing(false);
    }
  };

  const handleClone = async (definition: WorkflowDefinition) => {
    setCloneError(null);
    try {
      await workflowConfigService.cloneWorkflow(definition.workflowId);
      load();
    } catch (err: any) {
      setCloneError(err?.response?.data?.message ?? 'Unable to clone workflow.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Workflow Configuration</Typography>
          <Typography variant="body2" color="text.secondary">
            SCR-016 — FR-064. Step editing opens in the Workflow Designer (coming next).
          </Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setCreateDialogOpen(true)}>
          New Draft
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {publishError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setPublishError(null)}>{publishError}</Alert>}
      {cloneError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setCloneError(null)}>{cloneError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Table>
            <TableHead>
              <TableRow>
                <TableCell />
                <TableCell>Workflow Name</TableCell>
                <TableCell>Version</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Active</TableCell>
                <TableCell>Published Date</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {definitions.length === 0 && (
                <TableRow><TableCell colSpan={7} align="center">No workflow definitions yet. Create a draft to get started.</TableCell></TableRow>
              )}
              {definitions
                .slice()
                .sort((a, b) => a.workflowName.localeCompare(b.workflowName) || b.version - a.version)
                .map((def) => (
                  <Fragment key={def.workflowId}>
                    <TableRow hover>
                      <TableCell>
                        <IconButton size="small" onClick={() => setExpandedId(expandedId === def.workflowId ? null : def.workflowId)}>
                          {expandedId === def.workflowId ? <KeyboardArrowUpIcon /> : <KeyboardArrowDownIcon />}
                        </IconButton>
                      </TableCell>
                      <TableCell>{def.workflowName}</TableCell>
                      <TableCell>v{def.version}</TableCell>
                      <TableCell><Chip size="small" label={def.status} color={statusColor(def.status)} /></TableCell>
                      <TableCell>{def.active ? <Chip size="small" label="Active" color="success" /> : '—'}</TableCell>
                      <TableCell>{def.publishedDate ? new Date(def.publishedDate).toLocaleDateString() : '—'}</TableCell>
                      <TableCell align="right">
                        <Tooltip title="Publish">
                          <span>
                            <IconButton size="small" onClick={() => setPublishTarget(def)} disabled={def.status !== 'DRAFT'}>
                              <PublishIcon fontSize="small" />
                            </IconButton>
                          </span>
                        </Tooltip>
                        <Tooltip title="Clone as new draft">
                          <IconButton size="small" onClick={() => handleClone(def)}>
                            <ContentCopyIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                    <TableRow>
                      <TableCell colSpan={7} sx={{ py: 0, borderBottom: expandedId === def.workflowId ? undefined : 'none' }}>
                        <Collapse in={expandedId === def.workflowId} timeout="auto" unmountOnExit>
                          <Box sx={{ py: 1 }}>
                            {expandedId === def.workflowId && <StepsRow workflowId={def.workflowId} />}
                          </Box>
                        </Collapse>
                      </TableCell>
                    </TableRow>
                  </Fragment>
                ))}
            </TableBody>
          </Table>
        )}
      </Paper>

      <Dialog open={createDialogOpen} onClose={() => setCreateDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>New Workflow Draft</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Workflow Name"
              value={newWorkflowName}
              onChange={(e) => setNewWorkflowName(e.target.value)}
              helperText="e.g. STANDARD_CLEARANCE — creating a draft for an existing name starts the next version."
              fullWidth
              required
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate} disabled={submitting || !newWorkflowName}>
            Create
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!publishTarget}
        title="Publish Workflow"
        message={`Publish "${publishTarget?.workflowName}" v${publishTarget?.version}? This deactivates the currently active version; running requests keep using their original version.`}
        confirmLabel="Publish"
        confirmColor="success"
        onConfirm={handlePublish}
        onCancel={() => setPublishTarget(null)}
        submitting={publishing}
      />
    </Box>
  );
}
