export const navigation = [
  [
    'Điều hành',
    [
      ['/dashboard', 'Tổng quan', 'dashboard'],
      ['/search', 'Tra cứu thông tin', 'search'],
    ],
  ],
  [
    'Quản lý cư dân',
    [
      ['/housing/apartments', 'Căn hộ', 'apartment'],
      ['/housing/households', 'Hộ gia đình', 'house'],
      ['/housing/residents', 'Cư dân', 'users'],
      ['/housing/members', 'Chủ hộ & thành viên', 'user'],
    ],
  ],
  [
    'Quản lý thu phí',
    [
      ['/fees/types', 'Loại phí', 'receipt'],
      ['/fees/campaigns', 'Đợt thu phí', 'calendar'],
      ['/fees/receivables', 'Công nợ', 'wallet'],
      ['/fees/voluntary', 'Đóng góp tự nguyện', 'heart'],
      ['/fees/payments', 'Lịch sử giao dịch', 'history'],
    ],
  ],
];
export const pageInfo = Object.fromEntries(
  [
    ...navigation,
    [
      'Tài khoản',
      [
        ['/profile', 'Thông tin cá nhân'],
        ['/change-password', 'Đổi mật khẩu'],
      ],
    ],
  ].flatMap(([group, items]) => items.map(([url, title]) => [url, { group, title }])),
);
