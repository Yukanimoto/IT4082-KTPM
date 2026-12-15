import { Button, Field, Options } from './Controls';
export default function ListFilter({
  filter,
  setFilter,
  reset,
  options,
  placeholder,
  label = 'Trạng thái',
}) {
  return (
    <div className="card filters">
      <Field
        label="Tìm kiếm"
        type="search"
        icon="search"
        placeholder={placeholder}
        value={filter.keyword}
        onChange={(e) => setFilter({ ...filter, keyword: e.target.value })}
      />
      <Field
        label={label}
        value={filter.status}
        onChange={(e) => setFilter({ ...filter, status: e.target.value })}
      >
        <option value="">Tất cả</option>
        <Options items={options} />
      </Field>
      <Button onClick={reset}>Đặt lại</Button>
    </div>
  );
}
