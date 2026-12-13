import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'

/** Stands in for a page until its track builds it. */
export function Placeholder({ title, owner }: { title: string; owner: string }) {
  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        {title}
      </Typography>
      <Typography color="text.secondary">Not built yet. Owner: {owner}.</Typography>
    </Box>
  )
}
