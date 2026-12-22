/** Chamada ao servidor local. Erros chegam como Error com a mensagem pronta para o operador. */
export async function api(method, path, body) {
    let response;
    try {
        response = await fetch(path, {
            method,
            headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
            body: body === undefined ? undefined : JSON.stringify(body),
        });
    } catch {
        throw new Error('Servidor sem resposta. Confira se o aplicativo está aberto.');
    }
    const text = await response.text();
    if (!response.ok) throw new Error(text || 'Erro desconhecido do servidor.');
    return response.headers.get('Content-Type')?.includes('application/json') ? JSON.parse(text) : text;
}
