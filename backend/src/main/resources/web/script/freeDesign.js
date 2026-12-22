/** Regras da etiqueta livre sem depender da tela. Medidas em milímetros. */
export const FORMATS = { SIXTY_TWO_MM: [80, 25], SINGLE_25X50: [50, 25], STANDARD: [40, 25], SINGLE_30X50: [50, 30] };
export const MAX_ELEMENTS = 20;
const DOTS_PER_MM = 8;
const STEP = 0.5;
const THICKNESSES = [2, 4, 8];

const snap = value => Math.round(value / STEP) * STEP;
const between = (value, min, max) => Math.max(min, Math.min(max, value));
const number = (value, fallback) => (value !== '' && value !== null && Number.isFinite(Number(value)) ? Number(value) : fallback);

/** Primeira altura sem outro texto ou linha horizontal; sem espaço, usa o meio da etiqueta. */
function freeRow(existing, size, height) {
    const taken = existing.filter(({ type }) => type === 'text' || type === 'hline')
        .map(item => [item.yMm, item.yMm + (item.type === 'text' ? item.sizeMm : item.thickness / DOTS_PER_MM)]);
    for (let y = 2.5; y + size <= height - 2; y += STEP) {
        if (taken.every(([start, end]) => y >= end + STEP || y + size <= start - STEP)) return y;
    }
    return (height - size) / 2;
}

/** Elemento novo em um espaço livre, pronto para arrastar. */
export function newElement(type, format, text = 'Novo texto', existing = []) {
    const [width, height] = FORMATS[format];
    const base = {
        type, text: '', xMm: 3, yMm: 3, widthMm: width - 6, heightMm: height - 6,
        sizeMm: 3.5, fontFamily: '0', alignment: 'center', bold: false, thickness: 2,
    };
    if (type === 'text') return clampElement({ ...base, text, yMm: freeRow(existing, base.sizeMm, height) }, format);
    if (type === 'hline') return clampElement({ ...base, yMm: freeRow(existing, 0.25, height) }, format);
    if (type === 'vline') return clampElement({ ...base, xMm: width / 2 }, format);
    return clampElement({ ...base, xMm: 1, yMm: 1, widthMm: width - 2, heightMm: height - 2 }, format);
}

/** Mantém o elemento dentro da etiqueta e completa valores ausentes ou inválidos. */
export function clampElement(element, format) {
    const [maxWidth, maxHeight] = FORMATS[format];
    const thickness = THICKNESSES.includes(Number(element.thickness)) ? Number(element.thickness) : 2;
    const line = thickness / DOTS_PER_MM;
    const { type } = element;
    const sizeMm = between(number(element.sizeMm, 3.5), 1.5, 15);
    const widthMm = between(snap(number(element.widthMm, maxWidth)), type === 'text' ? 3 : 1, maxWidth);
    const heightMm = between(snap(number(element.heightMm, maxHeight)), 1, maxHeight);
    const usedWidth = type === 'vline' ? line : widthMm;
    const usedHeight = type === 'text' ? sizeMm : type === 'hline' ? line : heightMm;
    return {
        type, thickness, sizeMm, widthMm, heightMm,
        text: String(element.text ?? '').slice(0, 120),
        xMm: between(snap(number(element.xMm, 0)), 0, maxWidth - usedWidth),
        yMm: between(snap(number(element.yMm, 0)), 0, maxHeight - usedHeight),
        fontFamily: ['0', 'A', 'D'].includes(element.fontFamily) ? element.fontFamily : '0',
        alignment: ['left', 'center', 'right'].includes(element.alignment) ? element.alignment : 'center',
        bold: Boolean(element.bold),
    };
}

/** Desenho vindo do histórico ou do navegador: descarta o que não reconhece. */
export function readDesign(elements, format) {
    if (!Array.isArray(elements)) return [];
    return elements.filter(element => ['text', 'hline', 'vline', 'box'].includes(element?.type))
        .slice(0, MAX_ELEMENTS).map(element => clampElement(element, format));
}

export function centerElement(element, format) {
    const width = element.type === 'vline' ? element.thickness / DOTS_PER_MM : element.widthMm;
    return clampElement({ ...element, xMm: (FORMATS[format][0] - width) / 2 }, format);
}

/** Nome curto para a lista de elementos. */
export function describe(element) {
    if (element.type === 'text') return element.text.trim() || 'Texto vazio';
    return { hline: 'Linha horizontal', vline: 'Linha vertical', box: 'Moldura' }[element.type];
}

/** Primeira mensagem de erro ou null. O servidor repete a conferência com as medidas da impressora. */
export function findDesignError(elements) {
    if (!elements.length) return 'A etiqueta está vazia. Adicione um texto antes de imprimir.';
    if (elements.some(({ type, text }) => type === 'text' && !text.trim())) {
        return 'Há um texto vazio na etiqueta. Preencha ou exclua antes de imprimir.';
    }
    return null;
}
