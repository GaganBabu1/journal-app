import { Link } from 'react-router-dom';

export default function JournalTopBar({ isEditMode }) {
    const today = new Date().toLocaleDateString(undefined, {
        month: 'short',
        day: 'numeric',
        year: 'numeric',
    });

    return (
        <header className="workspace-editor-bar">
            <div className="workspace-editor-bar__inner">
                <Link to="/dashboard">← Back to entries</Link>
                <span>{isEditMode ? 'Editing' : 'Draft'} · {today}</span>
            </div>
        </header>
    );
}