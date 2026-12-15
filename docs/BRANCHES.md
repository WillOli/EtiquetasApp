# Consolidação para V1

Referências atualizadas com `git fetch origin` em 02/10/2026. Base: `release/1.0-stabilization`.

`origin/main`, `origin/release/1.0-stabilization` e as branches de autocomplete, consumo imediato, produção, layout/log sequencial, refactor-consumo-imediato e unit-tests-strategies são ancestrais da base inspecionada.

A exceção é `origin/feature/ajuste-etiquetas`, com dois commits exclusivos:

- `c7e579f` — ajustes de logotipo, nomes e setor, de 01/04/2026.
- `f795d78` — layout adaptativo e regra Grupo Vista, de 02/04/2026.

Essa variante monta crachás com nome de pessoa, conectivos removidos e logotipo. Sua SimpleLayoutStrategy não inclui fabricação, validade e registro da etiqueta de alimentos atual; seu frontend substitui fluxos posteriores. Não foi mesclada, pois regrediria o escopo V1. A branch remota permanece preservada.

As alterações locais de validação e envio raw CUPS foram incorporadas.

## Situação em 15/12/2026

Branch ativa: `feature/label-style-playground`, à frente de `origin/main` e sem divergência (merge sem conflito). Contém o laboratório de estilo, os formatos novos, a grade única, o renderizador único com prévia pelo backend, o CSS offline, a estrutura Maven padrão e o CI. O merge em `main` é feito pelo responsável no GitHub, depois da conferência física descrita em [STATUS-V1](STATUS-V1.md#atualização-de-15122026--branch-featurelabel-style-playground).

Branches locais `feature/etiqueta-producao` e `release/1.0-stabilization` já estão contidas nesta branch. Nenhuma branch remota foi removida e nenhum push, merge em main ou tag de entrega foi realizado. A build e a publicação final ficam com o responsável.
