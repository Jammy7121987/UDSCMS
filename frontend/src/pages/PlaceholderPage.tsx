import { Typography, Box } from '@mui/material';

export default function PlaceholderPage({ title }: { title: string }) {
  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>{title}</Typography>
      <Typography variant="body2" color="text.secondary">
        This screen is scaffolded and ready for further feature work.
      </Typography>
    </Box>
  );
}
