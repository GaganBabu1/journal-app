import axios from 'axios';

const configuredApiBaseUrl = import.meta.env.VITE_API_BASE_URL || '/api/v1';

function createApiClient(baseURL) {
	const client = axios.create({
		baseURL,
		timeout: 15000,
	});

	client.interceptors.request.use((config) => {
		const token = sessionStorage.getItem('journal_token');
		if (token) {
			config.headers.Authorization = `Bearer ${token}`;
		}
		return config;
	});

	client.interceptors.response.use(
		(response) => response,
		(error) => {
			if (error.response?.status === 401) {
				sessionStorage.removeItem('journal_token');
				sessionStorage.removeItem('journal_user');
				window.dispatchEvent(new Event('auth:unauthorized'));
			}
			return Promise.reject(error);
		}
	);

	return client;
}

function getApiRootUrl(baseURL) {
	const normalizedBaseUrl = baseURL.replace(/\/+$/, '');
	if (normalizedBaseUrl.endsWith('/api/v1')) {
		return normalizedBaseUrl.slice(0, -3);
	}
	if (normalizedBaseUrl.endsWith('/api')) {
		return normalizedBaseUrl;
	}
	if (/^https?:\/\//.test(normalizedBaseUrl)) {
		return `${normalizedBaseUrl}/api`;
	}
	return '/api';
}

const api = createApiClient(configuredApiBaseUrl);
export const apiRoot = createApiClient(getApiRootUrl(configuredApiBaseUrl));

export function getErrorMessage(error, fallback = 'Something went wrong') {
	return (
		error?.response?.data?.error ||
		error?.response?.data?.message ||
		error?.message ||
		fallback
	);
}

export default api;
