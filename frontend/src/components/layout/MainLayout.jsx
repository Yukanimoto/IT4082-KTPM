import { useState, useEffect, useRef } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import Sidebar from './Sidebar';
import Header from './Header';
import { pageInfo } from '../../routes/navigation';
import { ToastHost } from '../ui/Feedback';

export default function MainLayout() {
  const [mobile, setMobile] = useState(false);
  const [slim, setSlim] = useState(false);
  const main = useRef(null);
  const { pathname, hash } = useLocation();
  const page = pageInfo[pathname.toLowerCase().replace(/\/+$/, '')] || {
    title: 'BlueMoon',
    group: 'Quản lý',
  };
  useEffect(() => {
    const desktop = matchMedia('(min-width:1024px)');
    const close = () => setMobile(false);
    desktop.addEventListener('change', close);
    return () => desktop.removeEventListener('change', close);
  }, []);
  useEffect(() => {
    const target = document.getElementById(hash.slice(1));
    if (target) {
      target.focus();
      target.scrollIntoView();
    } else {
      main.current.focus({ preventScroll: true });
      window.scrollTo(0, 0);
    }
  }, [pathname, hash]);
  return (
    <div className={`shell ${slim ? 'slim' : ''}`}>
      <title>{`${page.title} · BlueMoon Management`}</title>
      <a className="skip" href="#content">
        Đến nội dung chính
      </a>
      <Sidebar mobile={mobile} close={() => setMobile(false)} slim={slim} toggle={() => setSlim(!slim)} />
      <div>
        <Header key={pathname} open={() => setMobile(true)} page={page} />
        <main className="content" tabIndex={-1} id="content" ref={main}>
          <Outlet />
        </main>
      </div>
      <ToastHost />
    </div>
  );
}
