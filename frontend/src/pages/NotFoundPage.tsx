import { Link } from 'react-router-dom'
import { EmptyState } from '../components/Feedback'

export function NotFoundPage() {
  return (
    <EmptyState
      title="Page not found"
      description="The page you're looking for doesn't exist."
      action={<Link to="/" className="text-sm font-medium text-blue-700 hover:underline">Go to your home page</Link>}
    />
  )
}
