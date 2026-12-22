# EtiquetasApp

Aplicação Java/Javalin para imprimir etiquetas Simples, Validade, Consumo Imediato e Produção em uma Zebra com ZPL. Frontend HTML/CSS/JavaScript servido pelo próprio backend.

Desenvolvido por William Silva Oliveira.

## Desenvolvimento

JDK 21 recomendado; código compilado para Java 17. Maven 3.9+.

```sh
cd backend
mvn clean test
```

Sem Maven no PATH, use o Maven que vem com o IntelliJ (`IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn`) ou rode os testes pela própria IDE.

### Estrutura

Layout padrão do Maven, packages `br.com.espacovista.*`:

| Caminho | Conteúdo |
| --- | --- |
| `backend/src/main/java/br/com/espacovista/application` | `Main`: servidor Javalin e comandos de linha (`--list-printers`, sequência) |
| `.../controller` | `PrintController`: impressão e prévia |
| `.../service/strategies` | Uma strategy por tipo de etiqueta. Descreve **o que** imprimir (`LabelDocument`: páginas, etiquetas e linhas) |
| `.../service/layout` | `LabelGrid` (margem de 3 mm e faixas iguais) e `LabelRenderer`, único lugar que posiciona texto, aplica o laboratório de estilo e gera ZPL |
| `.../service` | Impressora (`PrinterService`, CUPS), sequência de registros, prévia (`LabelPreviewService`) |
| `backend/src/main/resources/web` | Interface (HTML, JS, `css/style.css` e `css/tailwind.css` gerado) |
| `backend/src/test/java` | Testes; `src/test/resources/zpl-snapshot.txt.gz` guarda o retrato do ZPL homologado |
| `tools/tailwind` | Geração do CSS utilitário |
| `tools/frontend-tests` | Testes de datas e validações da tela (Node 22+, sem dependências) |

### Prévia = impressão

A prévia do laboratório não calcula layout no navegador: ela chama `POST /preview/{simples|validade|consumo-imediato|producao|livre}` com o mesmo JSON da impressão e desenha as posições que o `LabelRenderer` devolve, as mesmas usadas no ZPL. A prévia não imprime nem reserva registro; a etiqueta simples mostra `REG.: 00001`.

### Retrato do ZPL

`ZplSnapshotTest` gera o ZPL de 1.600 combinações (modo × formato × texto × quantidade × estilo) e compara com `src/test/resources/zpl-snapshot.txt.gz`. Qualquer mudança de coordenada, fonte ou estilo quebra o teste. Para uma mudança intencional de layout:

```sh
cd backend
UPDATE_ZPL_SNAPSHOT=1 mvn test -Dtest=ZplSnapshotTest
```

Depois confira o diff do retrato e imprima uma amostra física de cada formato afetado antes do merge.

### CSS sem internet

O Tailwind é gerado localmente e versionado em `web/css/tailwind.css`; a interface não depende de CDN. Ao usar uma classe Tailwind nova no HTML ou no JS:

```sh
cd tools/tailwind
npm install
npm run build:css
```

### Integração contínua

`.github/workflows/ci.yml` roda em push para `main`, `release/**` e `feature/**` e em pull requests: `mvn clean verify` com JDK 21 (testes + JAR), os testes da interface (`node --test tools/frontend-tests/*.test.mjs`) e a conferência de que o `tailwind.css` está atualizado.

Build final, feita pelo responsável pelo projeto:

```sh
mvn clean package
java -jar target/espaco-vista-printer-1.0.0.jar
```

Abra `http://localhost:8081/web/index.html`. O modo padrão serve os recursos internos do JAR, sem exigir a pasta `src`. O servidor atende somente em `127.0.0.1`. Alterar a porta também funciona no frontend, que usa URLs relativas.

## Configuração

Copie `config/application.example.properties` para `config/local.properties` e ajuste a máquina de destino. Carregue com:

```sh
java -Detiquetas.config.file=/caminho/absoluto/config/local.properties -jar /caminho/app.jar
```

Prioridade: propriedade JVM > variável de ambiente > arquivo externo > configuração incluída no JAR.

| Campo | Propriedade JVM | Ambiente |
| --- | --- | --- |
| Arquivo externo | `etiquetas.config.file` | `ETIQUETAS_CONFIG_FILE` |
| Porta | `etiquetas.server.port` | `ETIQUETAS_SERVER_PORT` |
| Impressora | `etiquetas.printer.name` | `ETIQUETAS_PRINTER_NAME` |
| Sequência | `etiquetas.sequence.file` | `ETIQUETAS_SEQUENCE_FILE` |
| Produtos e histórico | `etiquetas.database.file` | `ETIQUETAS_DATABASE_FILE` |
| Modo | `etiquetas.mode` | `ETIQUETAS_MODE` |
| Diretório web de desenvolvimento | `etiquetas.web.directory` | `ETIQUETAS_WEB_DIRECTORY` |

`mode=production` usa recursos do classpath; `mode=development` usa `web.directory`. A porta deve estar entre 1 e 65535; configuração inválida não é substituída silenciosamente.

A fila incluída corresponde à Zebra confirmada neste Mac: `Zebra_Technologies_ZTC_ZD230_203dpi_ZPL`. Para outra máquina, descubra e configure o nome exato:

```sh
java -jar app.jar --list-printers
```

Não há fallback para impressora padrão. No macOS, o envio continua raw pelo CUPS; nos demais sistemas usa Java Print Service. Sucesso significa aceitação pela fila, não confirmação física. Logs usam INFO; `ETIQUETAS_LOG_LEVEL=DEBUG` habilita ZPL para diagnóstico.

## Contrato da API

Cinco endpoints POST de impressão: `/print`, `/print-validade`, `/print-consumo-imediato`, `/print-producao`, `/print-livre`. A prévia usa `/preview/{modo}` com o mesmo corpo; ela exige apenas `labelType` e estilo válidos e responde JSON com as posições em dots. Exigem `application/json`, corpo até 16 KiB e dados válidos. Requisições de outras origens são bloqueadas; frontend e backend usam a mesma origem.

- Quantidade inteira de 1 a 50. Formatos duplos representam pares; formatos simples representam a quantidade física solicitada.
- `labelType` obrigatório. Os valores novos são `SINGLE_25X50` (etiqueta simples horizontal, 50 mm de largura × 25 mm de altura), `DOUBLE_25X25` (duas etiquetas de 25 × 25 mm) e `SINGLE_30X50` (etiqueta simples horizontal, 50 mm de largura × 30 mm de altura). A etiqueta dupla da tela é `STANDARD` (duas de 40 × 25 mm, com 3 mm entre elas); a contínua de 80 mm é `SIXTY_TWO_MM`. `DOUBLE_25X25` continua aceito, mas não aparece na tela.
- Produto até 80 caracteres e setor até 40. Acentos são preservados; controles, quebras, `^`, `~` e barra invertida viram espaços para impedir comandos ZPL. Esses limites não garantem legibilidade física para qualquer texto; confira nomes longos nos layouts homologados.
- Datas DD/MM/AAAA ou AAAA-MM-DD, calendário estrito e ordem cronológica válida. Validade anterior a hoje é recusada; vencer hoje é permitido. Datas ISO são exibidas em formato brasileiro.
- Horários HH:mm ou HH:mm:ss. Descarte pode atravessar a meia-noite; não se presume que seu horário seja maior que o de preparo.
- Respostas: 200 aceito pela fila; 400 dados inválidos; 403 origem; 413 corpo grande; 415 tipo de conteúdo; 503 impressora ou sequência indisponível; 500 falha inesperada. O frontend mostra texto, sem interpretar HTML retornado.

## Sequência e operação

**O arquivo ausente bloqueia impressão de Etiqueta Simples. Não reinicialize uma instalação já utilizada em 1.** O caminho padrão existente foi preservado: `~/EspacoVista/EtiquetasApp/data/sequence.txt`. Configure o caminho externo definitivo antes de usar.

Leia [operação e recuperação](docs/OPERACAO.md), [situação do backlog](docs/STATUS-V1.md) e [decisão sobre branches](docs/BRANCHES.md).

Os testes não enviam impressão física e não alteram a sequência operacional. A rotina visual foi conferida em outra porta, sem impressão. A build, instalação e validação física final ficam com o responsável, conforme combinado. A interface funciona sem internet: todos os estilos e scripts são servidos pelo JAR.
