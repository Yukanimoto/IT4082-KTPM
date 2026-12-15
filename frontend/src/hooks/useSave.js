import { useRef, useState } from 'react';
import { userMessage } from '../utils/display';

export function toast(text, tone = 'success') {
  window.dispatchEvent(new CustomEvent('bm:notice', { detail: { text, tone, id: performance.now() } }));
}
export function useSave(onSaved) {
  const lock = useRef(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  async function save(request, message) {
    if (lock.current) return;
    lock.current = true;
    setSaving(true);
    setError('');
    let response;
    try {
      response = await request();
    } catch (err) {
      setError(userMessage(err));
      return;
    } finally {
      lock.current = false;
      setSaving(false);
    }
    if (message) toast(message);
    onSaved?.(message, response);
  }
  return { saving, save, error, setError };
}
