let closeTimer;

/** Aviso sobre a tela. Sucesso fecha sozinho; erro espera a confirmação do operador. */
export function showAlert(message, type = 'success') {
    const dialog = document.getElementById('alertDialog');
    clearTimeout(closeTimer);
    dialog.dataset.type = type;
    document.getElementById('alertIcon').textContent = type === 'success' ? '✓' : '✕';
    document.getElementById('alertMessage').textContent = message;
    if (!dialog.open) dialog.showModal();
    if (type === 'success') closeTimer = setTimeout(() => dialog.close(), 3000);
}
