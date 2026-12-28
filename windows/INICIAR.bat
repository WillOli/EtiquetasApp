@echo off
rem Inicia o sistema de etiquetas. Fica na mesma pasta do aplicacao.jar.
rem A impressora das etiquetas e escolhida na tela (botao Impressora).
rem A impressora padrao do Windows nao e alterada.
title Etiquetas Espaco Vista
cd /d "%~dp0"
set "PASTA=%~dp0"
set "PASTA=%PASTA:~0,-1%"

rem Mesma porta do INSTALAR.bat.
set "PORTA=8080"
set "ENDERECO=http://localhost:%PORTA%/web/index.html"
set "TESTE=http://localhost:%PORTA%/printers"

rem Ja esta aberto? Pergunta ao proprio sistema (funciona em qualquer idioma do Windows).
powershell -NoProfile -Command "try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 '%TESTE%' | Out-Null; exit 0 } catch { exit 1 }"
if not errorlevel 1 (
    if /i not "%~1"=="/sem-navegador" start "" "%ENDERECO%"
    exit /b 0
)

rem Java: JAVA_EXE, depois JAVA_HOME, depois o java do PATH.
if not defined JAVA_EXE if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_EXE for /f "delims=" %%J in ('where java 2^>nul') do if not defined JAVA_EXE set "JAVA_EXE=%%J"
if not defined JAVA_EXE (
    echo ERRO: Java nao encontrado. Instale o Java 21 e abra de novo.
    pause
    exit /b 1
)

if not exist "%PASTA%\aplicacao.jar" (
    echo ERRO: aplicacao.jar nao esta em %PASTA%
    pause
    exit /b 1
)

if not exist "%PASTA%\log_impressoes.txt" (
    echo ATENCAO: falta a contagem de registros ^(log_impressoes.txt^) nesta pasta.
    echo A Etiqueta Simples nao imprime sem ela. Rode o INSTALAR.bat ou copie o arquivo do computador antigo.
    echo.
)

rem Abre a pagina so quando o servidor responder (ate 2 minutos), numa janela propria minimizada.
rem O inicio automatico passa /sem-navegador.
if /i not "%~1"=="/sem-navegador" start "Abrindo etiquetas" /min powershell -NoProfile -Command "for ($i = 0; $i -lt 120; $i++) { try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 '%TESTE%' | Out-Null; Start-Process '%ENDERECO%'; exit } catch { Start-Sleep 1 } }"

:inicio
echo Java: %JAVA_EXE%
echo Pasta: %PASTA%
echo Iniciando... Pagina: %ENDERECO%
echo Deixe esta janela aberta (pode minimizar). Fechar a janela encerra o sistema.
echo.
"%JAVA_EXE%" -Detiquetas.server.port=%PORTA% -Detiquetas.sequence.file="%PASTA%\log_impressoes.txt" -jar "%PASTA%\aplicacao.jar"
echo.
echo O sistema parou (codigo %errorlevel%). Leia a mensagem acima.
echo Reiniciando em 30 segundos. Feche a janela para cancelar.
timeout /t 30
goto inicio
