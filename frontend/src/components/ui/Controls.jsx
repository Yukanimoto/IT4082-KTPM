import { useState, useId, useRef, useEffect, createContext, useContext } from 'react';
import Icon from './Icon';
import { statuses } from '../../utils/display';

export function Button({
  variant = 'secondary',
  icon,
  children,
  className = '',
  type = 'button',
  label,
  busy,
  ...props
}) {
  return (
    <button
      type={type}
      title={label}
      aria-label={label}
      aria-busy={busy || undefined}
      {...props}
      disabled={busy || props.disabled}
      className={`btn ${variant} ${!children ? 'square' : ''} ${className}`}
    >
      {busy ? <span aria-hidden="true" className="spinner" /> : icon && <Icon name={icon} />}
      {children}
    </button>
  );
}
export function PageHeader({ title, subtitle, children }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {children && <div className="actions">{children}</div>}
    </div>
  );
}
export function Avatar({ name, decorative = true }) {
  return (
    <span className="avatar" aria-hidden={decorative || undefined}>
      {name
        ?.trim()
        .split(/\s+/)
        .slice(-2)
        .map((t) => t[0])
        .join('')
        .toUpperCase() || <Icon name="user" />}
    </span>
  );
}
export function Badge({ status, children }) {
  const tone =
    {
      THUONG_TRU: 'success',
      TAM_TRU: 'info',
      TAM_VANG: 'warning',
      ACTIVE: 'success',
      OCCUPIED: 'success',
      VACANT: 'info',
      MAINTENANCE: 'warning',
      PAID: 'success',
      PARTIAL: 'warning',
      UNPAID: 'danger',
      MANDATORY: 'info',
      OPEN: 'success',
      VOLUNTARY: 'violet',
    }[status] || 'neutral';
  return <span className={`badge ${tone}`}>{children ?? statuses[status] ?? status ?? '—'}</span>;
}
export function Details({ items }) {
  return (
    <dl className="details">
      {Object.entries(items).map(([label, value]) => (
        <div key={label}>
          <dt>{label}</dt>
          <dd>{value == null || value === '' ? '—' : value}</dd>
        </div>
      ))}
    </dl>
  );
}
export function Options({ items }) {
  return Object.entries(items).map(([key, label]) => (
    <option key={key} value={key}>
      {label}
    </option>
  ));
}

const Errors = createContext({});
function validationMessage(el) {
  const v = el.validity;
  if (v.badInput) return 'Vui lòng nhập giá trị hợp lệ.';
  if (v.valueMissing) return 'Vui lòng điền hoặc chọn thông tin này.';
  if (v.rangeUnderflow) return `Giá trị tối thiểu là ${el.min}.`;
  if (v.rangeOverflow) return `Giá trị tối đa là ${el.max}.`;
  if (v.stepMismatch) return `Vui lòng nhập theo bước ${el.step}.`;
  if (!v.valid) return el.dataset.invalid || 'Định dạng chưa đúng.';
}
export function Form({ children, onSubmit, validate, ...props }) {
  const [errors, setErrors] = useState({});
  function submit(event) {
    event.preventDefault();
    const fields = Array.from(event.currentTarget.elements).filter((el) => el.willValidate && el.name);
    const next = { ...validate?.() };
    for (const el of fields) {
      const message = validationMessage(el);
      if (message) next[el.name] = message;
    }
    setErrors(next);
    const first = fields.find((el) => next[el.name]);
    if (first) {
      first.focus();
      return;
    }
    onSubmit(event);
  }
  return (
    <Errors.Provider value={errors}>
      <form
        noValidate
        {...props}
        onChange={(e) => {
          const key = e.target.name;
          if (errors[key]) setErrors({ ...errors, [key]: null });
        }}
        onSubmit={submit}
      >
        {children}
      </form>
    </Errors.Provider>
  );
}
export function Field({
  label,
  hint,
  wide,
  error,
  invalid,
  as,
  icon,
  name,
  type,
  children,
  id: given,
  ...input
}) {
  const uid = useId();
  const id = given || uid;
  const errors = useContext(Errors);
  const message = error || errors[name || id];
  const [show, setShow] = useState(false);
  const Tag = as || (children ? 'select' : 'input');
  const password = type === 'password';
  return (
    <div className={`field ${wide ? 'wide' : ''}`}>
      <label htmlFor={id}>
        {label}
        {input.required && <span aria-hidden="true"> *</span>}
      </label>
      <div className={`control ${icon ? 'leading' : ''} ${password ? 'password' : ''}`}>
        {icon && <Icon name={icon} />}
        <Tag
          {...input}
          id={id}
          name={name || id}
          type={password && show ? 'text' : type}
          aria-invalid={message ? true : undefined}
          data-invalid={invalid}
          aria-describedby={message || hint ? `${id}-help` : undefined}
        >
          {children}
        </Tag>
        {password && (
          <Button
            icon={show ? 'eyeOff' : 'eye'}
            variant="ghost"
            label={show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
            onClick={() => setShow(!show)}
          />
        )}
      </div>
      {(message || hint) && (
        <small
          id={`${id}-help`}
          className={message ? 'error-text' : ''}
          role={message ? 'alert' : undefined}
        >
          {message || hint}
        </small>
      )}
    </div>
  );
}
export function Dropdown({ label, trigger, children, icons = false }) {
  const [open, setOpen] = useState(false);
  const box = useRef(null);
  const toggle = useRef(null);
  useEffect(() => {
    if (!open) return;
    const outside = (e) => {
      if (!box.current?.contains(e.target)) setOpen(false);
    };
    const escape = (e) => {
      if (e.key === 'Escape') {
        setOpen(false);
        toggle.current?.focus();
      }
    };
    document.addEventListener('pointerdown', outside);
    document.addEventListener('focusin', outside);
    document.addEventListener('keydown', escape);
    return () => {
      document.removeEventListener('pointerdown', outside);
      document.removeEventListener('focusin', outside);
      document.removeEventListener('keydown', escape);
    };
  }, [open]);
  return (
    <div ref={box} className="dropdown">
      <Button
        ref={toggle}
        label={label}
        variant="ghost"
        aria-expanded={open}
        icon={icons ? 'more' : undefined}
        onClick={() => setOpen(!open)}
      >
        {trigger}
      </Button>
      {open && (
        <div
          className="popover"
          onClick={() => {
            toggle.current?.focus();
            setOpen(false);
          }}
        >
          {children}
        </div>
      )}
    </div>
  );
}
