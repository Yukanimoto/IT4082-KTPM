import { useState, useEffect, useRef } from 'react';
import Icon from './Icon';
import { Button } from './Controls';

export function Alert({ children, tone = 'danger', retry }) {
  const box = useRef(null);
  useEffect(() => {
    if (tone === 'danger' && children && box.current?.closest('dialog'))
      box.current.scrollIntoView({ block: 'nearest' });
  }, [children, tone]);
  if (!children) return null;
  return (
    <div ref={box} className={`alert ${tone}`} role={tone === 'danger' ? 'alert' : 'status'}>
      <Icon name={tone === 'success' ? 'check' : tone === 'info' ? 'info' : 'alert'} />
      <span>{children}</span>
      {retry && <Button onClick={retry}>Thử lại</Button>}
    </div>
  );
}
function Toast({ notice }) {
  const [visible, setVisible] = useState(true);
  useEffect(() => {
    const timer = setTimeout(() => setVisible(false), 5200);
    return () => clearTimeout(timer);
  }, []);
  return (
    visible && (
      <div className="toast">
        <Alert tone={notice.tone}>{notice.text}</Alert>
        <Button variant="ghost" icon="close" label="Đóng thông báo" onClick={() => setVisible(false)} />
      </div>
    )
  );
}
export function ToastHost() {
  const [notice, setNotice] = useState(null);
  useEffect(() => {
    const show = (e) => setNotice(e.detail);
    window.addEventListener('bm:notice', show);
    return () => window.removeEventListener('bm:notice', show);
  }, []);
  return <div aria-live="polite">{notice && <Toast key={notice.id} notice={notice} />}</div>;
}
export function Skeleton({ stats = false }) {
  return (
    <div role="status" aria-label="Đang tải dữ liệu" className="stack">
      {stats && (
        <div className="stats">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="skeleton kpi" />
          ))}
        </div>
      )}
      <div className="card stack">
        {[1, 2, 3, 4, 5, 6].map((i) => (
          <div key={i} className="skeleton" />
        ))}
      </div>
    </div>
  );
}
export function LoadState({ state, stats }) {
  if (state.error) return <Alert retry={state.retry}>{state.error}</Alert>;
  if (state.loading)
    return state.data == null ? (
      <Skeleton stats={stats} />
    ) : (
      <div role="status" className="refreshing">
        Đang cập nhật…
      </div>
    );
  return null;
}
export function Empty({ title = 'Chưa có dữ liệu', reset, children }) {
  return (
    <div className="empty" role="status">
      <Icon name={reset ? 'search' : 'receipt'} size={24} />
      <h3>{reset ? 'Không tìm thấy kết quả phù hợp' : title}</h3>
      {reset ? (
        <>
          <p>Thử thay đổi từ khóa hoặc đặt lại bộ lọc.</p>
          <Button onClick={reset}>Đặt lại bộ lọc</Button>
        </>
      ) : (
        children
      )}
    </div>
  );
}
