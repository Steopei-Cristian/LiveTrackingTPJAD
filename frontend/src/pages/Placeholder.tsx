import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'

/**
 * Stands in for a page until its track builds it.
 *
 * @param props - Component props.
 * @param props.title - Page heading.
 * @param props.owner - Name of the track that will build the page.
 * @returns The placeholder element.
 */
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
