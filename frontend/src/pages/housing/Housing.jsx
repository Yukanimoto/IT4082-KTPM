import { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import api from '../../services/api';
import { exportExcel } from '../../services/exportExcel';
import { dateText, normalizeHousingDates } from '../../services/housingDates';
import { groupHouseholdMembers } from '../../services/householdMembers';
import './Housing.css';

const residenceLabels = { THUONG_TRU: 'Thường trú', TAM_TRU: 'Tạm trú', TAM_VANG: 'Tạm vắng' };
const genderLabels = { MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' };
const apartmentStatusLabels = { VACANT: 'Còn trống', OCCUPIED: 'Đang sử dụng', MAINTENANCE: 'Bảo trì' };
const householdStatusLabels = { ACTIVE: 'Đang cư trú', MOVED_OUT: 'Đã chuyển đi' };
const relations = ['Chủ hộ', 'Vợ', 'Chồng', 'Con', 'Bố', 'Mẹ', 'Anh trai', 'Em trai', 'Chị gái', 'Em gái', 'Khác'];
const emptyResident = { household_id: '', full_name: '', date_of_birth: '', gender: 'MALE', cccd: '', phone: '', relation_to_owner: 'Khác', residence_status: 'THUONG_TRU' };
const apartmentEmpty = { apartment_code: '', floor: '', area: '', room_type: '', status: 'VACANT' };
const householdEmpty = { household_code: '', apartment_id: '', owner_name: '', phone: '', move_in_date: '', status: 'ACTIVE' };
const label = (value, labels) => labels[value] || value || '-';
const errorText = (error, fallback) => error.response?.data?.message || fallback;

function Modal({ title, children, onClose, wide = false }) {
  useEffect(() => {
    const onKey = event => event.key === 'Escape' && onClose();
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', onKey);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener('keydown', onKey);
    };
  }, [onClose]);

  return createPortal(
    <div className="modal-backdrop" onMouseDown={event => event.target === event.currentTarget && onClose()}>
      <div className={`modal ${wide ? 'modal-wide' : ''}`} role="dialog" aria-modal="true" aria-labelledby="modal-title">
        <div className="modal-title-row"><h3 id="modal-title">{title}</h3><button type="button" className="modal-close" onClick={onClose} aria-label="Đóng">×</button></div>
        {children}
      </div>
    </div>,
    document.body,
  );
}

function FieldsForm({ value, type, apartments, onSave, onClose, saving }) {
  const [form, setForm] = useState(() => normalizeHousingDates(type, value)); const change = key => e => setForm({ ...form, [key]: e.target.value });
  const apartment = type === 'apartments';
  return <form onSubmit={e => { e.preventDefault(); onSave(form); }}><div className="form-grid">{apartment ? <>
    <div className="form-group"><label>Mã căn hộ *</label><input value={form.apartment_code} onChange={change('apartment_code')} required /></div><div className="form-group"><label>Tầng *</label><input type="number" min="1" value={form.floor} onChange={change('floor')} required /></div><div className="form-group"><label>Diện tích (m²) *</label><input type="number" min="0.01" step="0.01" value={form.area} onChange={change('area')} required /></div><div className="form-group"><label>Loại căn hộ *</label><input value={form.room_type} onChange={change('room_type')} required /></div><div className="form-group"><label>Trạng thái *</label><select value={form.status} onChange={change('status')}><option value="VACANT">Trống</option><option value="OCCUPIED">Đang sử dụng</option><option value="MAINTENANCE">Bảo trì</option></select></div>
  </> : <><div className="form-group"><label>Mã hộ gia đình *</label><input value={form.household_code} onChange={change('household_code')} required /></div><div className="form-group"><label>Căn hộ *</label><select value={form.apartment_id} onChange={change('apartment_id')} required><option value="">Chọn căn hộ</option>{apartments.map(a => <option key={a.id} value={a.id}>{a.apartment_code}</option>)}</select></div><div className="form-group"><label>Tên chủ hộ *</label><input value={form.owner_name} onChange={change('owner_name')} required /></div><div className="form-group"><label>Số điện thoại</label><input value={form.phone || ''} onChange={change('phone')} inputMode="numeric" /></div><div className="form-group"><label>Ngày vào ở *</label><input type="date" value={dateText(form.move_in_date)} onChange={change('move_in_date')} required /></div><div className="form-group"><label>Trạng thái *</label><select value={form.status} onChange={change('status')}><option value="ACTIVE">Đang cư trú</option><option value="MOVED_OUT">Đã chuyển đi</option></select></div></>}</div><div className="modal-actions"><button type="button" className="btn btn-secondary" onClick={onClose}>Hủy</button><button className="btn btn-primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu thay đổi'}</button></div></form>;
}

function ResidentForm({ value, households, onSave, onClose, saving }) {
  const [form, setForm] = useState(() => normalizeHousingDates('residents', value)); const [error, setError] = useState(''); const change = key => e => setForm({ ...form, [key]: e.target.value });
  const submit = e => { e.preventDefault(); setError(''); if (!/^\d{12}$/.test(form.cccd)) return setError('CCCD phải có đúng 12 chữ số.'); if (form.phone && !/^\d{10,11}$/.test(form.phone)) return setError('Số điện thoại phải có đúng 10 hoặc 11 chữ số.'); onSave(form); };
  return <form onSubmit={submit}>{error && <div className="alert alert-error">{error}</div>}<div className="form-grid"><div className="form-group"><label>Họ và tên *</label><input value={form.full_name} onChange={change('full_name')} required /></div><div className="form-group"><label>Thuộc hộ *</label><select value={form.household_id} onChange={change('household_id')} required disabled={Boolean(value.id)}><option value="">Chọn hộ gia đình</option>{households.map(h => <option key={h.id} value={h.id}>{h.apartmentCode} - {h.household_code}</option>)}</select></div><div className="form-group"><label>Ngày sinh *</label><input type="date" value={dateText(form.date_of_birth)} onChange={change('date_of_birth')} required /></div><div className="form-group"><label>Giới tính *</label><select value={form.gender} onChange={change('gender')}><option value="MALE">Nam</option><option value="FEMALE">Nữ</option><option value="OTHER">Khác</option></select></div><div className="form-group"><label>CCCD (12 chữ số) *</label><input value={form.cccd} onChange={change('cccd')} inputMode="numeric" maxLength="12" required /></div><div className="form-group"><label>Số điện thoại</label><input value={form.phone || ''} onChange={change('phone')} inputMode="numeric" maxLength="11" /></div><div className="form-group"><label>Quan hệ với chủ hộ *</label><select value={form.relation_to_owner} onChange={change('relation_to_owner')}>{relations.map(item => <option key={item}>{item}</option>)}</select></div><div className="form-group"><label>Trạng thái cư trú *</label><select value={form.residence_status} onChange={change('residence_status')}><option value="THUONG_TRU">Thường trú</option><option value="TAM_TRU">Tạm trú</option><option value="TAM_VANG">Tạm vắng</option></select></div></div><div className="modal-actions"><button type="button" className="btn btn-secondary" onClick={onClose}>Hủy</button><button className="btn btn-primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu thay đổi'}</button></div></form>;
}

function ConfirmDelete({ item, resource, onConfirm, onClose, saving }) { const title = resource === 'apartments' ? 'căn hộ' : resource === 'households' ? 'hộ gia đình' : 'cư dân'; return <Modal title={`Xóa ${title}`} onClose={onClose}><div className="confirm-dialog"><div className="confirm-icon">!</div><p>Bạn có chắc muốn xóa <strong>{item.apartment_code || item.household_code || item.full_name}</strong>?</p><small>Dữ liệu có thể không được xóa nếu đang được sử dụng hoặc có lịch sử liên quan.</small></div><div className="modal-actions"><button className="btn btn-secondary" onClick={onClose}>Hủy</button><button className="btn btn-danger" onClick={onConfirm} disabled={saving}>{saving ? 'Đang xóa...' : 'Xóa dữ liệu'}</button></div></Modal>; }

function Details({ item, onClose }) { return <Modal title="Chi tiết cư dân" onClose={onClose}><dl><dt>Họ và tên</dt><dd>{item.full_name}</dd><dt>CCCD</dt><dd>{item.cccd || '-'}</dd><dt>Ngày sinh</dt><dd>{dateText(item.date_of_birth)}</dd><dt>Giới tính</dt><dd>{label(item.gender, genderLabels)}</dd><dt>Số điện thoại</dt><dd>{item.phone || '-'}</dd><dt>Quan hệ</dt><dd>{item.relation_to_owner}</dd><dt>Trạng thái</dt><dd>{label(item.residence_status, residenceLabels)}</dd></dl><div className="modal-actions"><button className="btn btn-secondary" onClick={onClose}>Đóng</button></div></Modal>; }

function ChangeOwnerForm({ household, onSave, onClose, saving, error }) {
  const [residentId, setResidentId] = useState('');
  const candidates = household.members.filter(member => member.relation_to_owner !== 'Chủ hộ');
  return <Modal title="Thay đổi chủ hộ" onClose={onClose}>
    <form onSubmit={event => { event.preventDefault(); if (residentId) onSave(residentId); }}>
      {error && <div className="alert alert-error" role="alert">{error}</div>}
      <p className="form-hint">Hộ {household.household_code} · Căn hộ {household.apartmentCode}</p>
      <p className="form-hint">Chủ hộ hiện tại: <strong>{household.owner_name}</strong></p>
      <div className="form-group">
        <label htmlFor="new-owner">Chọn thành viên làm chủ hộ mới *</label>
        <select id="new-owner" value={residentId} onChange={event => setResidentId(event.target.value)} required disabled={saving || candidates.length === 0}>
          <option value="">Chọn thành viên trong gia đình</option>
          {candidates.map(member => <option key={member.id} value={member.id}>{member.full_name} · {member.relation_to_owner} · CCCD: {member.cccd || 'Chưa có'}</option>)}
        </select>
      </div>
      {candidates.length === 0 ? <p className="form-hint">Chưa có thành viên khác để thay đổi chủ hộ. Hãy bổ sung cư dân thuộc hộ này trước.</p> : <p className="form-hint">Chủ hộ cũ vẫn thuộc gia đình, quan hệ sẽ chuyển thành “Khác”. Có thể cập nhật quan hệ cụ thể tại trang Cư dân.</p>}
      <div className="modal-actions"><button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>Hủy</button><button className="btn btn-primary" disabled={saving || !residentId}>{saving ? 'Đang lưu...' : 'Xác nhận đổi chủ hộ'}</button></div>
    </form>
  </Modal>;
}

export default function Housing({ resource }) {
  const [data, setData] = useState({ residents: [], households: [], apartments: [] }); const [loading, setLoading] = useState(true); const [message, setMessage] = useState(null); const [modal, setModal] = useState(null); const [saving, setSaving] = useState(false); const [openHousehold, setOpenHousehold] = useState(null);
  const load = async () => { setLoading(true); try { const names = resource === 'residents' || resource === 'members' ? ['residents', 'households', 'apartments'] : resource === 'households' ? ['households', 'apartments'] : [resource]; const unique = [...new Set(names)]; const responses = await Promise.all(unique.map(name => api.get(`/housing/${name}`))); const next = {}; unique.forEach((name, i) => { next[name] = responses[i].data.data || []; }); setData(old => ({ ...old, ...next })); } catch (error) { setMessage({ error: errorText(error, 'Không thể tải dữ liệu.') }); } finally { setLoading(false); } };
  useEffect(() => { load(); }, [resource]);
  const households = useMemo(() => data.households.map(h => ({ ...h, apartmentCode: data.apartments.find(a => a.id === h.apartment_id)?.apartment_code || '-' })), [data]); const residents = useMemo(() => data.residents.map(r => ({ ...r, household: households.find(h => h.id === r.household_id), apartment: data.apartments.find(a => a.id === households.find(h => h.id === r.household_id)?.apartment_id) })), [data, households]);
  const householdGroups = useMemo(() => groupHouseholdMembers(households, residents), [households, residents]);
  const exportHousing = () => {
    const definitions = {
      apartments: { name: 'can-ho', columns: [['apartment_code', 'Mã căn hộ'], ['floor', 'Tầng'], ['area', 'Diện tích'], ['room_type', 'Loại'], ['status', 'Trạng thái']], rows: data.apartments.map(item => ({ ...item, status: label(item.status, apartmentStatusLabels) })) },
      households: { name: 'ho-gia-dinh', columns: [['household_code', 'Mã hộ'], ['apartmentCode', 'Căn hộ'], ['owner_name', 'Chủ hộ'], ['phone', 'Điện thoại'], ['move_in_date', 'Ngày vào'], ['status', 'Trạng thái']], rows: households.map(item => ({ ...item, status: label(item.status, householdStatusLabels) })) },
      residents: { name: 'cu-dan', columns: [['full_name', 'Họ và tên'], ['cccd', 'CCCD'], ['phone', 'Số điện thoại'], ['relation_to_owner', 'Quan hệ'], ['apartmentCode', 'Căn hộ'], ['residence_status', 'Trạng thái']], rows: residents.map(item => ({ ...item, apartmentCode: item.apartment?.apartment_code })) },
      members: { name: 'chu-ho-va-thanh-vien', columns: [['owner_name', 'Chủ hộ'], ['full_name', 'Thành viên'], ['relation_to_owner', 'Quan hệ'], ['household_code', 'Mã hộ'], ['apartmentCode', 'Căn hộ'], ['householdStatus', 'Trạng thái hộ']], rows: residents.map(item => ({ owner_name: item.household?.owner_name || '-', full_name: item.full_name, relation_to_owner: item.relation_to_owner, household_code: item.household?.household_code || '-', apartmentCode: item.apartment?.apartment_code || '-', householdStatus: label(item.household?.status, householdStatusLabels) })) },
    };
    const definition = definitions[resource];
    exportExcel(`${definition.name}-${new Date().toISOString().slice(0, 10)}`, definition.columns, definition.rows);
  };
  const save = async (type, form) => { setSaving(true); try { const id = modal.item?.id; const payload = normalizeHousingDates(type, form); await (id ? api.put(`/housing/${type}/${id}`, payload) : api.post(`/housing/${type}`, payload)); setModal(null); setMessage({ ok: id ? 'Đã cập nhật dữ liệu.' : 'Đã thêm dữ liệu.' }); await load(); } catch (error) { setMessage({ error: errorText(error, 'Lưu dữ liệu thất bại.') }); } finally { setSaving(false); } };
  const remove = async () => { setSaving(true); try { await api.delete(`/housing/${modal.resource}/${modal.item.id}`); setModal(null); setMessage({ ok: 'Đã xóa dữ liệu.' }); await load(); } catch (error) { setMessage({ error: errorText(error, 'Xóa dữ liệu thất bại.') }); } finally { setSaving(false); } };
  const changeOwner = async residentId => { setSaving(true); try { await api.put(`/housing/households/${modal.household.id}/owner/${residentId}`); setModal(null); setMessage({ ok: 'Đã thay đổi chủ hộ.' }); await load(); } catch (error) { setMessage({ error: errorText(error, 'Không thể thay đổi chủ hộ.') }); } finally { setSaving(false); } };
  const commonModal = modal?.type === 'delete' ? <ConfirmDelete {...modal} onConfirm={remove} onClose={() => setModal(null)} saving={saving} /> : modal?.type === 'detail' ? <Details item={modal.item} onClose={() => setModal(null)} /> : modal?.type === 'form' && <Modal title={modal.item.id ? 'Sửa thông tin' : `Thêm ${resource === 'apartments' ? 'căn hộ' : resource === 'households' ? 'hộ gia đình' : 'cư dân'}`} wide onClose={() => setModal(null)}>{resource === 'residents' ? <ResidentForm value={modal.item} households={households.filter(h => h.status === 'ACTIVE')} onSave={f => save('residents', f)} onClose={() => setModal(null)} saving={saving} /> : <FieldsForm value={modal.item} type={resource} apartments={data.apartments} onSave={f => save(resource, f)} onClose={() => setModal(null)} saving={saving} />}</Modal>;
  if (resource === 'members') {
    return <div className="page-container">
      <div className="page-header"><div><h2>Quản lý chủ hộ và thành viên</h2><p>Nhấn vào tên chủ hộ để xem các thành viên trong gia đình.</p></div><button className="btn btn-secondary" onClick={exportHousing} disabled={loading}>Xuất Excel</button></div>
      {message && <div className={`alert ${message.error ? 'alert-error' : 'alert-success'}`} role="status">{message.error || message.ok}</div>}
      <div className="section-card">
        <div className="section-title">Danh sách chủ hộ ({householdGroups.length})</div>
        {loading ? <div className="empty-state">Đang tải...</div> : householdGroups.length === 0 ? <div className="empty-state">Chưa có hộ gia đình.</div> : <div className="household-list">{householdGroups.map(household => {
          const expanded = openHousehold === household.id;
          return <div className="household-item" key={household.id}>
            <div className="household-heading">
              <button type="button" id={`owner-${household.id}`} className="household-toggle" aria-expanded={expanded} aria-controls={`members-${household.id}`} onClick={() => setOpenHousehold(expanded ? null : household.id)}>
                <span className="household-arrow" aria-hidden="true">{expanded ? '▾' : '▸'}</span><span>{household.owner_name}</span>
              </button>
              <button type="button" className="btn btn-secondary" aria-label={`Sửa chủ hộ ${household.owner_name}`} title={household.status === 'ACTIVE' ? 'Thay đổi chủ hộ' : 'Hộ đã chuyển đi không thể đổi chủ hộ'} disabled={saving || household.status !== 'ACTIVE'} onClick={() => { setMessage(null); setModal({ type: 'owner', household }); }}>Sửa</button>
            </div>
            <div id={`members-${household.id}`} role="region" aria-labelledby={`owner-${household.id}`} hidden={!expanded} className="household-members">
              <p className="form-hint">Mã hộ: {household.household_code} · Căn hộ: {household.apartmentCode} · {label(household.status, householdStatusLabels)} · {household.members.length} thành viên</p>
              {household.members.length === 0 ? <div className="empty-state">Hộ này chưa có thông tin thành viên.</div> : <div className="table-wrapper"><table className="data-table"><thead><tr><th>Họ và tên</th><th>Quan hệ với chủ hộ</th><th>Ngày sinh</th><th>Số điện thoại</th><th>Trạng thái cư trú</th></tr></thead><tbody>{household.members.map(member => <tr key={member.id}><td className="font-bold">{member.full_name}</td><td>{member.relation_to_owner}</td><td>{dateText(member.date_of_birth)}</td><td>{member.phone || '-'}</td><td>{label(member.residence_status, residenceLabels)}</td></tr>)}</tbody></table></div>}
            </div>
          </div>;
        })}</div>}
      </div>
      {modal?.type === 'owner' && <ChangeOwnerForm household={modal.household} onSave={changeOwner} onClose={() => { if (!saving) setModal(null); }} saving={saving} error={message?.error} />}
    </div>;
  }
  if (resource === 'residents') return <div className="page-container"><div className="page-header"><div><h2>Quản lý cư dân</h2></div><button className="btn btn-secondary" onClick={exportHousing}>Xuất Excel</button><button className="btn btn-primary" onClick={() => setModal({ type: 'form', resource, item: { ...emptyResident } })}>＋ Thêm cư dân</button></div>{message && <div className={`alert ${message.error ? 'alert-error' : 'alert-success'}`}>{message.error || message.ok}</div>}<div className="section-card"><div className="section-title">Danh sách cư dân ({residents.length})</div><div className="table-wrapper"><table className="data-table"><thead><tr><th>STT</th><th>Họ và tên</th><th>CCCD</th><th>Số điện thoại</th><th>Quan hệ</th><th>Căn hộ</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>{loading ? <tr><td colSpan="8" className="empty-state">Đang tải...</td></tr> : residents.map((item, index) => <tr key={item.id}><td>{index + 1}</td><td className="font-bold">{item.full_name}</td><td>{item.cccd || '-'}</td><td>{item.phone || '-'}</td><td>{item.relation_to_owner}</td><td>{item.apartment?.apartment_code || '-'}</td><td><span className={`badge ${item.residence_status === 'THUONG_TRU' ? 'badge-success' : item.residence_status === 'TAM_TRU' ? 'badge-info' : 'badge-warning'}`}>{label(item.residence_status, residenceLabels)}</span></td><td><div className="row-actions"><button className="btn btn-secondary" onClick={() => setModal({ type: 'detail', item })}>Chi tiết</button><button className="btn btn-secondary" title="Sửa" onClick={() => setModal({ type: 'form', resource, item: { ...item } })}>Sửa</button><button className="btn btn-danger" title="Xóa" onClick={() => setModal({ type: 'delete', resource, item })}>Xóa</button></div></td></tr>)}</tbody></table></div></div>{commonModal}</div>;
  const title = resource === 'apartments' ? 'Căn hộ' : 'Hộ gia đình'; const items = data[resource] || []; const columns = resource === 'apartments' ? [['apartment_code', 'Mã căn hộ'], ['floor', 'Tầng'], ['area', 'Diện tích'], ['room_type', 'Loại'], ['status', 'Trạng thái']] : [['household_code', 'Mã hộ'], ['apartment_id', 'Căn hộ'], ['owner_name', 'Chủ hộ'], ['phone', 'Điện thoại'], ['move_in_date', 'Ngày vào'], ['status', 'Trạng thái']]; const value = (item, key) => key === 'apartment_id' ? data.apartments.find(a => a.id === item[key])?.apartment_code || '-' : key === 'status' ? label(item[key], resource === 'apartments' ? apartmentStatusLabels : householdStatusLabels) : key.endsWith('date') ? dateText(item[key]) : String(item[key] ?? '-');
  return <div className="page-container"><div className="page-header"><div><h2>Quản lý {title}</h2></div><button className="btn btn-secondary" onClick={exportHousing}>Xuất Excel</button><button className="btn btn-primary" onClick={() => setModal({ type: 'form', resource, item: resource === 'apartments' ? { ...apartmentEmpty } : { ...householdEmpty } })}>＋ Thêm {title.toLowerCase()}</button></div>{message && <div className={`alert ${message.error ? 'alert-error' : 'alert-success'}`}>{message.error || message.ok}</div>}<div className="section-card"><div className="section-title">Danh sách {title.toLowerCase()} ({items.length})</div><div className="table-wrapper"><table className="data-table"><thead><tr>{columns.map(([, name]) => <th key={name}>{name}</th>)}<th>Thao tác</th></tr></thead><tbody>{loading ? <tr><td colSpan={columns.length + 1} className="empty-state">Đang tải...</td></tr> : items.length === 0 ? <tr><td colSpan={columns.length + 1} className="empty-state">Chưa có dữ liệu.</td></tr> : items.map(item => <tr key={item.id}>{columns.map(([key]) => <td key={key}>{value(item, key)}</td>)}<td><div className="row-actions"><button className="btn btn-secondary" title="Sửa" onClick={() => setModal({ type: 'form', resource, item: { ...item } })}>Sửa</button><button className="btn btn-danger" title="Xóa" onClick={() => setModal({ type: 'delete', resource, item })}>Xóa</button></div></td></tr>)}</tbody></table></div></div>{commonModal}</div>;
}