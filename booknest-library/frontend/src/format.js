const vnd = new Intl.NumberFormat("vi-VN");

export const money = (amount) => `${vnd.format(amount)} VND`;
