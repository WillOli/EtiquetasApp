import { productsOf, searchKey } from './catalog.js';

/** Sugestões do cadastro enquanto o operador digita. */
export function initAutocomplete(input, list, module) {
    const hide = () => list.classList.add('hidden');
    const render = () => {
        const query = searchKey(input.value);
        const found = productsOf(module).filter(product => searchKey(product.name).includes(query));
        list.replaceChildren(...found.map(product => {
            const item = document.createElement('li');
            item.className = 'p-2 cursor-pointer hover:bg-gray-100 text-gray-800 text-sm';
            item.textContent = product.name;
            item.addEventListener('click', () => {
                input.value = product.name;
                input.dispatchEvent(new Event('input'));
                hide();
            });
            return item;
        }));
        list.classList.toggle('hidden', found.length === 0 || (!query && input !== document.activeElement));
    };
    input.addEventListener('input', render);
    input.addEventListener('focus', render);
    input.addEventListener('keydown', event => { if (event.key === 'Escape' || event.key === 'Tab') hide(); });
    document.addEventListener('click', event => {
        if (!input.contains(event.target) && !list.contains(event.target)) hide();
    });
}
