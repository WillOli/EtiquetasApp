/** Editor da etiqueta livre: o usuário arrasta textos, linhas e molduras; o servidor calcula a impressão. */
import { api } from './api.js';
import { centerElement, clampElement, describe, findDesignError, FORMATS, MAX_ELEMENTS, newElement, readDesign } from './freeDesign.js';

const STORAGE_KEY = 'etiquetas-livre-v1';
const UNDO_LIMIT = 50;
const byId = id => document.getElementById(id);
const percent = (part, whole) => `${part / whole * 100}%`;

function readSaved() {
    try { return JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}') || {}; } catch { return {}; }
}

export function initFreeLabel(isActive) {
    const canvas = byId('freeCanvas');
    const list = byId('freeList');
    const props = byId('freeProps');
    const warning = byId('freeWarning');
    const labelType = byId('labelType');
    const title = byId('freeTitle');
    const fields = [...props.querySelectorAll('[data-field]')];
    const saved = readSaved();
    let designs = saved.designs || {};
    title.value = saved.title || '';

    let selected = 0;
    let undo = [];
    let lastChange = { key: null, at: 0 };
    let dragging = false;
    let latest = 0;
    let timer;

    const format = () => labelType.value;
    const elements = () => (designs[format()] ??= [newElement('text', format(), 'Seu texto aqui')]);

    function save() {
        try { localStorage.setItem(STORAGE_KEY, JSON.stringify({ title: title.value, designs })); }
        catch { /* O editor continua funcionando sem armazenamento. */ }
    }

    /** Alterações seguidas do mesmo campo (digitar, mover o controle) contam como um passo do Desfazer. */
    function remember(key = null) {
        const now = Date.now();
        if (key === null || key !== lastChange.key || now - lastChange.at > 1000) {
            undo.push({ format: format(), design: JSON.stringify(elements()) });
            undo = undo.slice(-UNDO_LIMIT);
        }
        lastChange = { key, at: now };
    }

    function changed() {
        save();
        refresh();
    }

    function update(patch, key) {
        const current = elements()[selected];
        if (!current) return;
        remember(key);
        elements()[selected] = clampElement({ ...current, ...patch }, format());
        changed();
    }

    function add(type, text) {
        if (elements().length >= MAX_ELEMENTS) return showWarning(`A etiqueta aceita no máximo ${MAX_ELEMENTS} elementos.`);
        remember();
        elements().push(newElement(type, format(), text, elements()));
        selected = elements().length - 1;
        changed();
        if (type === 'text') { byId('freeText').focus(); byId('freeText').select(); }
    }

    function remove() {
        if (!elements()[selected]) return;
        remember();
        elements().splice(selected, 1);
        selected = Math.max(0, Math.min(selected, elements().length - 1));
        changed();
    }

    function select(index) {
        selected = index;
        canvas.querySelectorAll('.free-item').forEach(node =>
            node.classList.toggle('is-selected', Number(node.dataset.index) === index && node.tabIndex === 0));
        syncPanel();
    }

    function showWarning(message) {
        warning.textContent = message;
        warning.hidden = !message;
    }

    // ---------- Painel do elemento ----------

    function syncPanel() {
        const element = elements()[selected];
        list.replaceChildren(...elements().map((item, index) => {
            const button = document.createElement('button');
            button.type = 'button';
            button.textContent = describe(item);
            button.setAttribute('aria-pressed', String(index === selected));
            button.addEventListener('click', () => select(index));
            return button;
        }));
        props.hidden = !element;
        byId('freeEmpty').hidden = Boolean(element);
        byId('freeUndo').disabled = !undo.length;
        if (!element) return;
        props.querySelectorAll('[data-for]').forEach(group => { group.hidden = !group.dataset.for.split(' ').includes(element.type); });
        for (const field of fields) {
            const value = element[field.dataset.field];
            if (field.type === 'checkbox') field.checked = value;
            else if (field !== document.activeElement || field.type === 'range') field.value = String(value);
        }
        byId('freeSizeValue').textContent = `${element.sizeMm.toLocaleString('pt-BR')} mm`;
    }

    // ---------- Etiqueta ----------

    function draw(page) {
        const hadFocus = canvas.contains(document.activeElement);
        canvas.style.aspectRatio = `${page.width} / ${page.height}`;
        const papers = page.stickers.map(sticker => {
            const paper = document.createElement('div');
            paper.className = 'free-paper';
            paper.style.left = percent(sticker.x, page.width);
            paper.style.width = percent(sticker.width, page.width);
            return paper;
        });
        canvas.replaceChildren(...papers, ...page.items.map(item => drawItem(item, page)));
        if (hadFocus) canvas.querySelector('.is-selected')?.focus();
        const cut = page.items.find(item => item.overflow);
        showWarning(cut ? `${cut.type === 'text' ? `"${cut.text}"` : 'Um elemento'} não cabe na etiqueta e sairia cortado. Diminua a letra, aumente a largura ou mude de lugar.` : '');
    }

    function drawItem(item, page) {
        const node = document.createElement('div');
        node.className = `free-item free-${item.type}`;
        node.dataset.index = String(item.index);
        node.classList.toggle('is-cut', item.overflow);
        Object.assign(node.style, {
            left: percent(item.x, page.width), top: percent(item.y, page.height),
            width: percent(item.width, page.width), height: percent(item.height, page.height),
        });
        if (item.type === 'text') {
            const text = document.createElement('div');
            // Mesma proporção das letras da Zebra: a padrão é condensada e as matrizes são monoespaçadas.
            const scale = item.fontFamily === '0' ? 0.8 : 1.11;
            text.className = item.fontFamily === '0' ? 'free-letters' : 'free-letters free-mono';
            text.textContent = item.text || 'Texto vazio';
            text.classList.toggle('is-empty', !item.text);
            Object.assign(text.style, {
                width: `${100 / scale}%`, transform: `scaleX(${scale})`, fontSize: `${item.font / page.height * 100}cqh`,
                textAlign: item.alignment, fontWeight: item.bold ? '800' : '500', whiteSpace: item.lines > 1 ? 'normal' : 'nowrap',
            });
            node.append(text);
        } else if (item.type === 'box') {
            node.style.borderWidth = `${item.thickness / page.height * 100}cqh`;
        }
        // Na dupla, a segunda etiqueta é uma cópia: só a primeira é editada.
        if (item.sticker > 0) return node;
        node.tabIndex = 0;
        node.setAttribute('role', 'button');
        node.setAttribute('aria-label', `${item.text || describe({ type: item.type, text: '' })}. Use as setas para mover.`);
        node.classList.toggle('is-selected', item.index === selected);
        const handle = document.createElement('span');
        handle.className = 'free-handle';
        node.append(handle);
        node.addEventListener('pointerdown', event => startDrag(event, node, event.target === handle));
        node.addEventListener('focus', () => { if (selected !== item.index) select(item.index); });
        node.addEventListener('keydown', moveWithKeyboard);
        return node;
    }

    function startDrag(event, node, resizing) {
        if (event.button !== 0) return;
        event.preventDefault();
        select(Number(node.dataset.index));
        node.focus({ preventScroll: true });
        const original = elements()[selected];
        const index = selected;
        const [, labelHeight] = FORMATS[format()];
        const box = canvas.getBoundingClientRect();
        const mmPerPixel = labelHeight / box.height;
        const pageWidth = box.width * mmPerPixel;
        let next = original;
        dragging = true;
        node.setPointerCapture(event.pointerId);

        const move = current => {
            const dx = (current.clientX - event.clientX) * mmPerPixel;
            const dy = (current.clientY - event.clientY) * mmPerPixel;
            next = clampElement(resizing
                // O elemento cresce até a borda, sem sair do lugar.
                ? { ...original, widthMm: Math.min(original.widthMm + dx, FORMATS[format()][0] - original.xMm),
                    heightMm: Math.min(original.heightMm + dy, labelHeight - original.yMm) }
                : { ...original, xMm: original.xMm + dx, yMm: original.yMm + dy }, format());
            node.style.left = percent(next.xMm, pageWidth);
            node.style.top = percent(next.yMm, labelHeight);
            if (resizing && next.type !== 'vline') node.style.width = percent(next.widthMm, pageWidth);
            if (resizing && ['vline', 'box'].includes(next.type)) node.style.height = percent(next.heightMm, labelHeight);
        };
        const stop = () => {
            node.removeEventListener('pointermove', move);
            node.removeEventListener('pointerup', stop);
            node.removeEventListener('pointercancel', stop);
            dragging = false;
            if (JSON.stringify(next) !== JSON.stringify(original)) {
                remember();
                elements()[index] = next;
                save();
            }
            refresh();
        };
        node.addEventListener('pointermove', move);
        node.addEventListener('pointerup', stop);
        node.addEventListener('pointercancel', stop);
    }

    function moveWithKeyboard(event) {
        const step = { ArrowLeft: [-0.5, 0], ArrowRight: [0.5, 0], ArrowUp: [0, -0.5], ArrowDown: [0, 0.5] }[event.key];
        const element = elements()[selected];
        if (step && element) update({ xMm: element.xMm + step[0], yMm: element.yMm + step[1] }, 'keys');
        else if (event.key === 'Delete' || event.key === 'Backspace') remove();
        else return;
        event.preventDefault();
    }

    // ---------- Prévia ----------

    function refresh() {
        if (!isActive()) return;
        syncPanel();
        clearTimeout(timer);
        timer = setTimeout(async () => {
            const request = ++latest;
            try {
                const page = await api('POST', '/preview/livre', { labelType: format(), quantity: 1, elements: elements() });
                // Resposta antiga, ou que chegou no meio do arraste, não troca o que o usuário está vendo.
                if (request === latest && !dragging && isActive()) draw(page);
            } catch (error) {
                if (request === latest) showWarning(`Prévia indisponível: ${error.message}`);
            }
        }, 60);
    }

    for (const field of fields) {
        const name = field.dataset.field;
        field.addEventListener('input', () => {
            if (field.type === 'number' && field.value === '') return;
            update({ [name]: field.type === 'checkbox' ? field.checked : field.value }, `${selected}:${name}`);
        });
        // Ao sair do campo, mostra o valor que realmente ficou valendo.
        field.addEventListener('blur', syncPanel);
    }
    document.querySelectorAll('[data-add]').forEach(button =>
        button.addEventListener('click', () => add(button.dataset.add, button.dataset.text)));
    byId('freeDelete').addEventListener('click', remove);
    byId('freeCenter').addEventListener('click', () => { if (elements()[selected]) update(centerElement(elements()[selected], format())); });
    byId('freeDuplicate').addEventListener('click', () => {
        const element = elements()[selected];
        if (!element) return;
        if (elements().length >= MAX_ELEMENTS) return showWarning(`A etiqueta aceita no máximo ${MAX_ELEMENTS} elementos.`);
        remember();
        elements().push(clampElement({ ...element, xMm: element.xMm + 2, yMm: element.yMm + 2 }, format()));
        selected = elements().length - 1;
        changed();
    });
    byId('freeUndo').addEventListener('click', () => {
        const previous = undo.pop();
        if (!previous) return;
        lastChange = { key: null, at: 0 };
        labelType.value = previous.format;
        designs[previous.format] = JSON.parse(previous.design);
        selected = Math.max(0, Math.min(selected, elements().length - 1));
        labelType.dispatchEvent(new Event('change'));
        save();
    });
    byId('freeClear').addEventListener('click', () => {
        if (!elements().length) return;
        remember();
        designs[format()] = [];
        selected = 0;
        changed();
    });
    title.addEventListener('input', save);
    labelType.addEventListener('change', () => { if (isActive()) { selected = 0; refresh(); } });
    // {hoje} e {hora} continuam certos quando a tela fica aberta.
    window.addEventListener('focus', refresh);
    for (const key of Object.keys(designs)) {
        if (FORMATS[key]) designs[key] = readDesign(designs[key], key);
        else delete designs[key];
    }

    return {
        refresh,
        error: () => findDesignError(elements()),
        payload: () => ({ title: title.value.trim(), labelType: format(), elements: elements() }),
        /** Volta um desenho do histórico para o editor. O formato já foi escolhido na tela. */
        load(request) {
            remember();
            title.value = request.title || '';
            designs[format()] = readDesign(request.elements, format());
            selected = 0;
            changed();
        },
    };
}
