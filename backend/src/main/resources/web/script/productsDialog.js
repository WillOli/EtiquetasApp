import { showAlert } from './alert.js';
import { api } from './api.js';
import { loadProducts, productsOf } from './catalog.js';

const START = {
    SIMPLE: 'da fabricação', VALIDITY: 'da abertura', IMMEDIATE_CONSUMPTION: 'da fabricação', PRODUCTION: 'da preparação',
};

function button(text, className, onClick) {
    const element = document.createElement('button');
    element.type = 'button';
    element.className = `${className} btn-small`;
    element.textContent = text;
    element.addEventListener('click', onClick);
    return element;
}

function input(type, value, label) {
    const element = document.createElement('input');
    element.type = type;
    element.value = value ?? '';
    element.setAttribute('aria-label', label);
    if (type === 'number') { element.min = '0'; element.max = '3650'; element.step = '1'; element.placeholder = 'dias'; }
    else element.maxLength = 80;
    return element;
}

const daysOf = field => (field.value === '' ? null : Number(field.value));

export function initProductsDialog(getMode, onChange) {
    const dialog = document.getElementById('productsDialog');
    const module = document.getElementById('productsModule');
    const rows = document.getElementById('productsRows');
    const form = document.getElementById('productForm');
    const name = document.getElementById('newProductName');
    const days = document.getElementById('newProductDays');

    const render = () => {
        document.getElementById('productsHelp').textContent =
            `O prazo conta em dias a partir ${START[module.value]}. Sem prazo, o operador informa a validade.`;
        rows.replaceChildren(...productsOf(module.value).map(product => {
            const row = document.createElement('tr');
            const nameField = input('text', product.name, `Nome de ${product.name}`);
            const daysField = input('number', product.shelfLifeDays, `Prazo em dias de ${product.name}`);
            const save = button('Salvar', 'btn-secondary', () => run(() => api('PUT', `/products/${product.id}`,
                { module: product.module, name: nameField.value, shelfLifeDays: daysOf(daysField) }), 'Produto atualizado.'));
            const remove = button('Excluir', 'btn-secondary', () => {
                // Segundo clique confirma, para não apagar por engano.
                if (remove.dataset.confirm) run(() => api('DELETE', `/products/${product.id}`), 'Produto excluído.');
                else { remove.dataset.confirm = 'true'; remove.textContent = 'Confirmar?'; }
            });
            remove.addEventListener('blur', () => { delete remove.dataset.confirm; remove.textContent = 'Excluir'; });
            for (const cell of [[nameField], [daysField], [save, remove]]) {
                const td = document.createElement('td');
                td.append(...cell);
                row.append(td);
            }
            return row;
        }));
    };

    const run = async (action, message) => {
        try {
            await action();
            await loadProducts();
            render();
            onChange();
            showAlert(message);
            return true;
        } catch (error) {
            showAlert(error.message, 'error');
            return false;
        }
    };

    form.addEventListener('submit', async event => {
        event.preventDefault();
        const body = { module: module.value, name: name.value, shelfLifeDays: daysOf(days) };
        if (await run(() => api('POST', '/products', body), 'Produto cadastrado.')) form.reset();
    });
    module.addEventListener('change', render);
    document.getElementById('openProducts').addEventListener('click', async () => {
        module.value = getMode() === 'FREE' ? 'SIMPLE' : getMode();
        try { await loadProducts(); } catch (error) { showAlert(error.message, 'error'); return; }
        render();
        dialog.showModal();
    });
}
