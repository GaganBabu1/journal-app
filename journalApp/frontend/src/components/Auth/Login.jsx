import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import useAuth from '../../hooks/useAuth';
import { getErrorMessage } from '../../services/api';

export default function Login() {
    const navigate = useNavigate();
    const { login } = useAuth();

    const [form, setForm] = useState({ email: '', password: '' });
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const onChange = (event) => {
        const { name, value } = event.target;
        setForm((prev) => ({ ...prev, [name]: value }));
    };

    const onSubmit = async (event) => {
        event.preventDefault();
        setError('');

        if (!form.email || !form.password) {
            setError('Email and password are required.');
            return;
        }

        try {
            setLoading(true);
            await login(form.email.trim(), form.password);
            navigate('/dashboard');
        } catch (err) {
            setError(getErrorMessage(err, 'Login failed'));
        } finally {
            setLoading(false);
        }
    };

    return (
        <AuthLayout
            eyebrow="Welcome back"
            title="Log in to continue writing"
            description="Pick up where you left off and revisit your private entries."
            linkText="Create account"
            linkTo="/register"
        >
                <section className="auth-card" aria-labelledby="auth-card-title">
                    <h2 id="auth-card-title" className="auth-card__title">Sign in</h2>
                    <form className="auth-form" onSubmit={onSubmit}>
                        <div className="auth-field">
                            <label htmlFor="login-email">Email address</label>
                            <input
                                id="login-email"
                                type="email"
                                name="email"
                                value={form.email}
                                onChange={onChange}
                                placeholder="Email address"
                                aria-label="Email address"
                            />
                        </div>

                        <div className="auth-field">
                            <label htmlFor="login-password">Password</label>
                            <input
                                id="login-password"
                                type="password"
                                name="password"
                                value={form.password}
                                onChange={onChange}
                                placeholder="Password"
                                aria-label="Password"
                            />
                        </div>

                        {error && <p className="auth-error" role="alert">{error}</p>}

                        <button className="auth-submit" type="submit" disabled={loading}>
                            {loading ? 'Logging in...' : 'Sign in'}
                        </button>
                    </form>

                    <p className="auth-switch">
                        New to JournalFlow?{' '}
                        <Link to="/register">Create an account</Link>
                    </p>
                </section>
        </AuthLayout>
    );
}