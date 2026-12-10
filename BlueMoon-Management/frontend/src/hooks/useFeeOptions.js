import { useEffect, useState } from 'react';
import reportService from '../services/reportService';

export default function useFeeOptions() {
  const [options, setOptions] = useState({ households: [], campaigns: [], feeTypes: [] });
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    reportService.options().then(res => { if (active) setOptions(res.data.data); })
      .catch(() => { if (active) setError('Không tải được danh mục bộ lọc. Hãy tải lại trang.'); });
    return () => { active = false; };
  }, []);
  return { options, error };
}
