import assert from 'node:assert/strict';
import { test } from 'node:test';

const { centerElement, clampElement, findDesignError, FORMATS, newElement, readDesign } =
    await import('../../backend/src/main/resources/web/script/freeDesign.js');

test('todo elemento novo nasce dentro da etiqueta, em qualquer formato', () => {
    for (const [format, [width, height]] of Object.entries(FORMATS)) {
        for (const type of ['text', 'hline', 'vline', 'box']) {
            const element = newElement(type, format);
            assert.deepEqual(clampElement(element, format), element);
            const used = type === 'vline' ? element.thickness / 8 : element.widthMm;
            const tall = type === 'text' ? element.sizeMm : type === 'hline' ? element.thickness / 8 : element.heightMm;
            assert.ok(element.xMm >= 0 && element.xMm + used <= width, `${format} ${type}`);
            assert.ok(element.yMm >= 0 && element.yMm + tall <= height, `${format} ${type}`);
        }
    }
});

test('arrastar para fora para na borda', () => {
    const element = { ...newElement('text', 'SINGLE_25X50'), widthMm: 20, sizeMm: 3 };
    const far = clampElement({ ...element, xMm: 500, yMm: 500 }, 'SINGLE_25X50');
    assert.deepEqual([far.xMm, far.yMm], [30, 22]);
    const near = clampElement({ ...element, xMm: -9, yMm: -9 }, 'SINGLE_25X50');
    assert.deepEqual([near.xMm, near.yMm], [0, 0]);
});

test('desenho salvo com dados estranhos não quebra o editor', () => {
    assert.deepEqual(readDesign(null, 'STANDARD'), []);
    const design = readDesign([null, { type: 'script' }, { type: 'text', text: 12, xMm: 'abc', sizeMm: null }], 'STANDARD');
    assert.equal(design.length, 1);
    assert.equal(design[0].text, '12');
    assert.equal(design[0].xMm, 0);
    assert.equal(design[0].sizeMm, 3.5);
});

test('centralizar e conferir antes de imprimir', () => {
    assert.equal(centerElement({ ...newElement('text', 'SIXTY_TWO_MM'), widthMm: 40 }, 'SIXTY_TWO_MM').xMm, 20);
    assert.match(findDesignError([]), /vazia/);
    assert.match(findDesignError([{ type: 'text', text: ' ' }]), /texto vazio/);
    assert.equal(findDesignError([newElement('text', 'STANDARD')]), null);
});

test('elementos novos não nascem um em cima do outro enquanto há espaço', () => {
    const design = [];
    for (let i = 0; i < 4; i++) design.push(newElement('text', 'SIXTY_TWO_MM', `Linha ${i}`, design));
    for (let i = 1; i < design.length; i++) assert.ok(design[i].yMm >= design[i - 1].yMm + design[i - 1].sizeMm);
});
