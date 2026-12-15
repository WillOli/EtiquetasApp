const FIELD_IDS = [
    'labelText', 'labelSetor', 'labelFabDate', 'labelValDate',
    'productName', 'validityFabDate', 'validityOpenDate', 'validityExpirationDate',
    'immediateProductName', 'immediateFabDate', 'immediateValDate',
    'prod-product-name', 'prod-data-prep', 'prod-data-val', 'prod-hora-prep', 'prod-hora-desc'
];

const STORAGE_KEY = 'etiquetas-preview-style-v2';
const LEGACY_STORAGE_KEY = 'etiquetas-preview-style-v1';
const DEFAULT_STYLE = { fontScale: 100, alignment: 'center', firstLabelAlignment: 'center', secondLabelAlignment: 'center', offsetXmm: 0, offsetYmm: 0, firstLabelOffsetXmm: 0, firstLabelOffsetYmm: 0, secondLabelOffsetXmm: 0, secondLabelOffsetYmm: 0, spacing: 'normal', fontFamily: '0', border: 'none' };

function styleKey(mode, labelType) {
    return `${mode}:${labelType}`;
}

function safeReadStyle(mode, labelType) {
    try {
        const savedStyles = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}');
        const legacy = JSON.parse(localStorage.getItem(LEGACY_STORAGE_KEY) || '{}');
        const saved = savedStyles[styleKey(mode, labelType)] || legacy;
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

function stickerDots(mode, labelType) {
    if (labelType === 'DOUBLE_25X25') return { width: 200, height: 200 };
    if (labelType === 'STANDARD') return { width: 320, height: 200 };
    if (labelType === 'SINGLE_30X50') return { width: 400, height: 240 };
    if (labelType === 'SINGLE_25X50') return { width: 400, height: 200 };
    if (mode === 'PRODUCTION') return { width: 640, height: 240 };
    return { width: 640, height: 200 };
}

function labelBand(height, count) {
    const inner = Math.max(count, height - 14);
    return Math.max(1, Math.floor(inner / Math.max(1, count)));
}

function labelRows(height, count) {
    const band = labelBand(height, count);
    const inner = Math.max(count, height - 14);
    const origin = 8 + Math.floor((inner - band * count) / 2);
    return Array.from({ length: count }, (_, index) => origin + index * band);
}

function charsPerLine(printedFont, width) {
    return Math.max(1, Math.floor(width * 0.90 / (printedFont * 0.64)));
}

function textLineCount(text, printedFont, width) {
    const value = text || '';
    if (!value || printedFont <= 0) return 1;
    return Math.max(1, Math.ceil(value.length / charsPerLine(printedFont, width)));
}

/** Mesma conta de LabelGrid.java: uma linha quando a fonte continua legível. */
function placeText(text, width, band) {
    const room = Math.max(8, band - 4);
    const maxEmit = Math.max(8, Math.min(22, room));
    let oneLine = 0;
    for (let font = maxEmit; font >= 8; font -= 1) {
        if (font > room) continue;
        if (textLineCount(text, font, width) === 1) {
            oneLine = font;
            break;
        }
    }
    if (oneLine >= 10) return { font: oneLine, lines: 1 };
    for (let font = maxEmit; font >= 8; font -= 1) {
        if (font > room) continue;
        const lines = textLineCount(text, font, width);
        if (lines >= 1 && lines * font <= room) return { font, lines };
    }
    const font = 8;
    const lines = Math.max(1, Math.min(textLineCount(text, font, width), Math.max(1, Math.floor(room / font))));
    return { font, lines };
}

function formatDate(value) {
    if (!value) return 'DD/MM/AAAA';
    const parts = value.split('-');
    return parts.length === 3 ? `${parts[2]}/${parts[1]}/${parts[0]}` : value;
}

function formatTime(value) {
    if (!value) return '--h --min';
    const [hours, minutes] = value.split(':');
    return `${hours}h ${minutes}min`;
}

function currentValue(id, fallback) {
    const value = document.getElementById(id)?.value?.trim();
    return value || fallback;
}

function getPreviewLayout(mode, labelType) {
    const narrow = labelType === 'DOUBLE_25X25';
    if (mode === 'VALIDITY') {
        const product = currentValue('productName', 'Seu produto');
        const fab = formatDate(document.getElementById('validityFabDate')?.value);
        const open = formatDate(document.getElementById('validityOpenDate')?.value);
        const exp = formatDate(document.getElementById('validityExpirationDate')?.value);
        if (narrow) {
            return { name: 'Etiqueta de Validade', emphasis: false, lines: [product, `Fab.: ${fab}`, `Abert.: ${open}`, `Val.: ${exp}`] };
        }
        if (labelType === 'STANDARD') {
            return { name: 'Etiqueta de Validade', emphasis: false, lines: [`Produto: ${product}`, `Fab.: ${fab}`, `Abert.: ${open}`, `Val.: ${exp}`] };
        }
        if (labelType === 'SIXTY_TWO_MM') {
            return {
                name: 'Etiqueta de Validade',
                emphasis: true,
                lines: ['ETIQUETA DE VALIDADE', `Produto: ${product}`, `Fabricacao: ${fab}`, `Data Abertura: ${open}`, `Validade (aberto): ${exp}`],
            };
        }
        return {
            name: 'Etiqueta de Validade',
            emphasis: true,
            lines: ['ETIQUETA DE VALIDADE', `Produto: ${product}`, `Fabricação: ${fab}`, `Abertura: ${open}`, `Validade: ${exp}`],
        };
    }

    if (mode === 'IMMEDIATE_CONSUMPTION') {
        const product = currentValue('immediateProductName', 'Seu produto');
        const fab = formatDate(document.getElementById('immediateFabDate')?.value);
        const exp = formatDate(document.getElementById('immediateValDate')?.value);
        const fabrication = narrow ? `Fab.: ${fab}` : labelType === 'SIXTY_TWO_MM' ? `Data de Fabricação: ${fab}` : `Fabricação: ${fab}`;
        const validity = narrow ? `Val.: ${exp}` : `Validade: ${exp}`;
        return { name: 'Consumo Imediato', emphasis: true, lines: ['CONSUMO IMEDIATO', `Produto: ${product}`, fabrication, validity] };
    }

    if (mode === 'PRODUCTION') {
        const product = currentValue('prod-product-name', 'Seu produto');
        const prep = formatDate(document.getElementById('prod-data-prep')?.value);
        const val = formatDate(document.getElementById('prod-data-val')?.value);
        const hora = formatTime(document.getElementById('prod-hora-prep')?.value);
        const desc = formatTime(document.getElementById('prod-hora-desc')?.value);
        if (narrow) {
            return {
                name: 'Etiqueta de Produção',
                emphasis: true,
                lines: ['ETIQUETA DE PRODUÇÃO', `Produto: ${product}`, `Prep.: ${prep}`, `Val.: ${val}`, `H. Prep.: ${hora}`, `Desc.: ${desc}`],
            };
        }
        return {
            name: 'Etiqueta de Produção',
            emphasis: true,
            lines: [
                labelType === 'SIXTY_TWO_MM' ? 'ETIQUETA DE PRODUCAO' : 'ETIQUETA DE PRODUÇÃO',
                `Produto: ${product}`, `Data Prep: ${prep}`, `Validade: ${val}`, `Hora Prep: ${hora}`, `Descarte: ${desc}`,
            ],
        };
    }

    const product = currentValue('labelText', 'Seu produto').toLocaleUpperCase('pt-BR');
    const setor = currentValue('labelSetor', 'CONFEITARIA').toLocaleUpperCase('pt-BR');
    return {
        name: 'Etiqueta Simples',
        emphasis: false,
        lines: [product, `SETOR: ${setor}`, `FAB.: ${formatDate(document.getElementById('labelFabDate')?.value)}`, `VAL.: ${formatDate(document.getElementById('labelValDate')?.value)}`, 'REG.: 00001'],
    };
}

function getPositionCount(mode, labelType) {
    return ['STANDARD', 'DOUBLE_25X25'].includes(labelType) ? 2 : 1;
}

function getLabelDimensions(mode, labelType) {
    if (labelType === 'DOUBLE_25X25') return { width: 25, height: 25 };
    if (labelType === 'STANDARD') return { width: 40, height: 25 };
    if (labelType === 'SINGLE_30X50') return { width: 50, height: 30 };
    if (labelType === 'SIXTY_TWO_MM' && mode !== 'PRODUCTION') return { width: 80, height: 25 };
    if (labelType === 'SINGLE_25X50') return { width: 50, height: 25 };
    if (mode === 'PRODUCTION') return { width: 80, height: 30 };
    if (mode === 'SIMPLE') return { width: 103, height: 30 };
    return { width: 80, height: 25 };
}

function getFormatLabel(mode, labelType) {
    if (labelType === 'SIXTY_TWO_MM' && mode !== 'PRODUCTION') return 'Etiqueta simples contínua · 80 × 25 mm';
    if (labelType === 'SINGLE_25X50') return 'Etiqueta simples horizontal · 50 × 25 mm';
    if (labelType === 'DOUBLE_25X25') return 'Etiqueta dupla · 2 × 25 × 25 mm';
    if (labelType === 'SINGLE_30X50') return 'Etiqueta retangular horizontal · 50 × 30 mm';
    if (mode === 'PRODUCTION') return 'Etiqueta contínua · 80 × 30 mm';
    if (labelType === 'STANDARD') return 'Etiqueta dupla · 2 × 40 × 25 mm';
    if (mode === 'SIMPLE') return 'Etiqueta simples contínua · 80 × 25 mm';
    if (mode === 'VALIDITY' || mode === 'IMMEDIATE_CONSUMPTION') return 'Etiqueta contínua · 80 × 25 mm';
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
        const isDoubleLabel = ['STANDARD', 'DOUBLE_25X25'].includes(labelTypeSelect?.value);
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
        const isDoubleLabel = ['STANDARD', 'DOUBLE_25X25'].includes(labelType);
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
        const layout = getPreviewLayout(mode, labelType);
        modeName.textContent = layout.name;
        labelTypeName.textContent = getFormatLabel(mode, labelType);
        previewLabels.replaceChildren();
        const count = getPositionCount(mode, labelType);
        const dimensions = getLabelDimensions(mode, labelType);
        previewLabels.dataset.count = String(count);
        previewLabels.dataset.format = count === 2 ? 'double' : 'continuous';
        previewLabels.dataset.type = labelType;
        preview.dataset.format = previewLabels.dataset.format;
        preview.dataset.mode = mode;
        preview.dataset.labelType = labelType;
        preview.dataset.orientation = 'landscape';
        preview.style.aspectRatio = labelType === 'SIXTY_TWO_MM' && mode !== 'PRODUCTION' ? '16 / 5'
            : labelType === 'SINGLE_25X50' ? '2 / 1'
            : labelType === 'DOUBLE_25X25' ? '2.1 / 1'
            : labelType === 'SINGLE_30X50' ? '5 / 3'
            : mode === 'PRODUCTION' ? '8 / 3'
            : labelType === 'STANDARD'
            ? '3.3 / 1'
                    : mode === 'VALIDITY' || mode === 'IMMEDIATE_CONSUMPTION' ? '3.2 / 1'
                    : mode === 'SIMPLE' ? '103 / 30' : '3.3 / 1';

        for (let index = 0; index < count; index += 1) {
            const card = document.createElement('article');
            card.className = 'label-preview';
            card.dataset.position = String(index + 1);
            if (mode === 'SIMPLE' && labelType === 'SIXTY_TWO_MM') card.dataset.layout = 'simple-80x25';
            if (mode === 'VALIDITY' && labelType === 'SIXTY_TWO_MM') card.dataset.layout = 'validity-80x25';
            if (mode === 'IMMEDIATE_CONSUMPTION' && labelType === 'SIXTY_TWO_MM') card.dataset.layout = 'immediate-80x25';
            if (mode === 'PRODUCTION' && labelType === 'SIXTY_TWO_MM') card.dataset.layout = 'production-80x30';
            if (labelType === 'DOUBLE_25X25') card.dataset.layout = `double-25x25-${mode.toLowerCase()}`;
            const cardAlignment = isValidityDoubleLabel
                ? (index === 0 ? style.firstLabelAlignment : style.secondLabelAlignment)
                : style.alignment;
            card.dataset.alignment = cardAlignment;
            card.dataset.spacing = style.spacing;
            card.style.setProperty('--preview-font-scale', String(style.fontScale / 100));
            card.style.overflow = 'hidden';

            const position = document.createElement('span');
            position.className = 'label-preview-position';
            position.textContent = count > 1 ? `Posição ${index + 1}` : 'Etiqueta';
            card.appendChild(position);

            const content = document.createElement('div');
            content.className = 'label-preview-content';
            const edgeSafeDouble = labelType === 'DOUBLE_25X25';
            const cardOffsetX = edgeSafeDouble
                ? Math.max(-3, Math.min(3, style[individualOffsets[index < 1 ? 0 : 2]]))
                : style.offsetXmm;
            const cardOffsetY = edgeSafeDouble ? style[individualOffsets[index < 1 ? 1 : 3]] : style.offsetYmm;
            const sticker = stickerDots(mode, labelType);
            const fields = document.createElement('div');
            fields.className = 'label-preview-fields';
            const band = labelBand(sticker.height, layout.lines.length);
            const grid = labelRows(sticker.height, layout.lines.length);
            const spacingFactor = style.spacing === 'compact' ? 0.8 : style.spacing === 'relaxed' ? 1.05 : 1;
            const offsetYDots = cardOffsetY * 8;
            const contentWidth = sticker.width - 48;
            layout.lines.forEach((line, rowIndex) => {
                const row = document.createElement('div');
                row.className = 'label-preview-row';
                if (layout.emphasis && rowIndex === 0) row.classList.add('label-preview-heading');
                const valueNode = document.createElement('span');
                valueNode.className = 'label-preview-value';
                valueNode.textContent = line;
                row.appendChild(valueNode);
                const plan = placeText(line, contentWidth, band);
                const displayFont = Math.max(8, Math.round(plan.font * style.fontScale / 100));
                const nextY = rowIndex + 1 < grid.length
                    ? Math.round(grid[rowIndex + 1] * spacingFactor) + offsetYDots
                    : sticker.height;
                let y = Math.round(grid[rowIndex] * spacingFactor) + offsetYDots;
                const gap = Math.max(8, nextY - y);
                const fitted = Math.max(8, Math.min(displayFont, Math.floor((gap - 4) / Math.max(1, plan.lines))));
                const block = fitted * plan.lines;
                y = Math.max(0, Math.min(y, Math.max(0, sticker.height - block)));
                row.style.position = 'absolute';
                row.style.left = '0';
                row.style.width = '100%';
                row.style.top = `${y / sticker.height * 100}%`;
                row.style.height = `${block / sticker.height * 100}%`;
                row.style.whiteSpace = plan.lines > 1 ? 'normal' : 'nowrap';
                row.style.overflow = 'hidden';
                row.style.lineHeight = '1';
                row.style.flexWrap = 'nowrap';
                row.style.alignItems = 'flex-start';
                row.style.textAlign = cardAlignment;
                row.style.justifyContent = cardAlignment === 'right' ? 'flex-end'
                    : cardAlignment === 'left' ? 'flex-start' : 'center';
                row.dataset.fontDots = String(fitted);
                fields.appendChild(row);
            });
            const shiftX = edgeSafeDouble
                ? Math.max(-24, Math.min(24, Math.round(cardOffsetX * 8)))
                : sticker.width === 400 ? 0 : Math.round(style.offsetXmm * 8);
            content.style.position = 'absolute';
            content.style.top = '0';
            content.style.height = '100%';
            content.style.right = 'auto';
            content.style.left = `${(24 + shiftX) / sticker.width * 100}%`;
            const widthShift = sticker.width === 400 || edgeSafeDouble ? 0 : shiftX;
            content.style.width = `${Math.max(1, sticker.width - 48 - widthShift) / sticker.width * 100}%`;
            content.style.transform = sticker.width === 400
                ? `translate(${style.offsetXmm / dimensions.width * 100}%, 0)`
                : 'none';
            fields.style.position = 'relative';
            fields.style.height = '100%';
            content.appendChild(fields);
            card.appendChild(content);
            previewLabels.appendChild(card);
            card.querySelectorAll('.label-preview-row').forEach(row => {
                row.style.fontSize = `${content.clientHeight * Number(row.dataset.fontDots) / sticker.height}px`;
            });
        }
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
    FIELD_IDS.forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener('input', render);
        field?.addEventListener('change', render);
    });
    labelTypeSelect?.addEventListener('change', render);

    activeStyleKey = styleKey(getMode(), labelTypeSelect?.value || 'SIXTY_TWO_MM');
    syncControls();
    saveStyle();
    return render;
}
