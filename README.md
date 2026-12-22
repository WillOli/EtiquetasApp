# EtiquetasApp

Sistema para imprimir etiquetas de alimentos em uma impressora Zebra ZD230 (203 dpi), usado no Espaço Vista. Roda no próprio computador, abre no navegador e funciona sem internet.

Desenvolvido por William Silva Oliveira.

![Tela da Etiqueta Livre](img/etiqueta-livre.jpg)

**Neste documento:** [O que faz](#o-que-faz) · [Gerar o JAR](#gerar-o-jar) · [Instalar no Windows](#instalar-no-windows) · [Atualizar](#atualizar-uma-instalação) · [Problemas comuns](#problemas-comuns) · [Configuração](#configuração) · [Desenvolvimento](#desenvolvimento) · [API](#api)

## O que faz

| Etiqueta | Para que serve |
| --- | --- |
| **Simples** | Produto, setor, fabricação, validade e número de registro (`REG.`) único por etiqueta |
| **Validade** | Fabricação, abertura e validade após aberto |
| **Consumo Imediato** | Produto, fabricação e validade |
| **Produção** | Data e horário de preparo e de descarte |
| **Livre** | O usuário monta a etiqueta com textos, linhas e molduras |

- **Laboratório de estilo:** ajusta a aparência e mostra a prévia, calculada com as mesmas posições da impressão.
- **Etiqueta Livre:** arrastar, redimensionar, desfazer e duplicar elementos. `{hoje}`, `{hoje+3}` e `{hora}` são preenchidos ao imprimir. O que sairia cortado é recusado.
- **Produtos e prazos:** cadastro com prazo em dias, que calcula a validade automaticamente.
- **Histórico de impressões:** busca pedidos anteriores e permite usar de novo.

### Formatos

| Formato na tela | Papel | Valor na API |
| --- | --- | --- |
| Simples contínua | 80 × 25 mm | `SIXTY_TWO_MM` |
| Simples horizontal | 50 × 25 mm | `SINGLE_25X50` |
| Simples horizontal | 50 × 30 mm | `SINGLE_30X50` |
| Dupla | 2 × 40 × 25 mm, com 3 mm entre elas | `STANDARD` |

Na dupla, cada unidade pedida imprime um par. A API também aceita o formato antigo `DOUBLE_25X25` (2 × 25 × 25 mm), que não aparece na tela. O que já foi conferido no papel está em [STATUS-V1](docs/STATUS-V1.md).

## Gerar o JAR

Requer JDK 17 ou mais novo; testado com 21 e 26.

- **No IntelliJ:** painel **Maven → Lifecycle → package** e espere `BUILD SUCCESS`.
- **No terminal:** `cd backend` e `mvn clean package`.

O arquivo é `backend/target/espaco-vista-printer-1.0.0.jar`. Não use o que começa com `original-`: ele não abre sozinho. Copie o JAR para outra pasta, porque `clean` apaga a `target`.

Durante os testes aparecem linhas `ERROR` de falhas simuladas; o que vale é o resultado final.

## Instalar no Windows

1. Instale o Java 21 e crie uma pasta, por exemplo `C:\ServidorImpressora`.
2. Copie o JAR para ela com o nome `aplicacao.jar`.
3. Descubra o nome exato da impressora. Se a linha tiver `|`, use só o que vem antes:

   ```bat
   java -jar aplicacao.jar --list-printers
   ```

4. Crie o `INICIAR.bat`, ajustando os caminhos e o nome da impressora:

   ```bat
   @echo off
   cd /d "C:\ServidorImpressora"

   set "JAVA_EXE=C:\Program Files\Java\jdk-21.0.10\bin\java.exe"
   set "IMPRESSORA=NOME EXATO DA ZEBRA"
   set "PORTA=8080"

   if not exist "%JAVA_EXE%" (
       echo ERRO: O Java nao foi encontrado no caminho especificado.
       pause
       exit /b 1
   )

   "%JAVA_EXE%" -Detiquetas.server.port=%PORTA% -Detiquetas.printer.name="%IMPRESSORA%" -Detiquetas.sequence.file="C:/ServidorImpressora/log_impressoes.txt" -jar aplicacao.jar

   echo O sistema foi encerrado. Se houve erro, ele aparece acima.
   timeout /t 60
   ```

5. **Somente em instalação nova**, crie a contagem de registros. Se já houve impressões, use um número maior que o último `REG.` impresso:

   ```bat
   java -Detiquetas.sequence.file="C:/ServidorImpressora/log_impressoes.txt" -jar aplicacao.jar --initialize-sequence 1
   ```

6. Abra o `INICIAR.bat`, acesse `http://localhost:8080/web/index.html` e imprima uma etiqueta de cada tipo.

Para iniciar com o Windows, registre o `INICIAR.bat` como serviço, por exemplo com o `nssm`. O usuário do serviço precisa enxergar a impressora e gravar na pasta. Use o serviço **ou** a janela do `.bat`, nunca os dois juntos.

## Atualizar uma instalação

1. Pare o serviço e feche a janela do sistema.
2. Copie a pasta inteira para um backup.
3. Substitua **somente** o `aplicacao.jar`, mantendo o nome.
4. Inicie de novo, abra a página e aperte **Ctrl+F5**.

Não substitua o `INICIAR.bat`, a contagem (`log_impressoes.txt` ou `sequence.txt`) nem o `etiquetas.db`. Para voltar atrás, restaure o JAR antigo e **mantenha a contagem atual**: uma contagem antiga repete registros.

Ao atualizar uma versão anterior a 02/10/2026, troque também o `.bat`: aquelas versões usavam a impressora padrão do Windows e ignoravam opções como `--port`, que hoje impedem o início. O `log_impressoes.txt` delas continua válido como contagem.

## Problemas comuns

| Sintoma | O que fazer |
| --- | --- |
| A janela fecha com `Opção desconhecida` | Retire `--port` do comando e use `-Detiquetas.server.port` antes do `-jar` |
| `UnsupportedClassVersionError` | O Java é mais antigo que o 17 |
| `Port already in use` | O sistema já está aberto, em geral pelo serviço |
| `A impressora configurada não foi encontrada` | Compare o nome configurado com o de `--list-printers`; precisa ser idêntico |
| Etiqueta Simples não imprime por causa da sequência | O arquivo de contagem não existe ou não pode ser gravado. Não recomece em 1; veja [recuperação](docs/OPERACAO.md#perda-ou-corrupção-da-sequência) |
| Não abre em outro computador da rede | É esperado: o servidor atende somente no próprio computador (`127.0.0.1`) |

## Configuração

Prioridade: propriedade JVM > variável de ambiente > arquivo externo > configuração incluída no JAR. As propriedades `-D` vêm antes do `-jar`.

| Campo | Propriedade JVM | Ambiente | Padrão |
| --- | --- | --- | --- |
| Arquivo externo | `etiquetas.config.file` | `ETIQUETAS_CONFIG_FILE` | nenhum |
| Porta | `etiquetas.server.port` | `ETIQUETAS_SERVER_PORT` | `8081` |
| Impressora | `etiquetas.printer.name` | `ETIQUETAS_PRINTER_NAME` | fila da Zebra no Mac de desenvolvimento |
| Sequência | `etiquetas.sequence.file` | `ETIQUETAS_SEQUENCE_FILE` | `EspacoVista/EtiquetasApp/data/sequence.txt` na pasta do usuário |
| Produtos e histórico | `etiquetas.database.file` | `ETIQUETAS_DATABASE_FILE` | `etiquetas.db` ao lado da sequência |
| Modo | `etiquetas.mode` | `ETIQUETAS_MODE` | `production` |
| Diretório web de desenvolvimento | `etiquetas.web.directory` | `ETIQUETAS_WEB_DIRECTORY` | `src/main/resources/web` |

Em vez das propriedades, pode-se copiar `config/application.example.properties` para um arquivo próprio e indicá-lo em `etiquetas.config.file`.

Não há uso automático da impressora padrão. No macOS o envio é feito pelo CUPS; nos demais sistemas, pelo Java Print Service. Mensagem de sucesso significa que a fila aceitou o pedido, não que a etiqueta saiu. `ETIQUETAS_LOG_LEVEL=DEBUG` mostra o ZPL no log.

Backup, recuperação da sequência e operação: [docs/OPERACAO.md](docs/OPERACAO.md).

## Desenvolvimento

Java 17 (JDK 21 recomendado), Javalin, SQLite e JavaScript sem framework. Para rodar pelo IntelliJ, execute `br.com.espacovista.application.Main` e abra `http://localhost:8081/web/index.html`.

```sh
cd backend
mvn clean verify
```

```sh
node --test tools/frontend-tests/*.test.mjs
```

Sem Maven no PATH, use o do IntelliJ: `IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn`. Os testes da tela pedem Node 22+. Nenhum teste imprime ou altera a sequência real.

### Estrutura

| Caminho | Conteúdo |
| --- | --- |
| `backend/src/main/java/br/com/espacovista/application` | `Main`: servidor e comandos (`--list-printers`, `--initialize-sequence`, `--backup-sequence`) |
| `.../controller` | `PrintController` (impressão e prévia) e `CatalogController` (produtos e histórico) |
| `.../validation` | Regras dos pedidos |
| `.../service` | Impressora, CUPS, sequência de registros e prévia |
| `.../service/strategies` | Uma strategy por tipo de etiqueta; descreve **o que** imprimir |
| `.../service/layout` | Posiciona e gera o ZPL: `LabelRenderer` nas etiquetas fixas e `FreeLabelRenderer` na livre |
| `.../storage` | Banco SQLite de produtos e histórico |
| `backend/src/main/resources/web` | Interface: HTML, CSS e módulos JavaScript |
| `backend/src/test` | Testes e o retrato do ZPL |
| `tools/tailwind`, `tools/frontend-tests` | Geração do CSS e testes da tela |

### Retrato do ZPL

`ZplSnapshotTest` compara 1.600 combinações das etiquetas fixas com `src/test/resources/zpl-snapshot.txt.gz`. Qualquer mudança de posição, fonte ou estilo quebra o teste. Se a mudança for intencional:

```sh
cd backend
UPDATE_ZPL_SNAPSHOT=1 mvn test -Dtest=ZplSnapshotTest
```

Confira o que mudou e imprima uma amostra de cada formato afetado antes do merge.

### CSS

O Tailwind é gerado localmente e versionado. Ao usar uma classe nova no HTML ou no JavaScript:

```sh
cd tools/tailwind
npm install
npm run build:css
```

### Integração contínua

O GitHub Actions roda em push para `main`, `release/**` e `feature/**` e em pull requests: testes e JAR com JDK 21, testes da tela e conferência do CSS gerado.

## API

| Rota | Uso |
| --- | --- |
| `POST /print` | Etiqueta Simples |
| `POST /print-validade` | Validade |
| `POST /print-consumo-imediato` | Consumo Imediato |
| `POST /print-producao` | Produção |
| `POST /print-livre` | Etiqueta Livre |
| `POST /preview/{simples\|validade\|consumo-imediato\|producao\|livre}` | Prévia: posições em pontos, sem imprimir nem reservar registro |
| `GET` e `POST /products`, `PUT` e `DELETE /products/{id}` | Produtos e prazos |
| `GET /history` | Histórico |

- Os campos de cada pedido estão em [INTEGRATION-GRANULARFOOD](docs/INTEGRATION-GRANULARFOOD.md).
- `application/json`, corpo de até 16 KiB, somente da mesma origem.
- Quantidade de 1 a 50, `labelType` obrigatório, produto até 80 caracteres e setor até 40.
- Datas `DD/MM/AAAA` ou `AAAA-MM-DD`; validade vencida é recusada, vencer hoje é permitido. Horários `HH:mm` ou `HH:mm:ss`.
- `^`, `~`, barra invertida e quebras de linha viram espaços, para impedir comandos ZPL no texto.
- Respostas de erro: 400 dados inválidos, 403 origem, 413 corpo grande, 415 tipo de conteúdo, 503 impressora, sequência ou banco indisponível, 500 falha inesperada.

## Documentação

- [Operação e recuperação](docs/OPERACAO.md)
- [Situação do projeto](docs/STATUS-V1.md)
- [Integração com o GranularFood](docs/INTEGRATION-GRANULARFOOD.md)
- [Decisões sobre branches](docs/BRANCHES.md)
