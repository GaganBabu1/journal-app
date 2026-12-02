import { useCallback, useEffect, useState } from 'react';
import { getErrorMessage } from '../services/api';
import reflectionService from '../services/reflectionService';
import '../styles/workspace.css';

const HISTORY_PAGE_SIZE = 10;

function getReflectionErrorMessage(error, fallback) {
	switch (error?.response?.status) {
		case 429:
			return 'Too many requests. Please wait a moment and try again.';
		case 502:
			return "The AI provider couldn't process this request. Please try again.";
		case 504:
			return 'The AI provider took too long to respond. Please try a shorter date range.';
		default:
			return getErrorMessage(error, fallback);
	}
}

function formatLocalDate(date) {
	const year = date.getFullYear();
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');
	return `${year}-${month}-${day}`;
}

function getDefaultDates() {
	const end = new Date();
	const start = new Date(end);
	start.setDate(start.getDate() - 6);
	return {
		startDate: formatLocalDate(start),
		endDate: formatLocalDate(end),
	};
}

function splitLines(value) {
	return value.split('\n').map((line) => line.trim()).filter(Boolean);
}

export default function ReflectionsPage() {
	const defaults = getDefaultDates();
	const [startDate, setStartDate] = useState(defaults.startDate);
	const [endDate, setEndDate] = useState(defaults.endDate);
	const [consentAccepted, setConsentAccepted] = useState(false);
	const [draft, setDraft] = useState(null);
	const [loading, setLoading] = useState(false);
	const [saving, setSaving] = useState(false);
	const [error, setError] = useState('');
	const [saved, setSaved] = useState(false);
	const [savedReflections, setSavedReflections] = useState([]);
	const [historyPage, setHistoryPage] = useState(0);
	const [historyTotal, setHistoryTotal] = useState(0);
	const [historyHasMore, setHistoryHasMore] = useState(false);
	const [historyLoading, setHistoryLoading] = useState(true);
	const [historyLoadingMore, setHistoryLoadingMore] = useState(false);
	const [historyError, setHistoryError] = useState('');

	const loadSavedReflections = useCallback(async (page = 0, append = false) => {
		if (append) {
			setHistoryLoadingMore(true);
		} else {
			setHistoryLoading(true);
		}
		setHistoryError('');

		try {
			const result = await reflectionService.listSaved(page, HISTORY_PAGE_SIZE);
			setSavedReflections((current) => (
				append ? [...current, ...result.reflections] : result.reflections
			));
			setHistoryPage(result.page);
			setHistoryTotal(result.totalElements);
			setHistoryHasMore(!result.last);
		} catch (requestError) {
			setHistoryError(getErrorMessage(requestError, 'Could not load saved reflections.'));
		} finally {
			setHistoryLoading(false);
			setHistoryLoadingMore(false);
		}
	}, []);

	useEffect(() => {
		void loadSavedReflections();
	}, [loadSavedReflections]);

	const handleGenerate = async (event) => {
		event.preventDefault();
		setError('');
		setSaved(false);
		setDraft(null);
		setLoading(true);

		try {
			const result = await reflectionService.generate({
				startDate,
				endDate,
				consentAccepted,
			});
			setDraft({
				summary: result.summary,
				themes: result.themes,
				prompts: result.prompts,
				entryCount: result.entryCount,
			});
		} catch (requestError) {
			setError(getReflectionErrorMessage(requestError, 'Could not generate a reflection. Please try again.'));
		} finally {
			setLoading(false);
		}
	};

	const handleSave = async (event) => {
		event.preventDefault();
		if (!draft) {
			return;
		}

		setError('');
		setSaving(true);
		try {
			await reflectionService.save({
				startDate,
				endDate,
				summary: draft.summary,
				themes: draft.themes,
				prompts: draft.prompts,
			});
			setSaved(true);
			setDraft(null);
			await loadSavedReflections();
		} catch (requestError) {
			setError(getReflectionErrorMessage(requestError, 'Could not save this reflection. Please try again.'));
		} finally {
			setSaving(false);
		}
	};

	const handleDiscard = () => {
		setDraft(null);
		setError('');
		setSaved(false);
	};

	return (
		<div className="reflection-page">
			<header className="reflection-page__header">
				<p className="reflection-page__eyebrow">A moment to look back</p>
				<h1>AI reflection</h1>
				<p>Choose a period from your journal and turn it into a thoughtful reflection.</p>
			</header>

			<form className="reflection-form" onSubmit={handleGenerate}>
				<div className="reflection-date-range">
					<label className="reflection-field">
						<span>From</span>
						<input
							type="date"
							aria-label="Start date"
							value={startDate}
							max={endDate || undefined}
							onChange={(event) => setStartDate(event.target.value)}
							disabled={loading || saving || Boolean(draft)}
							required
						/>
					</label>
					<label className="reflection-field">
						<span>Through</span>
						<input
							type="date"
							aria-label="End date"
							value={endDate}
							min={startDate || undefined}
							onChange={(event) => setEndDate(event.target.value)}
							disabled={loading || saving || Boolean(draft)}
							required
						/>
					</label>
				</div>

				<div className="reflection-disclosure" role="note">
					<strong>Your privacy matters.</strong>
					<span>
						When you generate a reflection, the selected journal entry dates, titles, and text are sent to
						the configured external AI provider. Only the entries in this date range are included.
					</span>
				</div>

				<label className="reflection-consent">
					<input
						type="checkbox"
						checked={consentAccepted}
						onChange={(event) => setConsentAccepted(event.target.checked)}
						disabled={loading || saving || Boolean(draft)}
					/>
					<span>I understand and consent to sending these selected entries to the AI provider.</span>
				</label>

				<button
					type="submit"
					className="workspace-primary-button"
					disabled={!startDate || !endDate || !consentAccepted || loading || saving || Boolean(draft)}
				>
					{loading ? 'Generating reflection…' : 'Generate reflection'}
				</button>
			</form>

			{loading && (
				<p className="reflection-status" role="status">
					Reading your selected entries and preparing a reflection…
				</p>
			)}

			{error && (
				<div className="workspace-error reflection-error" role="alert">
					{error}
				</div>
			)}

			{saved && (
				<p className="reflection-status reflection-status--saved" role="status">
					Reflection saved to your saved reflections.
				</p>
			)}

			{draft && (
				<section className="reflection-review" aria-labelledby="reflection-review-title">
					<div className="reflection-review__heading">
						<div>
							<p className="reflection-page__eyebrow">Your draft</p>
							<h2 id="reflection-review-title">Review and edit</h2>
						</div>
						{draft.entryCount != null && (
							<span className="workspace-count">
								{draft.entryCount} {draft.entryCount === 1 ? 'entry' : 'entries'}
							</span>
						)}
					</div>

					<form onSubmit={handleSave}>
						<label className="reflection-field">
							<span>Summary</span>
							<textarea
								value={draft.summary}
								rows={5}
								onChange={(event) => setDraft({ ...draft, summary: event.target.value })}
							/>
						</label>
						<label className="reflection-field">
							<span>Themes (one per line)</span>
							<textarea
								value={draft.themes.join('\n')}
								rows={4}
								onChange={(event) => setDraft({ ...draft, themes: splitLines(event.target.value) })}
							/>
						</label>
						<label className="reflection-field">
							<span>Reflection prompts (one per line)</span>
							<textarea
								value={draft.prompts.join('\n')}
								rows={4}
								onChange={(event) => setDraft({ ...draft, prompts: splitLines(event.target.value) })}
							/>
						</label>
						<div className="reflection-review__actions">
							<button
								type="button"
								className="workspace-secondary-button"
								onClick={handleDiscard}
								disabled={saving}
							>
								Discard
							</button>
							<button
								type="submit"
								className="workspace-primary-button"
								disabled={saving || !draft.summary.trim()}
							>
								{saving ? 'Saving…' : 'Save reflection'}
							</button>
						</div>
					</form>
				</section>
			)}

			<section className="reflection-history" aria-labelledby="reflection-history-title">
				<div className="reflection-review__heading">
					<div>
						<p className="reflection-page__eyebrow">Your archive</p>
						<h2 id="reflection-history-title">Saved reflections</h2>
					</div>
					{!historyLoading && historyTotal > 0 && (
						<span className="workspace-count">{historyTotal} saved</span>
					)}
				</div>

				{historyLoading && (
					<p className="reflection-status" role="status">Loading saved reflections…</p>
				)}
				{historyError && (
					<div className="workspace-error reflection-error" role="alert">{historyError}</div>
				)}
				{!historyLoading && !historyError && savedReflections.length === 0 && (
					<p className="reflection-history__empty">No saved reflections yet. Save a reflection and it will appear here.</p>
				)}

				{savedReflections.length > 0 && (
					<div className="reflection-history__list">
						{savedReflections.map((reflection) => (
							<article className="reflection-history__card" key={reflection.id}>
								<p className="reflection-history__range">
									{reflection.startDate} – {reflection.endDate}
								</p>
								<h3>{reflection.summary}</h3>
								{reflection.themes.length > 0 && (
									<div className="reflection-history__section">
										<h4>Recurring themes</h4>
										<ul>
											{reflection.themes.map((theme, index) => (
												<li key={`${theme}-${index}`}>{theme}</li>
											))}
										</ul>
									</div>
								)}
								{reflection.prompts.length > 0 && (
									<div className="reflection-history__section">
										<h4>Reflection prompts</h4>
										<ul>
											{reflection.prompts.map((prompt, index) => (
												<li key={`${prompt}-${index}`}>{prompt}</li>
											))}
										</ul>
									</div>
								)}
							</article>
						))}
					</div>
				)}

				{historyHasMore && !historyLoading && (
					<button
						type="button"
						className="workspace-secondary-button reflection-history__load-more"
						onClick={() => void loadSavedReflections(historyPage + 1, true)}
						disabled={historyLoadingMore}
					>
						{historyLoadingMore ? 'Loading…' : 'Load more saved reflections'}
					</button>
				)}
			</section>
		</div>
	);
}
