package br.com.espacovista.model;

/**
 * Um pedido de impressão, para rastrear o que cada registro identifica.
 *
 * @param firstRegistration primeiro registro reservado; nulo nos módulos sem registro
 * @param sent              verdadeiro se a fila da impressora aceitou o pedido
 * @param requestJson       pedido original, usado para preencher a tela de novo
 */
public record PrintRecord(LabelModule module, String product, PrintRequest.LabelType labelType, int quantity,
                          Long firstRegistration, Long lastRegistration, boolean sent, String requestJson) { }
