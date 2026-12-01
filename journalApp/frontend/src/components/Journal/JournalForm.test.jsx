import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { vi } from 'vitest';
import JournalForm from './JournalForm';
import journalService from '../../services/journalService';

vi.mock('../../services/journalService', () => ({
	default: {
		create: vi.fn(),
		getById: vi.fn(),
		update: vi.fn(),
	},
}));

function renderForm(path = '/journals/new') {
	return render(
		<MemoryRouter initialEntries={[path]}>
			<Routes>
				<Route path="/journals/new" element={<JournalForm />} />
				<Route path="/journals/:id/edit" element={<JournalForm />} />
				<Route path="/dashboard" element={<p>Dashboard</p>} />
				<Route path="/journals/:id" element={<p>Entry detail</p>} />
			</Routes>
		</MemoryRouter>
	);
}

describe('JournalForm', () => {
	beforeEach(() => {
		vi.clearAllMocks();
	});

	it('counts words and creates an entry before returning to the dashboard', async () => {
		const user = userEvent.setup();
		journalService.create.mockResolvedValue({ id: '1' });
		renderForm();

		await user.type(screen.getByRole('textbox', { name: 'Entry title' }), '  Morning notes  ');
		await user.type(screen.getByRole('textbox', { name: 'Entry content' }), 'A quiet start today');
		expect(screen.getByText('4 words')).toBeInTheDocument();

		await user.click(screen.getByRole('button', { name: 'Save entry' }));

		await waitFor(() => {
			expect(journalService.create).toHaveBeenCalledWith({
				title: 'Morning notes',
				content: 'A quiet start today',
			});
		});
		expect(await screen.findByText('Dashboard')).toBeInTheDocument();
	});

	it('loads and updates an existing entry', async () => {
		const user = userEvent.setup();
		journalService.getById.mockResolvedValue({ title: 'Old title', content: 'Old content' });
		journalService.update.mockResolvedValue({ id: '42' });
		renderForm('/journals/42/edit');

		const titleInput = await screen.findByRole('textbox', { name: 'Entry title' });
		expect(titleInput).toHaveValue('Old title');
		await user.clear(titleInput);
		await user.type(titleInput, 'Updated title');
		await user.click(screen.getByRole('button', { name: 'Save entry' }));

		await waitFor(() => {
			expect(journalService.update).toHaveBeenCalledWith('42', {
				title: 'Updated title',
				content: 'Old content',
			});
		});
		expect(await screen.findByText('Entry detail')).toBeInTheDocument();
	});
});