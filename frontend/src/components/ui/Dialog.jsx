import { useId, useLayoutEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Button, Form } from './Controls';
import { Alert } from './Feedback';
import Icon from './Icon';

function revealFocus(node) {
  const body = node.querySelector('.dialog-body');
  const active = document.activeElement;
  if (!body.contains(active)) return;
  const bounds = body.getBoundingClientRect();
  const field = active.getBoundingClientRect();
  if (field.bottom > bounds.bottom || field.top < bounds.top) {
    body.scrollTop += field.top - bounds.top - (bounds.height - field.height) / 2;
  }
}

export function Modal({
  title,
  children,
  onClose,
  saving = false,
  kind = 'modal',
  footer,
  guard = false,
  step = 0,
}) {
  const id = useId();
  const ref = useRef(null);
  const [dirty, setDirty] = useState(false);
  const [discard, setDiscard] = useState(false);
  useLayoutEffect(() => {
    const node = ref.current;
    const trigger = document.activeElement;
    node.showModal();
    const viewport = window.visualViewport;
    const resize = () => {
      if (viewport) {
        node.style.setProperty('--visible', `${viewport.height}px`);
        node.style.setProperty('--offset', `${viewport.offsetTop}px`);
        revealFocus(node);
      }
    };
    resize();
    viewport?.addEventListener('resize', resize);
    viewport?.addEventListener('scroll', resize);
    return () => {
      viewport?.removeEventListener('resize', resize);
      viewport?.removeEventListener('scroll', resize);
      node.close();
      // Wait until nested confirmation dialogs have also left the top layer.
      queueMicrotask(() => {
        if (trigger?.isConnected) trigger.focus({ preventScroll: true });
      });
    };
  }, []);
  useLayoutEffect(() => {
    const node = ref.current;
    const focus = node.querySelector(
      '[data-initial],input:not(:disabled):not([readonly]),select:not(:disabled),textarea:not(:disabled),a[aria-current]',
    );
    (focus || node.querySelector('button'))?.focus({ preventScroll: true });
    node.querySelector('.dialog-body').scrollTop = 0;
    revealFocus(node);
  }, [step]);
  function close() {
    if (!saving) {
      if (guard && dirty) setDiscard(true);
      else onClose();
    }
  }
  function trap(e) {
    if (e.key !== 'Tab') return;
    const els = [
      ...ref.current.querySelectorAll('a[href],button,input,select,textarea,[tabindex="0"]'),
    ].filter((el) => el.getClientRects().length && !el.matches(':disabled'));
    const idx = els.indexOf(document.activeElement);
    if (idx < 0 || idx === (e.shiftKey ? 0 : els.length - 1)) {
      e.preventDefault();
      els[e.shiftKey ? els.length - 1 : 0]?.focus();
    }
  }
  return createPortal(
    <>
      <dialog
        ref={ref}
        role="dialog"
        aria-modal="true"
        aria-labelledby={id}
        className={kind}
        onKeyDown={trap}
        onCancel={(e) => {
          e.preventDefault();
          close();
        }}
        onClick={(e) => {
          if (e.target === ref.current) close();
        }}
      >
        <div className="dialog-shell">
          <header>
            <h2 id={id}>{title}</h2>
            <Button icon="close" label="Đóng" variant="ghost" disabled={saving} onClick={close} />
          </header>
          <div
            className="dialog-body"
            onChangeCapture={() => {
              setDirty(true);
            }}
          >
            {children}
          </div>
          {footer && <footer>{typeof footer === 'function' ? footer(close) : footer}</footer>}
        </div>
      </dialog>
      {discard && (
        <ConfirmDialog
          title="Bỏ thay đổi?"
          action="Bỏ thay đổi"
          onClose={() => setDiscard(false)}
          onConfirm={onClose}
        >
          Thông tin vừa nhập chưa được lưu.
        </ConfirmDialog>
      )}
    </>,
    document.body,
  );
}
export function Drawer({
  onSubmit,
  validate,
  children,
  action = 'Lưu thay đổi',
  disabled,
  error,
  saving,
  footer,
  ...props
}) {
  const formId = useId();
  return (
    <Modal
      kind="drawer"
      guard={!!onSubmit}
      saving={saving}
      {...props}
      footer={
        footer ||
        ((close) => (
          <>
            <Button disabled={saving} onClick={close}>
              Hủy
            </Button>
            <Button form={formId} type="submit" variant="primary" busy={saving} disabled={disabled}>
              {saving ? 'Đang lưu…' : action}
            </Button>
          </>
        ))
      }
    >
      {onSubmit ? (
        <Form id={formId} className="stack" validate={validate} onSubmit={onSubmit}>
          <fieldset disabled={saving} className="stack">
            {children}
          </fieldset>
          <Alert>{error}</Alert>
        </Form>
      ) : (
        children
      )}
    </Modal>
  );
}
export function ConfirmDialog({ title, onClose, saving, error, onConfirm, children, action }) {
  return (
    <Modal
      title={title}
      onClose={onClose}
      saving={saving}
      footer={
        <>
          <Button data-initial disabled={saving} onClick={onClose}>
            Hủy
          </Button>
          <Button variant="danger" busy={saving} onClick={onConfirm}>
            {action}
          </Button>
        </>
      }
    >
      <div className="stack">
        <div className="confirm">
          <Icon name="alert" size={24} />
          <div>{children}</div>
        </div>
        <Alert>{error}</Alert>
      </div>
    </Modal>
  );
}
