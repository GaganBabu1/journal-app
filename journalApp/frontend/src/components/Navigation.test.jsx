import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { vi } from 'vitest';
import Navigation from './Navigation';

const mockUseAuth = vi.fn();

vi.mock('../hooks/useAuth', () => ({
    default: () => mockUseAuth(),
}));

function renderWithRouter(initialPath) {
    return render(
        <MemoryRouter initialEntries={[initialPath]}>
            <Navigation />
            <Routes>
                <Route path="/" element={<p>Home destination</p>} />
                <Route path="/dashboard" element={<p>Dashboard destination</p>} />
                <Route path="/reflections" element={<p>Reflections destination</p>} />
                <Route path="/login" element={<p>Login destination</p>} />
            </Routes>
        </MemoryRouter>
    );
}

describe('Navigation', () => {
    beforeEach(() => {
        mockUseAuth.mockReset();
    });

    it('sends authenticated users to the dashboard from the JournalFlow brand', async () => {
        const user = userEvent.setup();
        mockUseAuth.mockReturnValue({
            isAuthenticated: true,
            user: { name: 'Skanda' },
            logout: vi.fn(),
        });
        renderWithRouter('/reflections');

        await user.click(screen.getByRole('link', { name: 'JournalFlow' }));

        expect(screen.getByText('Dashboard destination')).toBeInTheDocument();
    });

    it('keeps the JournalFlow brand link pointed to home for guests', async () => {
        const user = userEvent.setup();
        mockUseAuth.mockReturnValue({
            isAuthenticated: false,
            user: null,
            logout: vi.fn(),
        });
        renderWithRouter('/login');

        await user.click(screen.getByRole('link', { name: 'JournalFlow' }));

        expect(screen.getByText('Home destination')).toBeInTheDocument();
    });
});
