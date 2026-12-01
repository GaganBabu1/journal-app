import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import useAuth from '../../hooks/useAuth';
import { getErrorMessage } from '../../services/api';

export default function Register() {
    const navigate = useNavigate();
    const { register } = useAuth();

    const [form, setForm] = useState({
        name: '',
        email: '',
        password: '',
        confirmPassword: '',
    });
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const onChange = (event) => {
        const { name, value } = event.target;
        setForm((prev) => ({ ...prev, [name]: value }));
    };

    const onSubmit = async (event) => {
        event.preventDefault();
        setError('');

        if (!form.name || !form.email || !form.password || !form.confirmPassword) {
            setError('All fields are required.');
            return;
        }

        if (form.password !== form.confirmPassword) {
            setError('Passwords do not match.');
            return;
        }

        try {
            setLoading(true);
            await register(form.name.trim(), form.email.trim(), form.password);
            navigate('/login');
        } catch (err) {
            setError(getErrorMessage(err, 'Registration failed'));
        } finally {
            setLoading(false);
        }
    };

    return (
        <AuthLayout
            eyebrow="Private by default"
            title="Start your quiet daily journal"
            description="Capture your thoughts in seconds and keep your personal archive searchable across years."
            linkText="Sign in"
            linkTo="/login"
        >
                <section className="auth-card" aria-labelledby="auth-card-title">
                    <h2 id="auth-card-title" className="auth-card__title">Create a new account</h2>
                    <form className="auth-form" onSubmit={onSubmit}>
                        <div className="auth-field">
                            <label htmlFor="register-name">Full name</label>
                            <input
                                id="register-name"
                                type="text"
                                name="name"
                                value={form.name}
                                onChange={onChange}
                                placeholder="Full name"
                                aria-label="Full name"
                            />
                        </div>

                        <div className="auth-field">
                            <label htmlFor="register-email">Email address</label>
                            <input
                                id="register-email"
                                type="email"
                                name="email"
                                value={form.email}
                                onChange={onChange}
                                placeholder="Email address"
                                aria-label="Email address"
                            />
                        </div>

                        <div className="auth-field">
                            <label htmlFor="register-password">New password</label>
                            <input
                                id="register-password"
                                type="password"
                                name="password"
                                value={form.password}
                                onChange={onChange}
                                placeholder="New password"
                                aria-label="New password"
                            />
                        </div>

                        <div className="auth-field">
                            <label htmlFor="register-confirm-password">Confirm password</label>
                            <input
                                id="register-confirm-password"
                                type="password"
                                name="confirmPassword"
                                value={form.confirmPassword}
                                onChange={onChange}
                                placeholder="Confirm password"
                                aria-label="Confirm password"
                            />
                        </div>

                        {error && <p className="auth-error" role="alert">{error}</p>}

                        <button className="auth-submit" type="submit" disabled={loading}>
                            {loading ? 'Creating account...' : 'Create account'}
                        </button>
                    </form>

                    <p className="auth-switch">
                        Already have an account?{' '}
                        <Link to="/login">Sign in</Link>
                    </p>
                </section>
        </AuthLayout>
    );
}