import { apiRoot } from './api';

const reflectionService = {
	async generate(payload) {
		const { data } = await apiRoot.post('/reflections/generate', payload);
		return data;
	},

	async save(payload) {
		const { data } = await apiRoot.post('/reflections', payload);
		return data;
	},

	async listSaved(page = 0, size = 10) {
		const { data } = await apiRoot.get('/reflections', { params: { page, size } });
		return data;
	},
};

export default reflectionService;
