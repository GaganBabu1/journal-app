import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { vi } from 'vitest';
import Register from './Register';

const mockRegister = vi.fn();
const mockNavigate = vi.fn();

vi.mock('../../hooks/useAuth', () => ({
    default: () => ({ register: mockRegister }),
}));

vi.mock('react-router-dom', async () => {
    const actual = await vi.importActual('react-router-dom');
    return {
        ...actual,
        useNavigate: () => mockNavigate,
    };
});

describe('Register', () => {
    beforeEach(() => {
        mockRegister.mockReset();
        mockNavigate.mockReset();
    });

    it('validates matching passwords before registering and redirects on success', async () => {
        const user = userEvent.setup();
        mockRegister.mockResolvedValue({});
        render(
            <MemoryRouter>
                <Register />
            </MemoryRouter>
        );

        await user.type(screen.getByLabelText('Full name'), '  Ada Lovelace  ');
        await user.type(screen.getByLabelText('Email address'), ' ada@example.com ');
        await user.type(screen.getByLabelText('New password'), 'secret123');
        await user.type(screen.getByLabelText('Confirm password'), 'different');
        await user.click(screen.getByRole('button', { name: 'Create account' }));

        expect(screen.getByText('Passwords do not match.')).toBeInTheDocument();
        expect(mockRegister).not.toHaveBeenCalled();

        await user.clear(screen.getByLabelText('Confirm password'));
        await user.type(screen.getByLabelText('Confirm password'), 'secret123');
        await user.click(screen.getByRole('button', { name: 'Create account' }));

        expect(mockRegister).toHaveBeenCalledWith('Ada Lovelace', 'ada@example.com', 'secret123');
        expect(mockNavigate).toHaveBeenCalledWith('/login');
    });
});
