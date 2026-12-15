import { NavLink } from 'react-router-dom';
import { navigation } from '../../routes/navigation';
import Icon from '../ui/Icon';
import { Button } from '../ui/Controls';
import { Modal } from '../ui/Dialog';

export function Brand() {
  return (
    <span className="brand">
      <img src="/favicon.svg" width="40" height="40" alt="" />
      <span>
        BlueMoon<small>Management</small>
      </span>
    </span>
  );
}
function Links({ onClose }) {
  return (
    <nav aria-label="Điều hướng chính">
      {navigation.map(([label, items]) => (
        <div key={label} className="links">
          <h2>{label}</h2>
          {items.map(([url, title, icon]) => (
            <NavLink to={url} key={url} onClick={onClose} title={title} aria-label={title}>
              <Icon name={icon} size={20} />
              <span>{title}</span>
            </NavLink>
          ))}
        </div>
      ))}
    </nav>
  );
}
export default function Sidebar({ mobile, close, slim, toggle }) {
  const label = slim ? 'Mở rộng menu' : 'Thu gọn menu';
  return (
    <>
      <aside className="rail">
        <Brand />
        <Links />
        <Button icon="panel" variant="ghost" label={label} onClick={toggle}>
          <span>{label}</span>
        </Button>
      </aside>
      {mobile && (
        <Modal title={<Brand />} kind="navigation" onClose={close}>
          <Links onClose={close} />
        </Modal>
      )}
    </>
  );
}
