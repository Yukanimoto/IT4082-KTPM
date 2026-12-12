import { useEffect, useRef, useState } from 'react';
import { cleanParams } from '../components/fees/feeFormat';

export default function useFeeReport(fetcher, initial = {}) {
  const [filters, setFilters] = useState(initial);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const latest = useRef(0);
  const applied = useRef(initial);
  const controller = useRef(null);
  const load = async (event, values = filters, keepPage = false) => {
    event?.preventDefault();
    const request = ++latest.current;
    controller.current?.abort();
    controller.current = new AbortController();
    values = { ...values, page: keepPage ? values.page || 0 : 0, size: values.size || 25 };
    setError('');
    if (values.fromDate && values.toDate && values.fromDate > values.toDate) {
      setError('Ngày kết thúc không được trước ngày bắt đầu.'); setLoading(false); return;
    }
    setLoading(true); setData(null);
    try {
      const response = await fetcher(cleanParams(values), { signal: controller.current.signal });
      if (request === latest.current) { setData(response.data.data); applied.current = { ...values }; }
    } catch (err) {
      if (request === latest.current) setError(err.response?.data?.message || 'Không thể tải dữ liệu.');
    } finally { if (request === latest.current) setLoading(false); }
  };
  useEffect(() => {
    const sequence = latest;
    const timer = setTimeout(() => load(null, initial), 0);
    return () => { clearTimeout(timer); sequence.current++; controller.current?.abort(); };
    // Initial load runs once per mount; submitted filters are loaded explicitly.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return { filters, setFilters, data, loading, error, load,
    refresh: () => load(null, applied.current, true),
    pageTo: (page, size = applied.current.size || 25) => load(null, { ...applied.current, page, size }, true),
    drillDown: groupKey => load(null, { ...applied.current, groupKey, page: 0 }) };
}
