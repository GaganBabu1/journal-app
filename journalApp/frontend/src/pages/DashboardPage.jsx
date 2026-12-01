import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import JournalList from '../components/Journal/JournalList';
import SearchBar from '../components/Journal/SearchBar';
import useJournals from '../hooks/useJournals';
import '../styles/workspace.css';

export default function DashboardPage() {
    const { entries, meta, loading, error, loadEntries, deleteEntry } = useJournals();
    const [query, setQuery] = useState('');

    useEffect(() => {
        const normalizedQuery = query.trim();
        loadEntries(normalizedQuery ? { q: normalizedQuery } : {});
    }, [loadEntries, query]);

    const onSearch = (value) => {
        setQuery(value);
    };

    const onDelete = async (id) => {
        const confirmed = window.confirm('Delete this journal entry?');
        if (!confirmed) {
            return;
        }

        await deleteEntry(id);
    };

    return (
        <div className="workspace-dashboard">
            <header className="workspace-dashboard__header">
                <div className="workspace-dashboard__title">
                    <h1>Journal entries</h1>
                    <span className="workspace-count">
                        {meta?.totalElements ?? entries.length} {meta?.totalElements === 1 || (!meta && entries.length === 1) ? 'entry' : 'entries'}
                    </span>
                </div>
                <Link to="/journals/new" className="workspace-primary-button">
                    + New entry
                </Link>
            </header>

            <SearchBar onSearch={onSearch} query={query} />

            {error && (
                <div className="workspace-error" role="alert">
                    {error}
                </div>
            )}

            <div className="workspace-entry-list">
                <JournalList entries={entries} loading={loading} onDelete={onDelete} />
            </div>
        </div>
    );
}