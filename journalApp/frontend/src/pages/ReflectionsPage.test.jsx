import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { vi } from 'vitest';
import ReflectionsPage from './ReflectionsPage';

const mockGenerate = vi.fn();
const mockSave = vi.fn();
const mockListSaved = vi.fn();

vi.mock('../services/reflectionService', () => ({
	default: {
		generate: (...args) => mockGenerate(...args),
		save: (...args) => mockSave(...args),
		listSaved: (...args) => mockListSaved(...args),
	},
}));

describe('ReflectionsPage', () => {
	beforeEach(() => {
		mockGenerate.mockReset();
		mockSave.mockReset();
		mockListSaved.mockReset().mockResolvedValue({
			reflections: [],
			page: 0,
			totalElements: 0,
			last: true,
		});
	});

	it('requires the privacy consent before generation', async () => {
		render(<ReflectionsPage />);

		expect(screen.getByRole('button', { name: 'Generate reflection' })).toBeDisabled();
		expect(screen.getByText(/sent to the configured external AI provider/i)).toBeInTheDocument();
		expect(await screen.findByText(/No saved reflections yet/)).toBeInTheDocument();
	});

	it('generates, allows editing, and saves the reflection', async () => {
		const user = userEvent.setup();
		mockListSaved
			.mockResolvedValueOnce({
				reflections: [],
				page: 0,
				totalElements: 0,
				last: true,
			})
			.mockResolvedValueOnce({
				reflections: [{
					id: 'reflection-1',
					startDate: '2026-01-01',
					endDate: '2026-01-07',
					summary: 'My edited summary.',
					themes: ['Growth', 'Rest'],
					prompts: ['What felt meaningful?'],
				}],
				page: 0,
				totalElements: 1,
				last: true,
			});
		mockGenerate.mockResolvedValue({
			summary: 'A thoughtful week.',
			themes: ['Growth'],
			prompts: ['What felt meaningful?'],
			entryCount: 2,
		});
		mockSave.mockResolvedValue({ id: 'reflection-1' });
		render(<ReflectionsPage />);
		await screen.findByText(/No saved reflections yet/);

		await user.click(screen.getByRole('checkbox'));
		await user.click(screen.getByRole('button', { name: 'Generate reflection' }));

		await screen.findByRole('heading', { name: 'Review and edit' });
		expect(mockGenerate).toHaveBeenCalledWith(expect.objectContaining({ consentAccepted: true }));

		fireEvent.change(screen.getByRole('textbox', { name: 'Summary' }), {
			target: { value: 'My edited summary.' },
		});
		fireEvent.change(screen.getByRole('textbox', { name: 'Themes (one per line)' }), {
			target: { value: 'Growth\nRest' },
		});
		await user.click(screen.getByRole('button', { name: 'Save reflection' }));

		await waitFor(() => {
			expect(mockSave).toHaveBeenCalledWith(expect.objectContaining({
				summary: 'My edited summary.',
				themes: ['Growth', 'Rest'],
			}));
		});
		expect(await screen.findByText('Reflection saved to your saved reflections.')).toBeInTheDocument();
		expect(await screen.findByRole('heading', { name: 'My edited summary.' })).toBeInTheDocument();
	});

	it('loads more saved reflections when requested', async () => {
		const user = userEvent.setup();
		mockListSaved
			.mockResolvedValueOnce({
				reflections: [{
					id: 'reflection-1',
					startDate: '2026-01-01',
					endDate: '2026-01-01',
					summary: 'First saved reflection.',
					themes: [],
					prompts: [],
				}],
				page: 0,
				totalElements: 2,
				last: false,
			})
			.mockResolvedValueOnce({
				reflections: [{
					id: 'reflection-2',
					startDate: '2026-01-02',
					endDate: '2026-01-02',
					summary: 'Second saved reflection.',
					themes: [],
					prompts: [],
				}],
				page: 1,
				totalElements: 2,
				last: true,
			});
		render(<ReflectionsPage />);

		expect(await screen.findByRole('heading', { name: 'First saved reflection.' })).toBeInTheDocument();
		await user.click(screen.getByRole('button', { name: 'Load more saved reflections' }));

		expect(await screen.findByRole('heading', { name: 'Second saved reflection.' })).toBeInTheDocument();
		expect(mockListSaved).toHaveBeenNthCalledWith(2, 1, 10);
	});

	it('shows provider errors and lets the user discard a draft', async () => {
		const user = userEvent.setup();
		mockGenerate.mockResolvedValue({
			summary: 'A summary.',
			themes: [],
			prompts: [],
			entryCount: 1,
		});
		render(<ReflectionsPage />);

		await user.click(screen.getByRole('checkbox'));
		await user.click(screen.getByRole('button', { name: 'Generate reflection' }));
		await screen.findByRole('heading', { name: 'Review and edit' });
		await user.click(screen.getByRole('button', { name: 'Discard' }));

		expect(screen.queryByRole('heading', { name: 'Review and edit' })).not.toBeInTheDocument();
	});

	it('displays API errors inline', async () => {
		const user = userEvent.setup();
		mockGenerate.mockRejectedValue({
			response: { data: { error: 'No entries found in this date range.' } },
		});
		render(<ReflectionsPage />);

		await user.click(screen.getByRole('checkbox'));
		await user.click(screen.getByRole('button', { name: 'Generate reflection' }));

		expect(await screen.findByRole('alert')).toHaveTextContent('No entries found in this date range.');
	});

	it.each([
		[429, 'Too many requests. Please wait a moment and try again.'],
		[502, "The AI provider couldn't process this request. Please try again."],
		[504, 'The AI provider took too long to respond. Please try a shorter date range.'],
	])('shows the specific generation message for HTTP %s', async (status, message) => {
		const user = userEvent.setup();
		mockGenerate.mockRejectedValue({ response: { status } });
		render(<ReflectionsPage />);

		await user.click(screen.getByRole('checkbox'));
		await user.click(screen.getByRole('button', { name: 'Generate reflection' }));

		expect(await screen.findByRole('alert')).toHaveTextContent(message);
	});

	it.each([
		[429, 'Too many requests. Please wait a moment and try again.'],
		[502, "The AI provider couldn't process this request. Please try again."],
		[504, 'The AI provider took too long to respond. Please try a shorter date range.'],
	])('shows the specific save message for HTTP %s', async (status, message) => {
		const user = userEvent.setup();
		mockGenerate.mockResolvedValue({
			summary: 'A thoughtful week.',
			themes: ['Growth'],
			prompts: ['What felt meaningful?'],
			entryCount: 1,
		});
		mockSave.mockRejectedValue({ response: { status } });
		render(<ReflectionsPage />);

		await user.click(screen.getByRole('checkbox'));
		await user.click(screen.getByRole('button', { name: 'Generate reflection' }));
		await screen.findByRole('heading', { name: 'Review and edit' });
		await user.click(screen.getByRole('button', { name: 'Save reflection' }));

		expect(await screen.findByRole('alert')).toHaveTextContent(message);
	});
});
