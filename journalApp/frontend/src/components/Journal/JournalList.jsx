import { Link } from 'react-router-dom';

function formatDate(value) {
	if (!value) {
		return 'No date';
	}
	const date = new Date(value);
	return Number.isNaN(date.getTime())
		? 'Invalid date'
		: date.toLocaleDateString(undefined, { month: 'long', day: 'numeric', year: 'numeric' });
}

function previewText(text, max = 180) {
	if (!text) {
		return 'No content yet.';
	}
	return text.length <= max ? text : `${text.slice(0, max)}...`;
}

export default function JournalList({ entries, loading, onDelete }) {
	if (loading) {
		return <p className="workspace-status">Loading entries...</p>;
	}

	if (!entries.length) {
		return (
			<section className="workspace-empty">
				<h2>No entries yet</h2>
				<p>Start a new entry and give your thoughts a place to land.</p>
				<Link to="/journals/new" className="workspace-primary-button">
					Write your first entry
				</Link>
			</section>
		);
	}

	return (
		<div className="workspace-entry-stack">
			{entries.map((entry) => (
				<article className="workspace-entry-card" key={entry.id}>
					<div className="workspace-entry-card__heading">
						<h2>{entry.title || 'Untitled entry'}</h2>
						<time>{formatDate(entry.updatedAt || entry.createdAt)}</time>
					</div>
					<p className="workspace-entry-card__excerpt">{previewText(entry.content)}</p>
					<div className="workspace-entry-card__actions">
						<Link to={`/journals/${entry.id}`}>
							Read
						</Link>
						<button
							type="button"
							className="workspace-delete"
							onClick={() => onDelete(entry.id)}
						>
							Delete
						</button>
					</div>
				</article>
			))}
		</div>
	);
}
