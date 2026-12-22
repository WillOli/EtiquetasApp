import { toISO } from './dates.js';

/**
 * Os quatro módulos da tela. Tudo que muda entre eles fica aqui: campos, rota e regras.
 * - fields: nome do campo na API -> [id do elemento, mensagem quando vazio]
 * - startDates: datas que começam preenchidas com hoje
 * - shelfLifeFrom / expiration: a validade é calculada a partir de qual data, em qual campo
 * - order: pares de campos que precisam estar em ordem cronológica
 */
export const MODES = {
    SIMPLE: {
        name: 'Etiqueta Simples', endpoint: '/print',
        button: 'btnModeSimple', form: 'simpleForm', product: 'text', suggestions: 'simpleProductSuggestions',
        fields: {
            text: ['labelText', 'O nome do produto não pode estar vazio.'],
            setor: ['labelSetor', 'O setor é obrigatório.'],
            dataFabricacao: ['labelFabDate', 'A data de fabricação é obrigatória.'],
            dataValidade: ['labelValDate', 'A data de validade é obrigatória.'],
        },
        defaults: { setor: 'CONFEITARIA' },
        startDates: ['dataFabricacao'], shelfLifeFrom: 'dataFabricacao', expiration: 'dataValidade',
        order: [['dataFabricacao', 'dataValidade', 'A data de validade não pode ser anterior à data de fabricação.']],
    },
    VALIDITY: {
        name: 'Etiqueta de Validade', endpoint: '/print-validade',
        button: 'btnModeValidity', form: 'validityForm', product: 'productName', suggestions: 'productSuggestions',
        fields: {
            productName: ['productName', 'O nome do produto não pode estar vazio.'],
            dataFabricacao: ['validityFabDate', 'A data de fabricação é obrigatória.'],
            dataAbertura: ['validityOpenDate', 'A data de abertura é obrigatória.'],
            dataValidade: ['validityExpirationDate', 'A data de validade é obrigatória.'],
        },
        defaults: {},
        startDates: ['dataFabricacao', 'dataAbertura'], shelfLifeFrom: 'dataAbertura', expiration: 'dataValidade',
        order: [
            ['dataFabricacao', 'dataAbertura', 'A data de abertura não pode ser anterior à data de fabricação.'],
            ['dataAbertura', 'dataValidade', 'A data de validade não pode ser anterior à data de abertura.'],
        ],
    },
    IMMEDIATE_CONSUMPTION: {
        name: 'Consumo Imediato', endpoint: '/print-consumo-imediato',
        button: 'btnModeImmediate', form: 'immediateForm', product: 'productName', suggestions: 'immediateProductSuggestions',
        fields: {
            productName: ['immediateProductName', 'O nome do produto não pode estar vazio.'],
            dataFabricacao: ['immediateFabDate', 'A data de fabricação é obrigatória.'],
            validade: ['immediateValDate', 'A data de validade é obrigatória.'],
        },
        defaults: {},
        startDates: ['dataFabricacao'], shelfLifeFrom: 'dataFabricacao', expiration: 'validade',
        order: [['dataFabricacao', 'validade', 'A data de validade não pode ser anterior à data de fabricação.']],
    },
    PRODUCTION: {
        name: 'Etiqueta de Produção', endpoint: '/print-producao',
        button: 'btnModeProduction', form: 'producao-section', product: 'productName', suggestions: 'productionProductSuggestions',
        fields: {
            productName: ['prod-product-name', 'O nome do produto não pode estar vazio.'],
            dataPreparacao: ['prod-data-prep', 'A data de preparação é obrigatória.'],
            dataValidade: ['prod-data-val', 'A data de validade é obrigatória.'],
            horarioPreparo: ['prod-hora-prep', 'O horário de preparo é obrigatório.'],
            horarioDescarte: ['prod-hora-desc', 'O horário de descarte é obrigatório.'],
        },
        defaults: {},
        startDates: ['dataPreparacao'], shelfLifeFrom: 'dataPreparacao', expiration: 'dataValidade',
        order: [['dataPreparacao', 'dataValidade', 'A data de validade não pode ser anterior à data de preparação.']],
    },
};

/** Módulo sem campos fixos: o usuário monta o desenho no laboratório (freeLabel.js). */
export const FREE = { name: 'Etiqueta Livre', endpoint: '/print-livre', button: 'btnModeFree', form: 'freeForm' };
export const modeName = mode => (mode === 'FREE' ? FREE : MODES[mode]).name;

export const DOUBLE_LABELS = ['STANDARD', 'DOUBLE_25X25'];
export const MAX_QUANTITY = 50;

export function findQuantityError(quantity) {
    if (Number.isInteger(quantity) && quantity >= 1 && quantity <= MAX_QUANTITY) return null;
    return `A quantidade deve ser um número inteiro entre 1 e ${MAX_QUANTITY}.`;
}

/** Primeira mensagem de erro ou null. O backend repete todas estas regras. */
export function findError(mode, values, quantity, today) {
    const config = MODES[mode];
    const quantityError = findQuantityError(quantity);
    if (quantityError) return quantityError;
    for (const [field, [, message]] of Object.entries(config.fields)) {
        if (!values[field]) return message;
    }
    for (const [first, second, message] of config.order) {
        if (values[second] < values[first]) return message;
    }
    if (values[config.expiration] < today) return 'A data de validade já passou. Confira as datas antes de imprimir.';
    return null;
}

/** Valores de um pedido do histórico prontos para voltar aos campos da tela. */
export function valuesFromRequest(mode, request) {
    return Object.fromEntries(Object.keys(MODES[mode].fields).map(field => {
        const value = String(request[field] ?? '');
        return [field, field.startsWith('data') || field === 'validade' ? toISO(value) : value];
    }));
}
