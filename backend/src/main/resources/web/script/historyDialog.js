import { showAlert } from './alert.js';
import { api } from './api.js';
import { toBrazilian } from './dates.js';
import { modeName } from './modes.js';

const number = value => String(value).padStart(5, '0');

function registrations({ firstRegistration: first, lastRegistration: last }) {
    if (first == null) return '—';
    return first === last ? number(first) : `${number(first)} a ${number(last)}`;
}

export function initHistoryDialog(onReuse) {
    const dialog = document.getElementById('historyDialog');
    const search = document.getElementById('historySearch');
    const rows = document.getElementById('historyRows');
    const empty = document.getElementById('historyEmpty');
    let latest = 0;

    const render = entries => {
        empty.hidden = entries.length > 0;
        rows.replaceChildren(...entries.map(entry => {
            const row = document.createElement('tr');
            const reuse = document.createElement('button');
            reuse.type = 'button';
            reuse.className = 'btn-secondary btn-small';
            reuse.textContent = 'Usar de novo';
            reuse.addEventListener('click', () => { dialog.close(); onReuse(entry); });
            const cells = [
                `${toBrazilian(entry.printedAt)} ${entry.printedAt.slice(11, 16)}`, entry.product,
                modeName(entry.module), entry.quantity, registrations(entry),
                entry.sent ? 'Enviado à fila' : 'Falhou', reuse,
            ];
            row.append(...cells.map(content => {
                const cell = document.createElement('td');
                cell.append(content);
                return cell;
            }));
            if (!entry.sent) row.className = 'history-failed';
            return row;
        }));
    };

    const load = async () => {
        const request = ++latest;
        const entries = await api('GET', `/history?q=${encodeURIComponent(search.value.trim())}`);
        if (request === latest) render(entries); // Resposta antiga não substitui a busca atual.
    };
    const loadOrWarn = () => load().catch(error => showAlert(error.message, 'error'));

    let timer;
    search.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(loadOrWarn, 200); });
    document.getElementById('openHistory').addEventListener('click', () => {
        search.value = '';
        load().then(() => dialog.showModal()).catch(error => showAlert(error.message, 'error'));
    });
}
