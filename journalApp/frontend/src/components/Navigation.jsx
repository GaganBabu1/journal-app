import { Link, useLocation, useNavigate } from 'react-router-dom';
import useAuth from '../hooks/useAuth';
import '../styles/workspace.css';

export default function Navigation() {
    const navigate = useNavigate();
    const { pathname } = useLocation();
    const { isAuthenticated, user, logout } = useAuth();

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    return (
        <header className={isAuthenticated ? 'workspace-nav' : 'top-nav'}>
            <div className={isAuthenticated ? 'workspace-nav__inner' : 'top-nav__inner'}>
                <Link to={isAuthenticated ? '/dashboard' : '/'} className={isAuthenticated ? 'workspace-nav__brand' : 'brand'}>
                    JournalFlow
                </Link>

                <nav className={isAuthenticated ? 'workspace-nav__links' : 'top-nav__links'}>
                    {isAuthenticated ? (
                        <>
                            <Link
                                to="/dashboard"
                                className={`workspace-nav__link${pathname === '/dashboard' || pathname.startsWith('/journals/') ? ' is-active' : ''}`}
                            >
                                Entries
                            </Link>
                            <Link
                                to="/journals/new"
                                className={`workspace-nav__link${pathname === '/journals/new' ? ' is-active' : ''}`}
                            >
                                New entry
                            </Link>
                            <Link
                                to="/reflections"
                                className={`workspace-nav__link${pathname === '/reflections' ? ' is-active' : ''}`}
                            >
                                Reflections
                            </Link>
                        </>
                    ) : (
                        <>
                            <Link to="/login" className="nav-link nav-link--login">Login</Link>
                            <Link to="/register" className="nav-register-btn">Get Started</Link>
                        </>
                    )}
                </nav>
                {isAuthenticated ? (
                    <div className="workspace-nav__account">
                        <span className="workspace-nav__user">{user?.name || user?.email || 'User'}</span>
                        <button type="button" className="workspace-nav__logout" onClick={handleLogout}>
                            Log out
                        </button>
                    </div>
                ) : null}
            </div>
        </header>
    );
}