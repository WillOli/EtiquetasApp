/** Liga os módulos da tela de impressão de etiquetas do Espaço Vista. */
import { showAlert } from './alert.js';
import { api } from './api.js';
import { initAutocomplete } from './autocomplete.js';
import { loadProducts } from './catalog.js';
import { todayISO } from './dates.js';
import { initFavicon } from './favicon.js';
import { applyShelfLife, fillForm, initForm, readValues, refreshDay, resetForm } from './form.js';
import { initHistoryDialog } from './historyDialog.js';
import { DOUBLE_LABELS, findError, MODES, valuesFromRequest } from './modes.js';
import { initProductsDialog } from './productsDialog.js';
import { getLabelPrintStyle, initLabelPreview } from './utils/labelPreview.js';

const byId = id => document.getElementById(id);
const quantity = byId('labelQuantity');
const labelType = byId('labelType');
let mode = 'SIMPLE';
let refreshPreview = () => {};

function switchMode(next) {
    mode = next;
    for (const [key, config] of Object.entries(MODES)) {
        const active = key === mode;
        byId(config.button).classList.toggle('btn-primary', active);
        byId(config.button).classList.toggle('btn-secondary', !active);
        byId(config.button).setAttribute('aria-pressed', String(active));
        byId(config.form).classList.toggle('hidden', !active);
        byId(config.suggestions).classList.add('hidden');
    }
    const form = byId(MODES[mode].form);
    // Reinicia a animação quando o usuário volta a um modo já visitado.
    form.classList.remove('mode-form-enter');
    void form.offsetWidth;
    form.classList.add('mode-form-enter');
    form.addEventListener('animationend', () => form.classList.remove('mode-form-enter'), { once: true });
    resetForm(mode);
    refreshPreview();
}

function updateQuantityInfo() {
    const requested = parseInt(quantity.value, 10) || 0;
    const physical = DOUBLE_LABELS.includes(labelType.value) ? requested * 2 : requested;
    byId('duplicate-info-text').textContent = `Quantidade solicitada: ${requested}, Etiquetas previstas: ${physical}`;
}

function setLoading(loading) {
    const button = byId('printButton');
    button.disabled = loading;
    button.classList.toggle('opacity-70', loading);
    button.classList.toggle('cursor-not-allowed', loading);
    byId('spinner').classList.toggle('hidden', !loading);
    byId('printButtonText').textContent = loading ? 'Enviando à fila...' : 'Imprimir Etiquetas';
}

async function print() {
    if (refreshDay(mode)) {
        refreshPreview();
        showAlert('O dia mudou e as datas foram atualizadas. Confira e imprima de novo.', 'error');
        return;
    }
    const values = { ...readValues(mode) };
    for (const [field, fallback] of Object.entries(MODES[mode].defaults)) values[field] ||= fallback;
    const requested = Number(quantity.value);
    const error = findError(mode, values, requested, todayISO());
    if (error) {
        showAlert(error, 'error');
        return;
    }
    setLoading(true);
    try {
        showAlert(await api('POST', MODES[mode].endpoint, {
            ...values, quantity: requested, labelType: labelType.value, style: getLabelPrintStyle(mode),
        }));
    } catch (failure) {
        showAlert(failure.message, 'error');
    } finally {
        setLoading(false);
    }
}

function reuse(entry) {
    switchMode(entry.module);
    fillForm(entry.module, valuesFromRequest(entry.module, entry.request));
    quantity.value = entry.quantity;
    // A dupla antiga (25 mm) não aparece mais na lista: usa a dupla atual.
    labelType.value = DOUBLE_LABELS.includes(entry.labelType) ? 'STANDARD' : entry.labelType;
    updateQuantityInfo();
    refreshPreview();
}

function productsChanged() {
    applyShelfLife(mode);
    refreshPreview();
}

for (const [key, config] of Object.entries(MODES)) {
    byId(config.button).addEventListener('click', () => switchMode(key));
    initAutocomplete(byId(config.fields[config.product][0]), byId(config.suggestions), key);
}
document.querySelectorAll('dialog [data-close]').forEach(button =>
    button.addEventListener('click', () => button.closest('dialog').close()));
quantity.addEventListener('input', updateQuantityInfo);
labelType.addEventListener('change', updateQuantityInfo);
byId('printButton').addEventListener('click', print);

initFavicon();
initForm(() => mode, () => refreshPreview());
initProductsDialog(() => mode, productsChanged);
initHistoryDialog(reuse);
refreshPreview = initLabelPreview(() => mode);
switchMode('SIMPLE');
updateQuantityInfo();
// Sem o cadastro ainda dá para digitar o produto e imprimir.
loadProducts().then(productsChanged).catch(error => showAlert(error.message, 'error'));
