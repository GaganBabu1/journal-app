import { Link } from 'react-router-dom';
import '../../styles/auth.css';

export default function AuthLayout({ eyebrow, title, description, linkText, linkTo, children }) {
    return (
        <div className="auth-page">
            <header className="auth-header">
                <div className="auth-container auth-header__inner">
                    <Link to="/" className="auth-wordmark">
                        JournalFlow
                    </Link>
                    <Link to={linkTo} className="auth-header__link">
                        {linkText}
                    </Link>
                </div>
            </header>

            <div className="auth-container auth-layout">
                <section className="auth-editorial" aria-labelledby="auth-editorial-title">
                    <p className="auth-eyebrow">{eyebrow}</p>
                    <h1 id="auth-editorial-title">{title}</h1>
                    <p className="auth-editorial__description">{description}</p>
                </section>
                {children}
            </div>
        </div>
    );
}
