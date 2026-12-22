// Rode com: node --test tools/frontend-tests/*.test.mjs
process.env.TZ = 'America/Sao_Paulo';
import assert from 'node:assert/strict';
import { test } from 'node:test';

const web = '../../backend/src/main/resources/web/script/';
const { addDays, toBrazilian, todayISO, toISO } = await import(`${web}dates.js`);
const { findError, MODES, valuesFromRequest } = await import(`${web}modes.js`);

test('depois das 21h a data continua sendo a de hoje no Brasil', () => {
    assert.equal(todayISO(new Date('2026-12-22T21:30:00-03:00')), '2026-12-22');
    assert.equal(todayISO(new Date('2026-12-22T23:59:59-03:00')), '2026-12-22');
    assert.equal(todayISO(new Date('2026-12-23T00:00:00-03:00')), '2026-12-23');
});

test('soma de dias atravessa mês, ano e fevereiro bissexto', () => {
    assert.equal(addDays('2026-12-30', 3), '2027-01-02');
    assert.equal(addDays('2028-02-28', 1), '2028-02-29');
    assert.equal(addDays('2026-12-22', 0), '2026-12-22');
});

test('conversão entre os formatos de data', () => {
    assert.equal(toBrazilian('2026-12-22T10:20:30'), '22/12/2026');
    assert.equal(toBrazilian(''), '');
    assert.equal(toISO('22/12/2026'), '2026-12-22');
    assert.equal(toISO('2026-12-22'), '2026-12-22');
});

const valid = mode => Object.fromEntries(Object.keys(MODES[mode].fields).map(field =>
    [field, field.startsWith('horario') ? '10:00' : field.startsWith('data') || field === 'validade' ? '2026-12-22' : 'Texto']));

for (const [mode, config] of Object.entries(MODES)) {
    test(`${mode}: exige todos os campos, ordem das datas e validade não vencida`, () => {
        const values = valid(mode);
        assert.equal(findError(mode, values, 1, '2026-12-22'), null, 'vencer hoje é permitido');
        for (const field of Object.keys(config.fields)) {
            assert.equal(findError(mode, { ...values, [field]: '' }, 1, '2026-12-22'), config.fields[field][1]);
        }
        for (const [first, , message] of config.order) {
            // Só o par testado fica fora de ordem.
            const later = { ...values, [first]: '2026-12-23' };
            assert.ok(config.order.some(rule => rule[2] === findError(mode, later, 1, '2026-12-22')), message);
        }
        assert.match(findError(mode, values, 1, '2026-12-23'), /já passou/);
        for (const quantity of [0, 51, 1.5, NaN]) assert.match(findError(mode, values, quantity, '2026-12-22'), /quantidade/);
    });
}

test('pedido do histórico volta para os campos da tela', () => {
    assert.deepEqual(valuesFromRequest('IMMEDIATE_CONSUMPTION',
        { productName: 'Farofa', dataFabricacao: '22/12/2026', validade: '2026-12-23', style: {} }),
    { productName: 'Farofa', dataFabricacao: '2026-12-22', validade: '2026-12-23' });
});
