import { DOUBLE_LABELS, MODES } from '../modes.js';

const STORAGE_KEY = 'etiquetas-preview-style-v2';
const LEGACY_STORAGE_KEY = 'etiquetas-preview-style-v1';
const DEFAULT_STYLE = { fontScale: 100, alignment: 'center', firstLabelAlignment: 'center', secondLabelAlignment: 'center', offsetXmm: 0, offsetYmm: 0, firstLabelOffsetXmm: 0, firstLabelOffsetYmm: 0, secondLabelOffsetXmm: 0, secondLabelOffsetYmm: 0, spacing: 'normal', fontFamily: '0', border: 'none' };

function styleKey(mode, labelType) {
    // O desenho da contínua mudou em 22/12/2026: os ajustes novos ficam separados dos antigos.
    return labelType === 'SIXTY_TWO_MM' ? `${mode}:${labelType}:2` : `${mode}:${labelType}`;
}

/** Tamanho e deslocamento antigos da contínua compensavam o desenho anterior; o resto da escolha continua valendo. */
function previousStyle(savedStyles, mode, labelType) {
    const previous = labelType === 'SIXTY_TWO_MM' && savedStyles[`${mode}:${labelType}`];
    return previous ? { ...previous, fontScale: 100, offsetXmm: 0, offsetYmm: 0 } : null;
}

function safeReadStyle(mode, labelType) {
    try {
        const savedStyles = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}');
        const legacy = JSON.parse(localStorage.getItem(LEGACY_STORAGE_KEY) || '{}');
        const saved = savedStyles[styleKey(mode, labelType)] || previousStyle(savedStyles, mode, labelType) || legacy;
        const savedAlignment = ['left', 'center', 'right'].includes(saved.alignment) ? saved.alignment : DEFAULT_STYLE.alignment;
        return {
            fontScale: Number.isFinite(Number(saved.fontScale)) ? Math.min(125, Math.max(80, Number(saved.fontScale))) : DEFAULT_STYLE.fontScale,
            alignment: savedAlignment,
            firstLabelAlignment: ['left', 'center', 'right'].includes(saved.firstLabelAlignment) ? saved.firstLabelAlignment : savedAlignment,
            secondLabelAlignment: ['left', 'center', 'right'].includes(saved.secondLabelAlignment) ? saved.secondLabelAlignment : savedAlignment,
            offsetXmm: Number.isFinite(Number(saved.offsetXmm)) ? Math.min(10, Math.max(-10, Number(saved.offsetXmm))) : DEFAULT_STYLE.offsetXmm,
            offsetYmm: Number.isFinite(Number(saved.offsetYmm)) ? Math.min(10, Math.max(-10, Number(saved.offsetYmm))) : DEFAULT_STYLE.offsetYmm,
            firstLabelOffsetXmm: Number.isFinite(Number(saved.firstLabelOffsetXmm)) ? Math.min(6, Math.max(-6, Number(saved.firstLabelOffsetXmm))) : (Number(saved.offsetXmm) || 0),
            firstLabelOffsetYmm: Number.isFinite(Number(saved.firstLabelOffsetYmm)) ? Math.min(3, Math.max(-3, Number(saved.firstLabelOffsetYmm))) : (Number(saved.offsetYmm) || 0),
            secondLabelOffsetXmm: Number.isFinite(Number(saved.secondLabelOffsetXmm)) ? Math.min(6, Math.max(-6, Number(saved.secondLabelOffsetXmm))) : (Number(saved.offsetXmm) || 0),
            secondLabelOffsetYmm: Number.isFinite(Number(saved.secondLabelOffsetYmm)) ? Math.min(3, Math.max(-3, Number(saved.secondLabelOffsetYmm))) : (Number(saved.offsetYmm) || 0),
            spacing: ['compact', 'normal', 'relaxed'].includes(saved.spacing) ? saved.spacing : DEFAULT_STYLE.spacing,
            fontFamily: ['0', 'A', 'D'].includes(saved.fontFamily) ? saved.fontFamily : DEFAULT_STYLE.fontFamily,
            border: ['solid', 'none'].includes(saved.border) ? saved.border : DEFAULT_STYLE.border,
        };
    } catch {
        return { ...DEFAULT_STYLE };
    }
}

const PREVIEW_PATH = {
    SIMPLE: 'simples',
    VALIDITY: 'validade',
    IMMEDIATE_CONSUMPTION: 'consumo-imediato',
    PRODUCTION: 'producao',
};

/** Abaixo de 10 pontos (1,25 mm) o texto da Zebra de 203 dpi fica difícil de ler. */
const MIN_READABLE_DOTS = 10;
const DOTS_PER_MM = 8;

const DATE_PLACEHOLDER = 'DD/MM/AAAA';
const TIME_PLACEHOLDER = '--:--';

function currentValue(id, fallback) {
    const value = document.getElementById(id)?.value?.trim();
    return value || fallback;
}

/**
 * Mesmo pedido da impressão, com textos de exemplo nos campos ainda vazios.
 * O backend posiciona tudo com o renderizador da impressora (POST /preview/{modo}).
 */
function previewPayload(mode, labelType, style) {
    const base = { labelType, quantity: 1, style };
    if (mode === 'VALIDITY') {
        return {
            ...base,
            productName: currentValue('productName', 'Seu produto'),
            dataFabricacao: currentValue('validityFabDate', DATE_PLACEHOLDER),
            dataAbertura: currentValue('validityOpenDate', DATE_PLACEHOLDER),
            dataValidade: currentValue('validityExpirationDate', DATE_PLACEHOLDER),
        };
    }
    if (mode === 'IMMEDIATE_CONSUMPTION') {
        return {
            ...base,
            productName: currentValue('immediateProductName', 'Seu produto'),
            dataFabricacao: currentValue('immediateFabDate', DATE_PLACEHOLDER),
            validade: currentValue('immediateValDate', DATE_PLACEHOLDER),
        };
    }
    if (mode === 'PRODUCTION') {
        return {
            ...base,
            productName: currentValue('prod-product-name', 'Seu produto'),
            dataPreparacao: currentValue('prod-data-prep', DATE_PLACEHOLDER),
            dataValidade: currentValue('prod-data-val', DATE_PLACEHOLDER),
            horarioPreparo: currentValue('prod-hora-prep', TIME_PLACEHOLDER),
            horarioDescarte: currentValue('prod-hora-desc', TIME_PLACEHOLDER),
        };
    }
    return {
        ...base,
        text: currentValue('labelText', 'Seu produto'),
        setor: currentValue('labelSetor', 'CONFEITARIA'),
        dataFabricacao: currentValue('labelFabDate', DATE_PLACEHOLDER),
        dataValidade: currentValue('labelValDate', DATE_PLACEHOLDER),
    };
}

const percent = (part, whole) => `${part / whole * 100}%`;

/** Desenha a página calculada pelo backend: cada campo no ^FO/^A/^FB que vai para a Zebra. */
function drawPage(page, mode, previewLabels, cardAlignment) {
    previewLabels.replaceChildren();
    const count = page.stickers.length;
    previewLabels.dataset.count = String(count);
    previewLabels.dataset.format = count > 1 ? 'double' : 'continuous';
    previewLabels.style.gap = count > 1
        ? percent(page.stickers[1].x - page.stickers[0].width, page.width)
        : '0';

    page.stickers.forEach((sticker, index) => {
        const card = document.createElement('article');
        card.className = 'label-preview';
        card.dataset.position = String(index + 1);
        card.dataset.layout = `${count > 1 ? 'double' : 'single'}-${mode.toLowerCase()}`;
        card.dataset.alignment = cardAlignment(index);
        card.style.flex = count > 1 ? `0 0 ${percent(sticker.width, page.width)}` : '1';
        card.style.overflow = 'hidden';

        const position = document.createElement('span');
        position.className = 'label-preview-position';
        position.textContent = count > 1 ? `Posição ${index + 1}` : 'Etiqueta';
        card.appendChild(position);

        const content = document.createElement('div');
        content.className = 'label-preview-content';
        Object.assign(content.style, {
            position: 'absolute',
            inset: '0',
        });
        const fields = document.createElement('div');
        fields.className = 'label-preview-fields';
        fields.style.position = 'relative';
        fields.style.height = '100%';

        page.fields.filter(field => field.sticker === index).forEach(field => {
            const row = document.createElement('div');
            row.className = 'label-preview-row';
            const value = document.createElement('span');
            value.className = 'label-preview-value';
            value.textContent = field.text;
            row.appendChild(value);
            // A fonte da Zebra é condensada: sem isto a prévia mostraria cortado um texto que cabe.
            if (page.stickers[0].width > 25 * DOTS_PER_MM && page.fontFamily === '0') {
                Object.assign(value.style, {
                    flex: '0 0 125%',
                    transform: 'scaleX(0.8)',
                    transformOrigin: field.alignment,
                });
            }
            Object.assign(row.style, {
                position: 'absolute',
                left: percent(field.x - sticker.x, sticker.width),
                top: percent(field.y, sticker.height),
                width: percent(field.width, sticker.width),
                height: percent(field.font * field.lines, sticker.height),
                whiteSpace: field.lines > 1 ? 'normal' : 'nowrap',
                overflow: 'hidden',
                lineHeight: '1',
                flexWrap: 'nowrap',
                alignItems: 'flex-start',
                textAlign: field.alignment,
                justifyContent: field.alignment === 'right' ? 'flex-end' : field.alignment === 'left' ? 'flex-start' : 'center',
            });
            row.dataset.fontDots = String(field.font);
            fields.appendChild(row);
        });
        content.appendChild(fields);
        card.appendChild(content);
        previewLabels.appendChild(card);
        // A fonte em pixels só é conhecida depois que o cartão entra na página.
        card.querySelectorAll('.label-preview-row').forEach(row => {
            row.style.fontSize = `${content.clientHeight * Number(row.dataset.fontDots) / sticker.height}px`;
        });
    });
}

/** Avisa quando o nome do produto só cabe com letra pequena demais. */
function updateReadabilityWarning(page, product) {
    const warning = document.getElementById('previewWarning');
    const name = product.replace(/\s+/g, ' ').toUpperCase();
    const field = page.fields.find(({ text }) => text.toUpperCase().includes(name));
    warning.hidden = !field || field.font >= MIN_READABLE_DOTS;
    if (!warning.hidden) {
        const millimeters = (field.font / DOTS_PER_MM).toLocaleString('pt-BR', { maximumFractionDigits: 1 });
        warning.textContent = `Nome difícil de ler: a letra sairá com cerca de ${millimeters} mm. Abrevie o nome ou use uma etiqueta maior.`;
    }
}

function showPreviewMessage(previewLabels, message) {
    const note = document.createElement('p');
    note.className = 'preview-error';
    note.textContent = message;
    previewLabels.replaceChildren(note);
}

function getFormatLabel(mode, labelType) {
    if (labelType === 'STANDARD') return 'Etiqueta dupla · 2 × 40 × 25 mm';
    if (labelType === 'SIXTY_TWO_MM') return 'Etiqueta simples contínua · 80 × 25 mm';
    if (labelType === 'SINGLE_25X50') return 'Etiqueta simples horizontal · 50 × 25 mm';
    if (labelType === 'DOUBLE_25X25') return 'Etiqueta dupla · 2 × 25 × 25 mm';
    if (labelType === 'SINGLE_30X50') return 'Etiqueta retangular horizontal · 50 × 30 mm';
    return 'Etiqueta contínua';
}

export function getLabelPrintStyle(mode = 'SIMPLE') {
    const labelType = document.getElementById('labelType')?.value || 'SIXTY_TWO_MM';
    return safeReadStyle(mode, labelType);
}

export function initLabelPreview(getMode) {
    const preview = document.getElementById('previewPage');
    const previewLabels = document.getElementById('previewLabels');
    const fontScale = document.getElementById('previewFontScale');
    const alignment = document.getElementById('previewAlignment');
    const alignmentLabel = document.getElementById('previewAlignmentLabel');
    const firstLabelAlignment = document.getElementById('previewFirstLabelAlignment');
    const secondLabelAlignment = document.getElementById('previewSecondLabelAlignment');
    const firstLabelAlignmentLabel = document.getElementById('previewFirstLabelAlignmentLabel');
    const secondLabelAlignmentLabel = document.getElementById('previewSecondLabelAlignmentLabel');
    const offsetX = document.getElementById('previewOffsetX');
    const offsetY = document.getElementById('previewOffsetY');
    const doublePositionControls = document.getElementById('doublePositionControls');
    const applyDoubleAlignment = document.getElementById('applyDoubleAlignment');
    const individualOffsets = ['firstLabelOffsetXmm', 'firstLabelOffsetYmm', 'secondLabelOffsetXmm', 'secondLabelOffsetYmm'];
    const individualIds = ['previewFirstOffsetX', 'previewFirstOffsetY', 'previewSecondOffsetX', 'previewSecondOffsetY'];
    const individualControls = individualIds.map(id => document.getElementById(id));
    const individualValues = individualIds.map(id => document.getElementById(`${id}Value`));
    const offsetXLabel = document.getElementById('previewOffsetXLabel');
    const offsetYLabel = document.getElementById('previewOffsetYLabel');
    const spacing = document.getElementById('previewSpacing');
    const fontFamily = document.getElementById('previewFontFamily');
    const border = document.getElementById('previewBorder');
    const reset = document.getElementById('resetPreviewStyle');
    const modeName = document.getElementById('previewModeName');
    const labelTypeName = document.getElementById('previewLabelType');
    const fontScaleValue = document.getElementById('previewFontScaleValue');
    const offsetXValue = document.getElementById('previewOffsetXValue');
    const offsetYValue = document.getElementById('previewOffsetYValue');
    const labelTypeSelect = document.getElementById('labelType');
    if (!preview || !previewLabels || !fontScale || !alignment || !offsetX || !offsetY || !spacing || !fontFamily || !border) return () => {};

    let style = safeReadStyle(getMode(), labelTypeSelect?.value || 'SIXTY_TWO_MM');
    let activeStyleKey = '';

    const syncControls = () => {
        fontScale.value = String(style.fontScale);
        alignment.value = style.alignment;
        if (firstLabelAlignment) firstLabelAlignment.value = style.firstLabelAlignment;
        if (secondLabelAlignment) secondLabelAlignment.value = style.secondLabelAlignment;
        offsetX.value = String(style.offsetXmm);
        offsetY.value = String(style.offsetYmm);
        individualControls.forEach((control, index) => { if (control) control.value = String(style[individualOffsets[index]]); });
        spacing.value = style.spacing;
        fontFamily.value = style.fontFamily;
        border.value = style.border;
    };

    const saveStyle = () => {
        style = {
            fontScale: Number(fontScale.value),
            alignment: alignment.value,
            firstLabelAlignment: firstLabelAlignment?.value || style.firstLabelAlignment,
            secondLabelAlignment: secondLabelAlignment?.value || style.secondLabelAlignment,
            offsetXmm: Number(offsetX.value),
            offsetYmm: Number(offsetY.value),
            ...Object.fromEntries(individualOffsets.map((key, index) => [key, Number(individualControls[index]?.value ?? 0)])),
            spacing: spacing.value,
            fontFamily: fontFamily.value,
            border: border.value,
        };
        try {
            const savedStyles = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}');
            savedStyles[activeStyleKey] = style;
            localStorage.setItem(STORAGE_KEY, JSON.stringify(savedStyles));
        } catch { /* Prévia continua disponível sem armazenamento. */ }
        preview.style.setProperty('--preview-font-scale', String(style.fontScale / 100));
        preview.dataset.alignment = style.alignment;
        preview.dataset.spacing = style.spacing;
        preview.dataset.fontFamily = style.fontFamily;
        preview.dataset.border = style.border;
        preview.dataset.offsetX = String(style.offsetXmm);
        preview.dataset.offsetY = String(style.offsetYmm);
        fontScaleValue.textContent = `${style.fontScale}%`;
        offsetXValue.textContent = `${style.offsetXmm} mm`;
        offsetYValue.textContent = `${style.offsetYmm} mm`;
        individualValues.forEach((output, index) => { if (output) output.textContent = `${style[individualOffsets[index]]} mm`; });
        render();
    };

    const applyAlignmentToBothDoubleLabels = () => {
        const isDoubleLabel = DOUBLE_LABELS.includes(labelTypeSelect?.value);
        if (!isDoubleLabel) {
            saveStyle();
            return;
        }
        if (firstLabelAlignment) firstLabelAlignment.value = alignment.value;
        if (secondLabelAlignment) secondLabelAlignment.value = alignment.value;
        // Cada escolha comum começa com as duas etiquetas na mesma referência física.
        // Depois disso, os ajustes de posição voltam a ser independentes.
        if (labelTypeSelect.value === 'DOUBLE_25X25') {
            individualControls.forEach(control => { if (control) control.value = '0'; });
        } else {
            offsetX.value = '0';
            offsetY.value = '0';
        }
        saveStyle();
    };

    const render = () => {
        const mode = getMode();
        if (!MODES[mode]) return; // A etiqueta livre tem o próprio editor.
        const labelType = labelTypeSelect?.value || 'SIXTY_TWO_MM';
        const nextStyleKey = styleKey(mode, labelType);
        if (nextStyleKey !== activeStyleKey) {
            activeStyleKey = nextStyleKey;
            style = safeReadStyle(mode, labelType);
            syncControls();
            preview.style.setProperty('--preview-font-scale', String(style.fontScale / 100));
            preview.dataset.alignment = style.alignment;
            preview.dataset.spacing = style.spacing;
            preview.dataset.fontFamily = style.fontFamily;
            preview.dataset.border = style.border;
            preview.dataset.offsetX = String(style.offsetXmm);
            preview.dataset.offsetY = String(style.offsetYmm);
            fontScaleValue.textContent = `${style.fontScale}%`;
            offsetXValue.textContent = `${style.offsetXmm} mm`;
            offsetYValue.textContent = `${style.offsetYmm} mm`;
            individualValues.forEach((output, index) => { if (output) output.textContent = `${style[individualOffsets[index]]} mm`; });
        }
        const isDouble25 = labelType === 'DOUBLE_25X25';
        const isDoubleLabel = DOUBLE_LABELS.includes(labelType);
        const isValidityDoubleLabel = mode === 'VALIDITY' && isDouble25;
        if (doublePositionControls) doublePositionControls.hidden = !isDouble25;
        if (firstLabelAlignmentLabel) firstLabelAlignmentLabel.hidden = !isValidityDoubleLabel;
        if (firstLabelAlignment) firstLabelAlignment.hidden = !isValidityDoubleLabel;
        if (secondLabelAlignmentLabel) secondLabelAlignmentLabel.hidden = !isValidityDoubleLabel;
        if (secondLabelAlignment) secondLabelAlignment.hidden = !isValidityDoubleLabel;
        const sharedDoubleAlignment = isDoubleLabel;
        if (alignmentLabel) {
            alignmentLabel.hidden = isDouble25 && !sharedDoubleAlignment;
            alignmentLabel.textContent = sharedDoubleAlignment
                ? 'Aplicar alinhamento às duas posições'
                : 'Alinhamento';
        }
        alignment.hidden = isDouble25 && !sharedDoubleAlignment;
        if (applyDoubleAlignment) applyDoubleAlignment.hidden = !isDoubleLabel;
        if (offsetXLabel) offsetXLabel.hidden = isDouble25;
        offsetX.hidden = isDouble25;
        if (offsetYLabel) offsetYLabel.hidden = isDouble25;
        offsetY.hidden = isDouble25;
        modeName.textContent = MODES[mode].name;
        labelTypeName.textContent = getFormatLabel(mode, labelType);
        preview.dataset.mode = mode;
        preview.dataset.labelType = labelType;
        preview.dataset.orientation = 'landscape';
        const cardAlignment = index => (isValidityDoubleLabel
            ? (index === 0 ? style.firstLabelAlignment : style.secondLabelAlignment)
            : style.alignment);
        requestPreview(mode, labelType, cardAlignment);
    };

    let pendingPreview = 0;
    let previewRequest = null;
    const requestPreview = (mode, labelType, cardAlignment) => {
        clearTimeout(pendingPreview);
        pendingPreview = setTimeout(async () => {
            previewRequest?.abort();
            previewRequest = new AbortController();
            const payload = previewPayload(mode, labelType, style);
            try {
                const response = await fetch(`/preview/${PREVIEW_PATH[mode] || PREVIEW_PATH.SIMPLE}`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(payload),
                    signal: previewRequest.signal,
                });
                if (!response.ok) throw new Error(await response.text());
                const page = await response.json();
                preview.style.aspectRatio = `${page.width} / ${page.height}`;
                preview.dataset.format = page.stickers.length > 1 ? 'double' : 'continuous';
                drawPage(page, mode, previewLabels, cardAlignment);
                updateReadabilityWarning(page, payload.text ?? payload.productName);
            } catch (error) {
                if (error.name === 'AbortError') return;
                showPreviewMessage(previewLabels, `Prévia indisponível: ${error.message || 'servidor sem resposta.'}`);
            }
        }, 120);
    };

    [fontScale, firstLabelAlignment, secondLabelAlignment, offsetX, offsetY, ...individualControls, spacing, fontFamily, border].filter(Boolean).forEach(control => {
        control.addEventListener('input', saveStyle);
        control.addEventListener('change', saveStyle);
    });
    alignment.addEventListener('input', applyAlignmentToBothDoubleLabels);
    alignment.addEventListener('change', applyAlignmentToBothDoubleLabels);
    applyDoubleAlignment?.addEventListener('click', applyAlignmentToBothDoubleLabels);
    reset?.addEventListener('click', () => {
        fontScale.value = String(DEFAULT_STYLE.fontScale);
        alignment.value = DEFAULT_STYLE.alignment;
        if (firstLabelAlignment) firstLabelAlignment.value = DEFAULT_STYLE.firstLabelAlignment;
        if (secondLabelAlignment) secondLabelAlignment.value = DEFAULT_STYLE.secondLabelAlignment;
        offsetX.value = String(DEFAULT_STYLE.offsetXmm);
        offsetY.value = String(DEFAULT_STYLE.offsetYmm);
        individualControls.forEach((control, index) => { if (control) control.value = String(DEFAULT_STYLE[individualOffsets[index]]); });
        spacing.value = DEFAULT_STYLE.spacing;
        fontFamily.value = DEFAULT_STYLE.fontFamily;
        border.value = DEFAULT_STYLE.border;
        saveStyle();
    });
    labelTypeSelect?.addEventListener('change', render);

    activeStyleKey = styleKey(getMode(), labelTypeSelect?.value || 'SIXTY_TWO_MM');
    syncControls();
    saveStyle();
    return render;
}
