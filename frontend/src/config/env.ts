const configuredApiUrl = import.meta.env.VITE_API_URL ?? 'http://localhost:8089';

export const env = {
  apiUrl: configuredApiUrl.replace(/\/+$/, ''),
};
