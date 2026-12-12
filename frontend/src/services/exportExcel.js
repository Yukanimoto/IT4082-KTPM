export function exportExcel(filename, columns, rows) {
  const escapeCsv = value => `"${String(value ?? '').replace(/"/g, '""')}"`;
  const content = [columns.map(([, label]) => escapeCsv(label)).join(','), ...rows.map(row => columns.map(([key]) => escapeCsv(row[key])).join(','))].join('\r\n');
  // Excel on Windows needs the UTF-8 BOM to detect Vietnamese characters in CSV.
  const utf8Bom = new Uint8Array([0xef, 0xbb, 0xbf]);
  const blob = new Blob([utf8Bom, content], { type: 'text/csv;charset=utf-8;' });
  downloadFile(filename.endsWith('.csv') ? filename : `${filename}.csv`, blob);
}

export function downloadFile(filename, blob) {
  const link = document.createElement('a');
  const url = URL.createObjectURL(blob);
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 0);
}