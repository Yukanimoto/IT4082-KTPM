const paths = {
  dashboard: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
  building: 'M2 21h20M4 21V3h11v18m0-13h5v13M8 7h3m-3 4h3m-3 4h3M9 21v-3',
  apartment: 'M3 21h18M5 21V4q0-1 1-1h12q1 0 1 1v17M9 7h1m4 0h1m-6 4h1m4 0h1m-5 10v-6h4v6',
  house: 'M2 11 12 3l10 8m-18-1v10h6v-6h4v6h6V10',
  users: 'M2 20v-2q0-4 4-4h6q4 0 4 4v2M9 3a4 4 0 1 0 .1 0M16 4q6 3 0 7m2 3q4 1 4 5v1',
  user: 'M4 21v-2q0-5 5-5h6q5 0 5 5v2M12 3a4 4 0 1 0 .1 0',
  wallet: 'M20 8V6H5a2 2 0 0 1 0-4h12v4M3 4v14q0 2 2 2h15v-4m1-6h-5a3 3 0 0 0 0 6h5zM16 13h.2',
  receipt: 'M5 3l3 2 4-2 4 2 3-2v18l-3-2-4 2-4-2-3 2zM9 9h6m-6 4h6',
  card: 'M4 4h16q2 0 2 2v12q0 2-2 2H4q-2 0-2-2V6q0-2 2-2M2 9h20M6 15h4',
  calendar: 'M4 5h16q1 0 1 1v14q0 1-1 1H4q-1 0-1-1V6q0-1 1-1M7 3v4m10-4v4M3 10h18M7 14h2m4 0h2m-8 3h2',
  history: 'M3 5v5h5M3.5 10a9 9 0 1 1 1 7M12 7v5l3 2',
  search: 'M10.5 3a7.5 7.5 0 1 0 .01 0M16 16l5 5',
  filter: 'M3 5h18l-7 8v6l-4 2v-8z',
  download: 'M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5',
  plus: 'M5 12h14m-7-7v14',
  edit: 'M4 16 17 3q1-1 2 0l2 2q1 1 0 2L8 20l-5 1zM14 6l4 4',
  delete: 'M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7',
  eye: 'M2 12Q12-4 22 12 12 28 2 12M12 9a3 3 0 1 0 .1 0',
  eyeOff: 'M3 3l18 18M9 5q7-2 13 7l-3 4m-3 2q-8 3-14-6l4-5m4 3a3 3 0 0 0 4 4',
  more: 'M5 12h.2M12 12h.2M19 12h.2',
  down: 'M6 9l6 6 6-6',
  right: 'M9 6l6 6-6 6',
  left: 'M15 6l-6 6 6 6',
  arrow: 'M4 12h16m-6-6 6 6-6 6',
  close: 'M6 6l12 12M18 6 6 18',
  menu: 'M3 6h18M3 12h18M3 18h18',
  panel: 'M3 4h18v16H3zM9 4v16',
  refresh: 'M20 5v5h-5M4 19v-5h5M20 10a8 8 0 0 0-15-2m-1 6a8 8 0 0 0 15 2',
  check: 'M4 12l5 5L20 6',
  alert: 'M12 3 2 21h20zM12 9v5m0 3v.1',
  logout: 'M10 4H4v16h6M9 12h12m-5-5 5 5-5 5',
  settings: 'M4 7h4m4 0h8M4 17h8m4 0h4M10 5a2 2 0 1 0 .1 0M14 15a2 2 0 1 0 .1 0',
  heart: 'M12 21 4 13C-3 5 7 0 12 7c5-7 15-2 8 6z',
  lock: 'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3m-4 4v3',
  info: 'M12 2a10 10 0 1 0 .1 0M12 11v5m0-9v.1',
  sort: 'M8 4v16M4 8l4-4 4 4m4-4v16m-4-4 4 4 4-4',
  clock: 'M12 2a10 10 0 1 0 .1 0M12 6v6l4 2',
};
export default function Icon({ name, size = 18 }) {
  return (
    <svg
      aria-hidden="true"
      width={size}
      height={size}
      viewBox="0 0 24 24"
      stroke="currentColor"
      strokeWidth={name === 'more' ? 3.5 : 1.8}
      strokeLinecap="round"
      strokeLinejoin="round"
      fill="none"
    >
      <path d={paths[name]} />
    </svg>
  );
}
