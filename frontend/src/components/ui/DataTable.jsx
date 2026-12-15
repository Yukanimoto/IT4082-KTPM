import { useState } from 'react';
import { Button } from './Controls';
import { Empty } from './Feedback';
import Icon from './Icon';
import { number, sorted } from '../../utils/display';
import './table.css';

export function Pagination({ size, setSize, page, change, total }) {
  const last = Math.ceil(total / size);
  return (
    <div className="pagination between">
      <span aria-live="polite">
        {number((page - 1) * size + 1)}–{number(Math.min(page * size, total))} / {number(total)} kết quả
      </span>
      <div className="actions">
        <select
          aria-label="Số dòng mỗi trang"
          value={size}
          onChange={(e) => {
            change(1);
            setSize(+e.target.value);
          }}
        >
          {[10, 20, 50, 100].map((n) => (
            <option key={n} value={n}>
              {n} dòng
            </option>
          ))}
        </select>
        <Button icon="left" label="Trang trước" disabled={page === 1} onClick={() => change(page - 1)} />
        <span>
          {page} / {last}
        </span>
        <Button icon="right" label="Trang sau" disabled={page >= last} onClick={() => change(page + 1)} />
      </div>
    </div>
  );
}
// Each column defines a label, a field or cell renderer, optional sort accessor and style.
export default function DataTable({ title, rows, columns, rowKey = 'id', reset, empty, children, detail }) {
  const [size, setSize] = useState(10);
  const [cursor, change] = useState(1);
  const [sort, setSort] = useState({});
  const page = Math.min(cursor, Math.ceil(rows.length / size));
  const start = (page - 1) * size;
  const accessor = columns[sort.index]?.[2];
  const ordered = sorted(rows, typeof accessor === 'string' ? (r) => r[accessor] : accessor, sort.desc);
  return (
    <section className="card records">
      <div className="between table-title">
        <h2>
          {title} <span>{number(rows.length)}</span>
        </h2>
        {children}
      </div>
      {!rows.length ? (
        <Empty reset={reset} title={empty} />
      ) : (
        <>
          <div className="scroll-table" tabIndex={0} role="region" aria-label={title}>
            <table aria-label={title}>
              <thead>
                <tr>
                  {columns.map(([name, , get, style], i) => (
                    <th
                      scope="col"
                      key={name}
                      className={style}
                      aria-sort={sort.index === i ? (sort.desc ? 'descending' : 'ascending') : undefined}
                    >
                      {get ? (
                        <button
                          onClick={() => {
                            setSort({ index: i, desc: sort.index === i && !sort.desc });
                            change(1);
                          }}
                        >
                          {name}
                          <Icon
                            size={14}
                            name={sort.index === i ? (sort.desc ? 'down' : 'check') : 'sort'}
                          />
                        </button>
                      ) : (
                        name
                      )}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {ordered.slice(start, start + size).map((row, index) => (
                  <TableRow
                    key={row[rowKey] ?? index}
                    row={row}
                    index={index + start}
                    columns={columns}
                    detail={detail}
                  />
                ))}
              </tbody>
            </table>
          </div>
          <Pagination {...{ page, change, size, setSize }} total={rows.length} />
        </>
      )}
    </section>
  );
}
function TableRow({ row, index, columns, detail }) {
  return (
    <>
      <tr>
        {columns.map(([name, field, , style]) => {
          const value = typeof field === 'string' ? row[field] : field(row, index);
          return (
            <td data-label={name} key={name} className={style}>
              <div>{value == null || value === '' ? '—' : value}</div>
            </td>
          );
        })}
      </tr>
      {detail?.(row) && (
        <tr className="expanded">
          <td colSpan={columns.length}>{detail(row)}</td>
        </tr>
      )}
    </>
  );
}
