import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { getErrorMessage } from '../../services/api';
import journalService from '../../services/journalService';
import '../../styles/workspace.css';

function formatDate(value) {
	if (!value) {
		return '';
	}
	const date = new Date(value);
	return Number.isNaN(date.getTime()) ? '' : date.toLocaleString();
}

export default function JournalDetail() {
	const { id } = useParams();
	const navigate = useNavigate();
	const [entry, setEntry] = useState(null);
	const [loading, setLoading] = useState(true);
	const [error, setError] = useState('');

	useEffect(() => {
		(async () => {
			try {
				setLoading(true);
				const result = await journalService.getById(id);
				setEntry(result);
			} catch (err) {
				setError(getErrorMessage(err, 'Failed to load journal entry'));
			} finally {
				setLoading(false);
			}
		})();
	}, [id]);

	const onDelete = async () => {
		const confirmed = window.confirm('Delete this journal entry?');
		if (!confirmed) {
			return;
		}

		try {
			await journalService.remove(id);
			navigate('/dashboard');
		} catch (err) {
			setError(getErrorMessage(err, 'Failed to delete entry'));
		}
	};

	if (loading) {
		return <p className="workspace-status workspace-detail-status">Loading entry...</p>;
	}

	if (error) {
		return <p className="workspace-error workspace-detail-status" role="alert">{error}</p>;
	}

	if (!entry) {
		return <p className="workspace-status workspace-detail-status">Entry not found.</p>;
	}

	return (
		<div className="workspace-detail-page">
			<article className="workspace-detail-sheet">
				<header className="workspace-detail-header">
					<div>
						<p className="workspace-writing-date">Journal entry</p>
						<h1>{entry.title || 'Untitled entry'}</h1>
						<p className="workspace-detail-date">{formatDate(entry.updatedAt || entry.createdAt)}</p>
					</div>
					<div className="workspace-detail-actions">
						<Link to={`/journals/${id}/edit`} className="workspace-secondary-button">
							Edit
						</Link>
						<button type="button" className="workspace-delete" onClick={onDelete}>
							Delete
						</button>
					</div>
				</header>
				<div className="workspace-detail-content">{entry.content}</div>
				<footer className="workspace-detail-footer">
					<Link to="/dashboard">← Back to entries</Link>
				</footer>
			</article>
		</div>
	);
}
