import { useState } from 'react';
import { Link } from 'react-router-dom';
import useAuth from '../hooks/useAuth';
import '../styles/landing.css';

const previewEntries = [
    {
        title: 'Weekly check-in',
        date: 'June 4, 2026',
        dateTime: '2026-06-04',
        excerpt: 'Energy and mood felt steadier after keeping mornings offline.',
    },
    {
        title: 'Notes from today',
        date: 'June 3, 2026',
        dateTime: '2026-06-03',
        excerpt: 'Outlined the backend API milestones and next steps to finish.',
    },
    {
        title: 'Quiet evening reflection',
        date: 'June 2, 2026',
        dateTime: '2026-06-02',
        excerpt: 'Captured a few thoughts before wrapping up the week.',
    },
];

const features = [
    {
        title: 'How it works',
        description:
            'Type a journal entry, save it, and search across your notes any time. The design stays quiet so you can focus.',
    },
    {
        title: 'Simple and focused',
        description:
            'Built for plain daily writing without complex menus, nested folders, or visual clutter.',
    },
    {
        title: 'Always accessible',
        description:
            'Your personal archive stays organized and searchable whenever you want to revisit an earlier day.',
    },
];

export default function HomePage() {
    const { isAuthenticated } = useAuth();
    const [search, setSearch] = useState('');
    const normalizedSearch = search.trim().toLowerCase();
    const filteredEntries = previewEntries.filter((entry) =>
        `${entry.title} ${entry.date} ${entry.excerpt}`.toLowerCase().includes(normalizedSearch)
    );

    return (
        <div className="landing-page">
            <header className="landing-header">
                <div className="landing-container landing-header__inner">
                    <Link to="/" className="landing-wordmark">
                        JournalFlow
                    </Link>
                    <nav className="landing-header__links" aria-label="Main navigation">
                        <Link className="landing-login-link" to="/login">
                            Login
                        </Link>
                        <Link className="landing-button landing-button--primary landing-header__cta" to="/register">
                            Get Started
                        </Link>
                    </nav>
                </div>
            </header>

            <main className="landing-main">
                <section className="landing-container landing-hero" aria-labelledby="landing-title">
                    <div className="landing-hero__copy">
                        <p className="landing-eyebrow">Private journal writing with no extra noise</p>
                        <h1 id="landing-title">Write and find your notes in one clear place</h1>
                        <p className="landing-hero__description">
                            Keep your daily journal in a quiet, distraction-free space. Capture thoughts in seconds and revisit any memory whenever you need it.
                        </p>
                        <div className="landing-hero__actions">
                            {isAuthenticated ? (
                                <Link className="landing-button landing-button--primary" to="/dashboard">
                                    Open dashboard
                                </Link>
                            ) : (
                                <>
                                    <Link className="landing-button landing-button--primary" to="/register">
                                        Create account
                                    </Link>
                                    <Link className="landing-button landing-button--secondary" to="/login">
                                        Sign in
                                    </Link>
                                </>
                            )}
                        </div>
                    </div>

                    <section className="landing-preview" aria-labelledby="landing-preview-title">
                        <div className="landing-preview__header">
                            <h2 id="landing-preview-title">Journal entries</h2>
                            <label className="landing-search">
                                <span className="landing-search__icon" aria-hidden="true" />
                                <input
                                    type="search"
                                    value={search}
                                    onChange={(event) => setSearch(event.target.value)}
                                    placeholder="Search: mood"
                                    aria-label="Search journal entries"
                                />
                            </label>
                        </div>
                        <div className="landing-preview__entries" aria-live="polite">
                            {filteredEntries.length > 0 ? (
                                filteredEntries.map((entry) => (
                                    <article className="landing-entry" key={entry.title}>
                                        <div className="landing-entry__heading">
                                            <h3>{entry.title}</h3>
                                            <time dateTime={entry.dateTime}>{entry.date}</time>
                                        </div>
                                        <p>{entry.excerpt}</p>
                                    </article>
                                ))
                            ) : (
                                <p className="landing-preview__empty">No entries match your search.</p>
                            )}
                        </div>
                    </section>
                </section>

                <section id="how-it-works" className="landing-features" aria-label="JournalFlow features">
                    <div className="landing-container landing-features__grid">
                        {features.map((feature) => (
                            <article className="landing-feature" key={feature.title}>
                                <h2>{feature.title}</h2>
                                <p>{feature.description}</p>
                            </article>
                        ))}
                    </div>
                </section>
            </main>

            <footer className="landing-footer">
                <div className="landing-container landing-footer__inner">
                    <div className="landing-footer__identity">
                        <span className="landing-footer__brand">JournalFlow</span>
                        <p>Private daily writing. Your entries stay yours.</p>
                        <p>© 2026 JournalFlow</p>
                    </div>
                    <nav className="landing-footer__links" aria-label="Footer navigation">
                        <a href="#how-it-works">How it works</a>
                        <Link to="/login">Sign in</Link>
                        <Link to="/register">Create account</Link>
                    </nav>
                </div>
            </footer>
        </div>
    );
}
