import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { vi } from 'vitest';
import HomePage from './HomePage';

vi.mock('../hooks/useAuth', () => ({
    default: () => ({ isAuthenticated: false }),
}));

describe('HomePage', () => {
    it('renders the footer links and their in-page destination', () => {
        render(
            <MemoryRouter>
                <HomePage />
            </MemoryRouter>
        );

        expect(screen.getByText('Private daily writing. Your entries stay yours.')).toBeInTheDocument();
        const footerLinks = within(screen.getByRole('navigation', { name: 'Footer navigation' }));
        expect(footerLinks.getByRole('link', { name: 'How it works' })).toHaveAttribute('href', '#how-it-works');
        expect(footerLinks.getByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/login');
        expect(footerLinks.getByRole('link', { name: 'Create account' })).toHaveAttribute('href', '/register');
        expect(document.getElementById('how-it-works')).toBeInTheDocument();
    });

    it('filters the preview entries as the search query changes', () => {
        render(
            <MemoryRouter>
                <HomePage />
            </MemoryRouter>
        );

        fireEvent.change(screen.getByRole('searchbox', { name: 'Search journal entries' }), {
            target: { value: 'backend' },
        });

        expect(screen.getByRole('heading', { name: 'Notes from today' })).toBeInTheDocument();
        expect(screen.queryByRole('heading', { name: 'Weekly check-in' })).not.toBeInTheDocument();
        expect(screen.queryByRole('heading', { name: 'Quiet evening reflection' })).not.toBeInTheDocument();
    });
});
