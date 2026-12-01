import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { getErrorMessage } from '../../services/api';
import journalService from '../../services/journalService';
import JournalTopBar from './JournalTopBar';
import '../../styles/workspace.css';

export default function JournalForm() {
	const navigate = useNavigate();
	const { id } = useParams();
	const isEditMode = Boolean(id);

	const [form, setForm] = useState({ title: '', content: '' });
	const [loading, setLoading] = useState(isEditMode);
	const [submitting, setSubmitting] = useState(false);
	const [error, setError] = useState('');
	const wordCount = form.content.trim() ? form.content.trim().split(/\s+/).length : 0;

	useEffect(() => {
		if (!isEditMode) {
			return;
		}

		(async () => {
			try {
				setLoading(true);
				const entry = await journalService.getById(id);
				setForm({
					title: entry?.title ?? '',
					content: entry?.content ?? '',
				});
			} catch (err) {
				setError(getErrorMessage(err, 'Failed to load entry'));
			} finally {
				setLoading(false);
			}
		})();
	}, [id, isEditMode]);

	const onChange = (event) => {
		const { name, value } = event.target;
		setForm((prev) => ({ ...prev, [name]: value }));
	};

	const onSubmit = async (event) => {
		event.preventDefault();
		setError('');

		if (!form.title.trim() || !form.content.trim()) {
			setError('Title and content are required.');
			return;
		}

		try {
			setSubmitting(true);
			const payload = {
				title: form.title.trim(),
				content: form.content.trim(),
			};

			if (isEditMode) {
				await journalService.update(id, payload);
				navigate(`/journals/${id}`);
			} else {
				await journalService.create(payload);
				navigate('/dashboard');
			}
		} catch (err) {
			setError(getErrorMessage(err, 'Failed to save entry'));
		} finally {
			setSubmitting(false);
		}
	};

	return (
		<div className="workspace-editor">
			<JournalTopBar isEditMode={isEditMode} />
			{loading ? (
				<p className="workspace-status workspace-editor__status">Loading entry...</p>
			) : (
				<form className="workspace-writing-sheet" onSubmit={onSubmit}>
					<p className="workspace-writing-date">
						{new Date().toLocaleDateString(undefined, {
							weekday: 'long',
							month: 'long',
							day: 'numeric',
							year: 'numeric',
						})}
					</p>
					<input
						className="workspace-writing-title"
						name="title"
						type="text"
						value={form.title}
						onChange={onChange}
						placeholder="Entry title..."
						aria-label="Entry title"
					/>
					<hr className="workspace-writing-divider" />
					<textarea
						className="workspace-writing-content"
						name="content"
						value={form.content}
						onChange={onChange}
						rows={14}
						placeholder="Start writing..."
						aria-label="Entry content"
					/>

					{error && <p className="workspace-error" role="alert">{error}</p>}

					<div className="workspace-writing-actions">
						<p>{wordCount} {wordCount === 1 ? 'word' : 'words'}</p>
						<div className="workspace-writing-actions__buttons">
							<Link to={isEditMode ? `/journals/${id}` : '/dashboard'} className="workspace-secondary-button">
								Cancel
							</Link>
							<button className="workspace-primary-button" type="submit" disabled={submitting}>
								{submitting ? 'Saving...' : 'Save entry'}
							</button>
						</div>
					</div>
				</form>
			)}
		</div>
	);
}
