import { api } from './api.js';

let products = [];

export const searchKey = text => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();

export async function loadProducts() {
    products = await api('GET', '/products');
}

export const productsOf = module => products.filter(product => product.module === module);

export const findProduct = (module, name) =>
    productsOf(module).find(product => searchKey(product.name) === searchKey(name));
