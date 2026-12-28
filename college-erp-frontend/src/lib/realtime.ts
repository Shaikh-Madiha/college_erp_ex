'use client';

import { useEffect, useRef } from 'react';
import { getStoredToken } from './auth';

export interface ErpChangeEvent {
  eventId: string;
  entityType: string;
  action: string;
  entityId?: number;
  entityPublicId?: string;
  tenantId?: string;
  collegeId?: number;
  departmentId?: number;
  courseId?: number;
  sectionId?: number;
  studentUserId?: number;
  facultyUserId?: number;
  actorUsername?: string;
  summary?: string;
  timestamp: string;
}

type EventListener = (event: ErpChangeEvent) => void;

const listeners = new Set<EventListener>();
let streamAbortController: AbortController | null = null;
let reconnectTimer: ReturnType<typeof setTimeout> | null = null;
let activeRefCount = 0;

function resolveStreamUrl(): string {
  const rawUrl = process.env.NEXT_PUBLIC_API_URL || '';
  const baseUrl = rawUrl.endsWith('/api/v1') ? rawUrl.slice(0, -7) : rawUrl;
  return `${baseUrl}/api/v1/events/stream`;
}

function notifyListeners(event: ErpChangeEvent) {
  listeners.forEach((fn) => {
    try {
      fn(event);
    } catch {
      // Keep other listeners running
    }
  });
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent<ErpChangeEvent>('erp-realtime-event', { detail: event }));
  }
}

async function openSseStream(retryDelayMs = 1500): Promise<void> {
  if (activeRefCount <= 0 || typeof window === 'undefined') return;
  const token = getStoredToken();
  if (!token) {
    reconnectTimer = setTimeout(() => void openSseStream(Math.min(retryDelayMs * 1.5, 15000)), 2500);
    return;
  }

  streamAbortController?.abort();
  const controller = new AbortController();
  streamAbortController = controller;

  try {
    const response = await fetch(resolveStreamUrl(), {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${token}`,
        Accept: 'text/event-stream',
      },
      credentials: 'include',
      cache: 'no-store',
      signal: controller.signal,
    });

    if (!response.ok || !response.body) {
      throw new Error(`SSE stream rejected with status ${response.status}`);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    let currentEventName = 'message';
    let currentData = '';

    while (activeRefCount > 0 && !controller.signal.aborted) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });

      const lines = buffer.split('\n');
      buffer = lines.pop() ?? '';

      for (const rawLine of lines) {
        const line = rawLine.replace(/\r$/, '');
        if (line === '') {
          if (currentEventName === 'erp-change' && currentData) {
            try {
              const parsed = JSON.parse(currentData) as ErpChangeEvent;
              notifyListeners(parsed);
            } catch {
              // Ignore malformed payload
            }
          }
          currentEventName = 'message';
          currentData = '';
        } else if (line.startsWith('event:')) {
          currentEventName = line.slice(6).trim();
        } else if (line.startsWith('data:')) {
          const chunk = line.slice(5).trim();
          currentData = currentData ? `${currentData}\n${chunk}` : chunk;
        }
      }
    }
  } catch {
    // Reconnect silently unless aborted by unmount
  } finally {
    if (activeRefCount > 0 && !controller.signal.aborted) {
      reconnectTimer = setTimeout(() => void openSseStream(Math.min(retryDelayMs * 1.5, 15000)), retryDelayMs);
    }
  }
}

export function subscribeRealtimeEvents(listener: EventListener): () => void {
  listeners.add(listener);
  activeRefCount += 1;
  if (activeRefCount === 1) {
    void openSseStream();
  }
  return () => {
    listeners.delete(listener);
    activeRefCount = Math.max(0, activeRefCount - 1);
    if (activeRefCount === 0) {
      if (reconnectTimer) {
        clearTimeout(reconnectTimer);
        reconnectTimer = null;
      }
      streamAbortController?.abort();
      streamAbortController = null;
    }
  };
}

/**
 * Subscribe an open page/component to real-time backend change events.
 * Calls `onChange` whenever a matching entityType changes in the user's scope.
 */
export function useRealtimeRefresh(
  entityTypes: string[] | '*',
  onChange: (event: ErpChangeEvent) => void
) {
  const callbackRef = useRef(onChange);
  callbackRef.current = onChange;

  const key = Array.isArray(entityTypes) ? entityTypes.join(',') : '*';

  useEffect(() => {
    const allowed = key === '*' ? null : new Set(key.split(',').map((t) => t.toUpperCase()));
    return subscribeRealtimeEvents((event) => {
      if (!allowed || allowed.has((event.entityType || '').toUpperCase())) {
        callbackRef.current(event);
      }
    });
  }, [key]);
}
