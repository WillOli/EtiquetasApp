/** Liga os módulos da tela de impressão de etiquetas do Espaço Vista. */
import { showAlert } from './alert.js';
import { api } from './api.js';
import { initAutocomplete } from './autocomplete.js';
import { loadProducts } from './catalog.js';
import { todayISO } from './dates.js';
import { initFavicon } from './favicon.js';
import { initFreeLabel } from './freeLabel.js';
import { applyShelfLife, fillForm, initForm, readValues, refreshDay, resetForm } from './form.js';
import { initHistoryDialog } from './historyDialog.js';
import { DOUBLE_LABELS, findError, findQuantityError, FREE, MODES, valuesFromRequest } from './modes.js';
import { initPrintersDialog } from './printersDialog.js';
import { initProductsDialog } from './productsDialog.js';
import { getLabelPrintStyle, initLabelPreview } from './utils/labelPreview.js';

const byId = id => document.getElementById(id);
const quantity = byId('labelQuantity');
const labelType = byId('labelType');
let mode = 'SIMPLE';
const tabs = { ...MODES, FREE };
let refreshPreview = () => {};
let freeLabel;

function switchMode(next) {
    mode = next;
    for (const [key, config] of Object.entries(tabs)) {
        const active = key === mode;
        byId(config.button).classList.toggle('btn-primary', active);
        byId(config.button).classList.toggle('btn-secondary', !active);
        byId(config.button).setAttribute('aria-pressed', String(active));
        byId(config.form).classList.toggle('hidden', !active);
        if (config.suggestions) byId(config.suggestions).classList.add('hidden');
    }
    const free = mode === 'FREE';
    byId('stylePanel').classList.toggle('hidden', free);
    byId('freePanel').classList.toggle('hidden', !free);
    byId('appLayout').dataset.mode = mode;
    const form = byId(tabs[mode].form);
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
    const requested = Number(quantity.value);
    if (mode === 'FREE') {
        const error = findQuantityError(requested) || freeLabel.error();
        if (error) showAlert(error, 'error');
        else await send(FREE.endpoint, { ...freeLabel.payload(), quantity: requested });
        return;
    }
    const values = { ...readValues(mode) };
    for (const [field, fallback] of Object.entries(MODES[mode].defaults)) values[field] ||= fallback;
    const error = findError(mode, values, requested, todayISO());
    if (error) {
        showAlert(error, 'error');
        return;
    }
    await send(MODES[mode].endpoint, {
        ...values, quantity: requested, labelType: labelType.value, style: getLabelPrintStyle(mode),
    });
}

async function send(endpoint, body) {
    setLoading(true);
    try {
        showAlert(await api('POST', endpoint, body));
    } catch (failure) {
        showAlert(failure.message, 'error');
    } finally {
        setLoading(false);
    }
}

function reuse(entry) {
    switchMode(entry.module);
    quantity.value = entry.quantity;
    // A dupla antiga (25 mm) não aparece mais na lista: usa a dupla atual.
    labelType.value = DOUBLE_LABELS.includes(entry.labelType) ? 'STANDARD' : entry.labelType;
    if (entry.module === 'FREE') freeLabel.load(entry.request);
    else fillForm(entry.module, valuesFromRequest(entry.module, entry.request));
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
byId(FREE.button).addEventListener('click', () => switchMode('FREE'));
document.querySelectorAll('dialog [data-close]').forEach(button =>
    button.addEventListener('click', () => button.closest('dialog').close()));
quantity.addEventListener('input', updateQuantityInfo);
labelType.addEventListener('change', updateQuantityInfo);
byId('printButton').addEventListener('click', print);

initFavicon();
initForm(() => mode, () => refreshPreview());
initProductsDialog(() => mode, productsChanged);
initHistoryDialog(reuse);
initPrintersDialog();
const refreshStyle = initLabelPreview(() => mode);
freeLabel = initFreeLabel(() => mode === 'FREE');
refreshPreview = () => (mode === 'FREE' ? freeLabel.refresh() : refreshStyle());
switchMode('SIMPLE');
updateQuantityInfo();
// Sem o cadastro ainda dá para digitar o produto e imprimir.
loadProducts().then(productsChanged).catch(error => showAlert(error.message, 'error'));
