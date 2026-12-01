import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { vi } from 'vitest';
import DashboardPage from './DashboardPage';

const mockLoadEntries = vi.fn();
const mockDeleteEntry = vi.fn();
const mockUseJournals = vi.fn();

vi.mock('../hooks/useJournals', () => ({
	default: () => mockUseJournals(),
}));

describe('DashboardPage', () => {
	beforeEach(() => {
		mockLoadEntries.mockReset();
		mockDeleteEntry.mockReset();
		mockUseJournals.mockReset();
		window.confirm = vi.fn(() => true);
		mockUseJournals.mockReturnValue({
			entries: [
				{
					id: '1',
					title: 'First entry',
					content: 'Today was productive',
					createdAt: '2026-01-01T10:00:00.000Z',
				},
			],
			meta: { page: 0, totalPages: 1, totalElements: 1 },
			loading: false,
			error: '',
			loadEntries: mockLoadEntries,
			deleteEntry: mockDeleteEntry,
		});
	});

	it('loads entries on mount and renders the archive', () => {
		render(
			<MemoryRouter>
				<DashboardPage />
			</MemoryRouter>
		);

		expect(mockLoadEntries).toHaveBeenCalledWith({});
		expect(screen.getByText('First entry')).toBeInTheDocument();
		expect(screen.getByRole('heading', { name: 'Journal entries' })).toBeInTheDocument();
		expect(screen.getByText(/1\s+entry/i)).toBeInTheDocument();
		expect(screen.getByRole('link', { name: 'Read' })).toHaveAttribute('href', '/journals/1');
	});

	it('loads matching entries as the search query changes', async () => {
		render(
			<MemoryRouter>
				<DashboardPage />
			</MemoryRouter>
		);

		fireEvent.change(screen.getByRole('searchbox', { name: 'Search journal entries' }), {
			target: { value: 'productive words ' },
		});
		expect(screen.getByRole('searchbox', { name: 'Search journal entries' })).toHaveValue('productive words ');

		await waitFor(() => {
			expect(mockLoadEntries).toHaveBeenLastCalledWith({ q: 'productive words' });
		});
	});

	it('deletes an entry after confirmation', async () => {
		render(
			<MemoryRouter>
				<DashboardPage />
			</MemoryRouter>
		);

		await userEvent.click(screen.getByRole('button', { name: 'Delete' }));

		expect(window.confirm).toHaveBeenCalled();
		expect(mockDeleteEntry).toHaveBeenCalledWith('1');
	});
});
