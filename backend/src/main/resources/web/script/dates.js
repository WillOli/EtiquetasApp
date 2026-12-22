/** Datas AAAA-MM-DD no fuso do computador. toISOString() usa UTC e adianta um dia a partir das 21h no Brasil. */
export function todayISO(now = new Date()) {
    const pad = number => String(number).padStart(2, '0');
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function addDays(iso, days) {
    const [year, month, day] = iso.split('-').map(Number);
    return new Date(Date.UTC(year, month - 1, day + days)).toISOString().slice(0, 10);
}

export function toBrazilian(iso) {
    const [date] = String(iso || '').split('T');
    return /^\d{4}-\d{2}-\d{2}$/.test(date) ? date.split('-').reverse().join('/') : date;
}

/** Aceita também DD/MM/AAAA, formato permitido pela API e presente em pedidos antigos. */
export function toISO(value) {
    const text = String(value || '');
    return /^\d{2}\/\d{2}\/\d{4}$/.test(text) ? text.split('/').reverse().join('-') : text;
}
