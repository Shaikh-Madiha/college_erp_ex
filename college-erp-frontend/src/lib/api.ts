import axios from 'axios';
import { getStoredToken, removeAuthSession, setStoredToken } from './auth';

const rawUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
const API_BASE_URL = rawUrl.endsWith('/api/v1') ? rawUrl.slice(0, -7) : rawUrl;

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

let refreshInFlight: Promise<string> | null = null;

async function refreshAccessToken(): Promise<string> {
  if (!refreshInFlight) {
    refreshInFlight = apiClient.post('/api/v1/auth/refresh', {})
      .then((response) => {
        const accessToken = response.data?.data?.accessToken;
        if (!accessToken) throw new Error('Refresh response did not contain an access token');
        setStoredToken(accessToken);
        return accessToken as string;
      })
      .finally(() => { refreshInFlight = null; });
  }
  return refreshInFlight;
}

export async function restoreAccessToken(): Promise<string> {
  const existingToken = getStoredToken();
  return existingToken || refreshAccessToken();
}

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config as (typeof error.config & { _retry?: boolean }) | undefined;
    const requestUrl = originalRequest?.url || '';
    const isAuthEndpoint = requestUrl.includes('/auth/login') || requestUrl.includes('/auth/refresh');

    if (error.response?.status === 401 && typeof window !== 'undefined' && originalRequest && !originalRequest._retry && !isAuthEndpoint) {
      originalRequest._retry = true;
      try {
        const accessToken = await refreshAccessToken();
        if (originalRequest.headers) originalRequest.headers.Authorization = `Bearer ${accessToken}`;
        return apiClient(originalRequest);
      } catch (refreshError) {
        removeAuthSession();
        window.location.replace('/login');
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);

export async function logoutSession(): Promise<void> {
  try {
    await apiClient.post('/api/v1/auth/logout', {});
  } finally {
    removeAuthSession();
  }
}

export default apiClient;
