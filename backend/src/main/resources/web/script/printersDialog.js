import { showAlert } from './alert.js';
import { api } from './api.js';

/** Escolha da impressora das etiquetas. A padrão do sistema fica marcada para não ser escolhida por engano. */
export function initPrintersDialog() {
    const dialog = document.getElementById('printersDialog');
    const list = document.getElementById('printersList');
    const empty = document.getElementById('printersEmpty');
    const notice = document.getElementById('printersNotice');
    const current = document.getElementById('printerCurrent');

    const warn = message => {
        notice.hidden = !message;
        notice.textContent = message || '';
    };

    const choose = async printer => {
        if (printer.systemDefault && !confirm(`"${printer.name}" é a impressora padrão do Windows (cupons do iFood).\n`
            + 'Ela imprime texto comum, não etiquetas ZPL. Usar mesmo assim?')) return;
        try {
            const message = await api('PUT', '/printer', { name: printer.name });
            await load();
            dialog.close();
            showAlert(message);
        } catch (error) {
            showAlert(error.message, 'error');
        }
    };

    const render = ({ current: name, automatic, printers }) => {
        const selected = printers.find(printer => printer.selected);
        current.textContent = selected ? selected.name : 'escolher';
        if (!name) warn('Nenhuma Zebra encontrada automaticamente. Confira se o driver ZDesigner está instalado ou escolha na lista.');
        else if (!selected) warn(`A impressora "${name}" não foi encontrada. Confira se ela está ligada ou escolha outra.`);
        else if (selected.systemDefault) warn('A impressora escolhida é a padrão do Windows. Confira se ela é mesmo a Zebra.');
        else warn('');
        empty.hidden = printers.length > 0;
        list.replaceChildren(...printers.map(printer => {
            const item = document.createElement('li');
            if (printer.selected) item.className = 'printer-selected';
            const label = document.createElement('div');
            const title = document.createElement('span');
            title.className = 'printer-name';
            title.textContent = printer.name;
            const tag = document.createElement('span');
            tag.className = 'printer-tag';
            tag.textContent = [printer.selected && (automatic ? 'Usada nas etiquetas (achada pelo driver)' : 'Usada nas etiquetas'),
                printer.systemDefault && 'Padrão do Windows (cupons)'].filter(Boolean).join(' · ');
            label.append(title, tag);
            const button = document.createElement('button');
            button.type = 'button';
            button.className = printer.selected ? 'btn-secondary btn-small' : 'btn-primary btn-small';
            button.textContent = printer.selected ? 'Escolhida' : 'Usar esta';
            button.disabled = printer.selected;
            button.addEventListener('click', () => choose(printer));
            item.append(label, button);
            return item;
        }));
        return Boolean(selected);
    };

    const load = async () => render(await api('GET', '/printers'));

    document.getElementById('printersRefresh').addEventListener('click', () =>
        load().catch(error => showAlert(error.message, 'error')));
    document.getElementById('openPrinters').addEventListener('click', () =>
        load().then(() => dialog.showModal()).catch(error => showAlert(error.message, 'error')));

    // Sem impressora válida, a tela já abre a escolha: evita descobrir o problema só na hora de imprimir.
    load().then(ok => { if (!ok) dialog.showModal(); }).catch(error => {
        current.textContent = 'indisponível';
        showAlert(error.message, 'error');
    });
}
