/** Anima o favicon enquanto a pessoa está em outra aba e restaura o V estático ao voltar. */
export function initFavicon() {
    const link = document.getElementById('app-favicon');
    if (!link) return;
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
    const update = () => {
        const animate = document.hidden && !reducedMotion.matches;
        link.href = animate ? '/web/img/Logo_V_Branco_Animado.gif' : '/web/img/Logo_V_Branco.png';
        link.type = animate ? 'image/gif' : 'image/png';
    };
    document.addEventListener('visibilitychange', update);
    window.addEventListener('focus', update);
    window.addEventListener('blur', update);
    reducedMotion.addEventListener('change', update);
}
