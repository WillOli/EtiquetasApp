# Backlog V1 — fechamento do desenvolvimento em 02/10/2026

O responsável pediu a execução do backlog e depois delimitou: **concluir a parte de desenvolvimento; ele fará a build**. Também informou que os fluxos físicos estão funcionando. Este documento registra o código verificado, sem declarar como executados testes presenciais, release ou instalação que ficaram com ele.

## Entrega técnica

- Branch de trabalho: `release/1.0-stabilization`.
- Alterações locais anteriores de validação e CUPS preservadas e continuadas.
- Commit separado de limpeza do Git: `93c1ba9`; arquivos locais de IDE e macOS preservados.
- Testes: `mvn clean test` com JDK 21, alvo Java 17. Nesta rodada não foi gerada build de distribuição.
- Sem push, merge em main, tag RC ou tag final.

## Fases do backlog

| Fase | Estado no escopo atual | Evidência / observação |
| --- | --- | --- |
| 1 — Consolidação | Concluída a análise técnica | Fetch realizado; main e branches aplicáveis contidas na estabilização. Variante antiga de crachás mantida fora; decisão em BRANCHES.md. |
| 2 — Validade | Desenvolvimento concluído | Fabricação, abertura e validade nos DTOs e layouts; ordem validada; datas brasileiras nas etiquetas. Confirmação física fornecida pelo responsável. |
| 3 — Sequência | Desenvolvimento concluído | Quantidade física reservada, sem fallback; testes de 1/2/3/5, consecutivas, concorrência e nova JVM. |
| 4 — Armazenamento | Desenvolvimento concluído | Caminho externo configurável, arquivo ausente bloqueia, lock entre processos, gravação sincronizada e troca atômica. Inicialização explícita e backup sem sobrescrever; recuperação documentada. |
| 5 — Validações | Concluída | Quatro endpoints, obrigatoriedade, quantidade 1–50, trim, datas e horários estritos, cronologia e Produção somente simples. |
| 6 — ZPL | Concluída | ZplSanitizer aplicado nas fronteiras de campos dos sete layouts; comandos/controles/quebras neutralizados, acentos preservados, limites de produto/setor e testes de injeção. |
| 7 — Impressora | Desenvolvimento concluído | printer.name, seleção por nome exato, ausência/pausa tratadas, sem dependência da padrão. Fila Mac consultada; CUPS raw preservado. Situações físicas ficam com o responsável. |
| 8 — PrinterService | Concluída | ZPL em DEBUG, logs INFO de fila, causa preservada, interrupção restaurada, erros compreensíveis e testes com envio simulado. |
| 9 — Controller | Concluída | Tratamento comum dos quatro endpoints, JSON estrito, 400/500/503, corpo do pedido fora dos logs e erro técnico fora das respostas. |
| 10 — Strategies antigas | Concluída | ImmediateConsumptionStrategy e teste removidos após verificar referências; construtores de compatibilidade sem consumidores produtivos removidos. |
| 11 — Simple layouts | Desenvolvimento concluído | Quantidade física, registros e datas testados; renderização repetida não muda registros. Coordenadas preservadas. Diferença entre layouts documentada abaixo. |
| 12 — labelType | Concluída | Obrigatório em todos os pedidos, sem fallback; null, ausente e valor desconhecido rejeitados. |
| 13 — Git | Concluída | target/IDE/macOS ignorados; arquivos locais removidos somente do índice; compilação não cria mudanças rastreadas nesses diretórios. |
| 14 — Dev/produção | Desenvolvimento concluído | Modo explícito, frontend no classpath, configuração externa e porta configurável. Aplicação iniciada a partir de /private/tmp para verificar independência da pasta de fontes. Build final a cargo do responsável. |
| 15 — CORS/local | Concluída | anyHost removido; servidor em 127.0.0.1, API relativa, verificação de Origin e application/json. Testes de bloqueio e da mesma origem. |
| 16 — Testes | Concluída no escopo técnico | Suíte de validação, ZPL, layouts, seleção de impressora, falhas CUPS, armazenamento, concorrência e servidor. Sem impressão física nos testes. |
| 17 — Zebra física | Responsável | Funcionamento informado por ele; não foram simuladas evidências de todos os itens do checklist. |
| 18 — Erros reais | Desenvolvimento concluído; operação com responsável | Erros de entrada, armazenamento, fila simulada e timeout cobertos. Falta de papel/USB/reinício do computador exigem equipamento. |
| 19 — Instalação | Preparação técnica concluída; build/instalação com responsável | Configuração de exemplo e manual. Não foi instalado atalho nem alterada inicialização do computador. |
| 20 — Usuários | Responsável | Depende de observação e aceite de operadores; não declarada concluída pelo agente. |
| 21 — RC | Responsável após build | Sem criar artefato/tag ou congelamento fictício antes do aceite. |
| 22 — V1 | Responsável após build e aceite | Manual e procedimentos prontos; merge/tag/artefato final não executados. |

## Decisões de comportamento

- STANDARD: valor legado para pares de etiquetas de 40 × 25 mm; SIXTY_TWO_MM também permanece aceito por compatibilidade. Os formatos físicos novos são SINGLE_25X50 (simples horizontal, 50 mm de largura × 25 mm de altura), DOUBLE_25X25 (duas etiquetas de 25 × 25 mm por unidade) e SINGLE_30X50 (simples horizontal, 50 mm de largura × 30 mm de altura).
- Produção e Consumo Imediato simples agora repetem a quantidade correta; não geram sempre uma única etiqueta.
- Validação aceita datas ISO e brasileiras; horários com minutos ou segundos. Descarte pode atravessar meia-noite; não foi inventada uma restrição de horário.
- Segurança de texto: produto até 80 caracteres, setor até 40, pedidos até 16 KiB; metacaracteres ZPL e controles viram espaços. Acentos permanecem em UTF-8 com ^CI28.
- A mensagem de sucesso indica envio à fila. Estado da impressora depende das informações do driver, sem alegar confirmação física.
- Sequência já existente é preservada. Ausência exige inicialização administrativa; recuperação nunca escolhe automaticamente um número anterior.

## Limites conhecidos

- Limites de caracteres evitam pedidos excessivos; a legibilidade de nomes longos depende da dimensão física e da homologação do layout. Não foram redesenhadas coordenadas já aprovadas.
- ~~A folha de estilos utilitária ainda usa o CDN Tailwind.~~ Resolvido em 15/12/2026: CSS gerado localmente (veja abaixo).
- A garantia de sequência pressupõe armazenamento local confiável e uso do mesmo arquivo. Pastas de rede/sincronização, exclusão manual de locks durante execução e perda de energia precisam de procedimentos operacionais; não se promete tolerância absoluta a perda de disco.
- Os testes do comando CUPS usam scripts simulados em macOS/Linux e são específicos dessas plataformas; a validação do driver Windows continua com o responsável pela máquina.

## V1.1

Migração de diretórios/packages, divisão do JavaScript em módulos, Factory pura/Application Service, renomeação de enums, cobertura/CI, histórico persistente e banco de dados permanecem fora da V1 conforme o backlog original. Concluir a V1 não significa antecipar funcionalidades da V1.1.

Situação em 15/12/2026: migração de diretórios/packages e CI concluídas (seção seguinte). Seguem pendentes: Factory pura/Application Service, renomeação de enums, cobertura medida, histórico persistente e banco de dados.

## Atualização de 15/12/2026 — branch `feature/label-style-playground`

| Item | Situação | Evidência |
| --- | --- | --- |
| Grade única de layout | Concluído | `LabelGrid`: margem de 3 mm e faixas iguais em todos os módulos e formatos; `AlignedLayoutTest` confere margens, limites e sobreposição. |
| Renderizador único | Concluído | Strategies descrevem o conteúdo (`LabelDocument`); `LabelRenderer` aplica grade e laboratório e gera o ZPL. O pós-processamento por regex (`ZplStyleApplicator`) foi removido. ZPL idêntico byte a byte ao anterior em 1.600 combinações. |
| Retrato do ZPL | Concluído | `ZplSnapshotTest` + `src/test/resources/zpl-snapshot.txt.gz` travam as coordenadas homologadas. |
| Prévia = impressão | Concluído | `POST /preview/{modo}` devolve as posições do `LabelRenderer`; o JS só desenha. Sem impressão e sem consumo de sequência (`PreviewEndpointTest`). |
| Interface offline | Concluído | Tailwind gerado em `tools/tailwind`, servido pelo JAR; `OfflineInterfaceTest` impede recursos externos. |
| Estrutura Maven | Concluído | `src/main/java` e `src/test/java`, packages `br.com.espacovista.*`, Main-Class atualizada; JAR iniciado fora da pasta de fontes. |
| CI | Concluído | GitHub Actions: `mvn clean verify` (JDK 21) e conferência do CSS gerado. |
| Validação física | **Responsável** | A grade única mudou posições em relação ao layout homologado em 02/10/2026. Imprimir uma amostra de cada módulo em cada formato antes do merge em `main`. |

`mvn clean test` em 15/12/2026, JDK 21: **278 testes, 0 falhas, 0 erros**.

## Atualização de 22/12/2026 — branch `feature/melhorias-v1.1`

| Item | Situação |
| --- | --- |
| Datas da tela | Usam o fuso do computador (antes, a partir das 21h, vinha o dia seguinte); são limpas ao trocar de módulo e atualizadas na virada do dia. |
| Validade | Não vem mais preenchida com hoje. Tela e API recusam validade já vencida; vencer hoje é permitido. |
| Produtos e prazos | Cadastro em SQLite, com cálculo automático da validade e sugestões também na Produção. |
| Histórico | Produto, datas, quantidade e faixa de registros de cada pedido, com busca e reaproveitamento. |
| Nome longo | A prévia avisa quando a letra do produto fica menor que 1,25 mm. |
| Código | Factory pura (a reserva da sequência fica no `PrinterService`), validador enxuto, JavaScript em módulos com testes, arquivos sem uso removidos. |
| Etiqueta dupla | A tela usa `STANDARD` (2 × 40 × 25 mm, 3 mm entre as etiquetas) nos quatro módulos, medidas tiradas das amostras impressas. Produto em destaque, letras maiores e correção vertical de 1,75 mm (`^LT14`, em `Pair40`). `DOUBLE_25X25` continua aceito pela API, sem mudança, mas saiu da tela. Impressão aprovada pelo responsável em 22/12/2026. |
| Simples de 50 mm (50 × 25 e 50 × 30) | O ajuste horizontal agora anda para o mesmo lado da prévia (antes ia no `^LS`, que inverte). Produto em destaque, texto sempre dentro da etiqueta. O rolo das amostras de 22/12/2026 mede 50 × 30 mm. Impressão em 50 × 25 aprovada pelo responsável em 22/12/2026; a de 50 × 30 ainda não foi impressa. |
| Tipografias Compacta e Monoespaçada | Saíam com quase o dobro da largura e uma linha sobre a outra, em todos os formatos. Corrigido na proporção do `^A`. |
| Contínua de 80 × 25 mm | A Produção era montada com 30 mm e a linha do descarte caía fora do papel; agora usa 25 mm, como os outros módulos. Produto em destaque, letras maiores, acentos corrigidos e correção vertical de 1 mm (`^LT8`). O tamanho e os deslocamentos salvos para o desenho antigo voltam ao padrão. PR aceito pelo responsável em 22/12/2026. |
| Etiqueta Livre | Botão novo: o usuário monta a etiqueta no laboratório com textos, linhas e molduras (`FreeLabelRenderer`). `{hoje}`, `{hoje+N}` e `{hora}` são preenchidos ao imprimir. O que sairia cortado é recusado. Não consome registro. Impressa e aceita em 80 × 25 mm em 22/12/2026; **faltam os outros formatos.** |

## Verificação final desta entrega

`mvn clean test`: **238 testes, 0 falhas, 0 erros, 0 ignorados** em 02/10/2026, JDK 21. O agente Byte Buddy do Mockito é carregado na inicialização da JVM de testes para evitar dependência de attach dinâmico. `git diff --check` passou.

Verificação de interface em `127.0.0.1:18881`, com servidor iniciado em `/private/tmp`: página carregou; Produção desabilitou layout duplo; quantidade 51 foi rejeitada com mensagem legível sem imprimir. Nenhum pedido físico foi enviado pelo agente nesta etapa.
