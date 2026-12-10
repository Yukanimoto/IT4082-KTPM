export function exportExcel(filename, columns, rows) {
  const escapeCsv = value => `"${String(value ?? '').replace(/"/g, '""')}"`;
  const content = [columns.map(([, label]) => escapeCsv(label)).join(','), ...rows.map(row => columns.map(([key]) => escapeCsv(row[key])).join(','))].join('\r\n');
  // Excel on Windows needs the UTF-8 BOM to detect Vietnamese characters in CSV.
  const utf8Bom = new Uint8Array([0xef, 0xbb, 0xbf]);
  const blob = new Blob([utf8Bom, content], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = filename.endsWith('.csv') ? filename : `${filename}.csv`;
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 0);
}