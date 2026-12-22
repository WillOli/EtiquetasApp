import { findProduct } from './catalog.js';
import { addDays, todayISO, toBrazilian } from './dates.js';
import { MODES } from './modes.js';

const elementOf = (mode, field) => document.getElementById(MODES[mode].fields[field][0]);

/**
 * data-auto marca valores preenchidos pelo aplicativo. Só eles são atualizados sozinhos;
 * o que o operador digitou nunca é trocado, exceto ao escolher outro produto com prazo cadastrado.
 */
function setAuto(input, value) {
    input.value = value;
    input.dataset.auto = 'true';
}

let currentDay = todayISO();
let lastProductId = null;

function showHint(text) {
    document.getElementById('shelfLifeHint').textContent = text;
}

export function readValues(mode) {
    return Object.fromEntries(Object.keys(MODES[mode].fields).map(field => [field, elementOf(mode, field).value.trim()]));
}

export function resetForm(mode) {
    showHint('');
    if (!MODES[mode]) return;
    const config = MODES[mode];
    currentDay = todayISO();
    lastProductId = null;
    for (const field of Object.keys(config.fields)) {
        setAuto(elementOf(mode, field), config.startDates.includes(field) ? currentDay : config.defaults[field] || '');
    }
}

export function fillForm(mode, values) {
    for (const [field, value] of Object.entries(values)) {
        const input = elementOf(mode, field);
        input.value = value;
        delete input.dataset.auto;
    }
    lastProductId = findProduct(mode, values[MODES[mode].product])?.id ?? null;
    showHint('Dados do histórico. Confira as datas antes de imprimir; a etiqueta simples recebe um registro novo.');
}

/** Calcula a validade pelo prazo cadastrado para o produto. */
export function applyShelfLife(mode) {
    if (!MODES[mode]) return; // A etiqueta livre não tem campos fixos.
    const config = MODES[mode];
    const product = findProduct(mode, elementOf(mode, config.product).value);
    const expiration = elementOf(mode, config.expiration);
    const start = elementOf(mode, config.shelfLifeFrom).value;
    const productChanged = (product?.id ?? null) !== lastProductId;
    lastProductId = product?.id ?? null;
    const hasShelfLife = Number.isInteger(product?.shelfLifeDays);

    if (hasShelfLife && start && (productChanged || expiration.dataset.auto || !expiration.value)) {
        setAuto(expiration, addDays(start, product.shelfLifeDays));
        showHint(`Validade calculada pelo cadastro: ${toBrazilian(start)} + ${product.shelfLifeDays} dia(s).`);
        return;
    }
    if (!hasShelfLife && expiration.dataset.auto) expiration.value = '';
    showHint(product && !hasShelfLife ? 'Produto sem prazo cadastrado: informe a validade.' : '');
}

/** Tela aberta de um dia para o outro: atualiza as datas que ainda eram o "hoje" automático. */
export function refreshDay(mode) {
    if (!MODES[mode]) return false; // As datas da etiqueta livre são preenchidas pelo servidor.
    const today = todayISO();
    if (today === currentDay) return false;
    currentDay = today;
    for (const field of MODES[mode].startDates) {
        const input = elementOf(mode, field);
        if (input.dataset.auto) setAuto(input, today);
    }
    applyShelfLife(mode);
    return true;
}

export function initForm(getMode, onChange) {
    for (const [mode, config] of Object.entries(MODES)) {
        for (const field of Object.keys(config.fields)) {
            const input = elementOf(mode, field);
            const changed = () => {
                delete input.dataset.auto;
                if (field === config.product || field === config.shelfLifeFrom) applyShelfLife(mode);
                onChange();
            };
            input.addEventListener('input', changed);
            input.addEventListener('change', changed);
        }
    }
    const checkDay = () => { if (refreshDay(getMode())) onChange(); };
    document.addEventListener('visibilitychange', checkDay);
    window.addEventListener('focus', checkDay);
    setInterval(checkDay, 60_000);
}
