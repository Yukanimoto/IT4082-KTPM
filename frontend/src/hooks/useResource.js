import { useState, useEffect, useRef, useCallback } from 'react';
import { userMessage } from '../utils/display';

// A load owns its query snapshot. Only the most recent successful request can
// change the displayed data and the filters used for export or refresh.
export function useResource(fetchData, initialQuery) {
  const [result, setResult] = useState({ loading: true, appliedFilters: initialQuery });
  const initial = useRef({ fetchData, initialQuery });
  const latest = useRef(0);
  const load = useCallback(async (query, successNotice = '') => {
    const request = ++latest.current;
    setResult((old) => ({ ...old, query, loading: true, error: '' }));
    try {
      const data = await initial.current.fetchData(query);
      if (data == null) throw new Error();
      if (request === latest.current)
        setResult({ data, appliedFilters: query, loading: false, updated: new Date() });
    } catch (err) {
      if (request !== latest.current) return;
      const error = successNotice
        ? `${successNotice} Chưa tải lại được danh sách. Không gửi lại thao tác vừa thực hiện.`
        : userMessage(err, 'Không thể tải dữ liệu. Vui lòng kiểm tra kết nối.');
      setResult((old) => ({ ...old, loading: false, error, successNotice }));
    }
  }, []);
  useEffect(() => {
    let active = true;
    queueMicrotask(() => {
      if (active) load(initial.current.initialQuery);
    });
    return () => {
      active = false;
    };
  }, [load]);
  return {
    ...result,
    load,
    retry: () => load(result.query, result.successNotice),
    refresh: (notice) => load(result.appliedFilters, notice),
  };
}
