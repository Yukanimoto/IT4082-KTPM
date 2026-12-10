import { useState } from 'react';
import feeService from '../../services/feeService';

export default function CampaignUpdate({ campaign, onSaved }) {
  const [name, setName] = useState(campaign.campaign_name);
  const [due, setDue] = useState(String(campaign.due_date).slice(0, 10));
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const save = async e => {
    e.preventDefault(); setBusy(true); setError('');
    try {
      await feeService.updateCampaign(campaign.id, {
        campaignName: name, dueDate: due, feeTypeId: campaign.fee_type_id,
        billingMonth: campaign.billing_month, billingYear: campaign.billing_year,
      });
      onSaved();
    } catch (err) { setError(err.response?.data?.message || 'Không thể cập nhật.'); }
    finally { setBusy(false); }
  };
  return <form onSubmit={save} className="filter-bar">
    <label>Tên đợt thu <input required maxLength={150} value={name} onChange={e => setName(e.target.value)} /></label>
    <label>Hạn nộp <input required type="date" value={due} onChange={e => setDue(e.target.value)} /></label>
    <button className="btn btn-primary" disabled={busy}>Lưu cập nhật</button>
    {error && <span role="alert">{error}</span>}
  </form>;
}