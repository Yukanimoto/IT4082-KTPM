import feeService from '../../services/feeService';
import { Drawer } from '../../components/ui/Dialog';
import { Field } from '../../components/ui/Controls';
export default function CampaignUpdate({ campaign, save, ...props }) {
  function submit(e) {
    const data = Object.fromEntries(new FormData(e.currentTarget));
    save(
      () =>
        feeService.updateCampaign(campaign.id, {
          ...data,
          feeTypeId: campaign.fee_type_id,
          billingMonth: campaign.billing_month,
          billingYear: campaign.billing_year,
        }),
      'Đã cập nhật đợt thu.',
    );
  }
  return (
    <Drawer title="Cập nhật đợt thu" onSubmit={submit} {...props}>
      <Field
        label="Tên đợt thu"
        name="campaignName"
        required
        maxLength={150}
        defaultValue={campaign.campaign_name}
      />
      <Field
        label="Hạn nộp"
        name="dueDate"
        type="date"
        required
        defaultValue={String(campaign.due_date).slice(0, 10)}
      />
    </Drawer>
  );
}
