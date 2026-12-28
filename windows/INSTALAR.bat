@echo off
rem Instalacao sem servico: cria o atalho de inicio automatico do Windows
rem e o atalho "Etiquetas" na area de trabalho. Rode com o usuario que usa o computador.
cd /d "%~dp0"
set "PASTA=%~dp0"
set "PASTA=%PASTA:~0,-1%"
set "PORTA=8080"

if not exist "%PASTA%\aplicacao.jar" (
    echo ERRO: copie o aplicacao.jar para %PASTA% antes de instalar.
    pause
    exit /b 1
)

rem Java: JAVA_EXE, depois JAVA_HOME, depois o java do PATH (igual ao INICIAR.bat).
if not defined JAVA_EXE if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_EXE for /f "delims=" %%J in ('where java 2^>nul') do if not defined JAVA_EXE set "JAVA_EXE=%%J"
if not defined JAVA_EXE (
    echo ERRO: Java nao encontrado. Instale o Java 21 marcando "adicionar ao PATH" e rode de novo.
    pause
    exit /b 1
)

rem Contagem do REG. da Etiqueta Simples: so cria se ainda nao existir.
if exist "%PASTA%\log_impressoes.txt" goto atalhos
echo Nao existe contagem de registros nesta pasta.
echo Se este computador substitui outro, copie o log_impressoes.txt de la e rode de novo.
set "PROXIMO=1"
set /p "PROXIMO=Proximo numero de REG. a imprimir (Enter = 1): "
"%JAVA_EXE%" -Detiquetas.sequence.file="%PASTA%\log_impressoes.txt" -jar "%PASTA%\aplicacao.jar" --initialize-sequence %PROXIMO%
if errorlevel 1 (
    echo ERRO ao criar a contagem. Confira o Java e o numero digitado.
    pause
    exit /b 1
)

:atalhos
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$w = New-Object -ComObject WScript.Shell;" ^
  "$s = $w.CreateShortcut([Environment]::GetFolderPath('Startup') + '\Etiquetas Espaco Vista.lnk');" ^
  "$s.TargetPath = '%PASTA%\INICIAR.bat'; $s.Arguments = '/sem-navegador'; $s.WorkingDirectory = '%PASTA%'; $s.WindowStyle = 7; $s.Save();" ^
  "$d = New-Object -ComObject WScript.Shell;" ^
  "$l = $d.CreateShortcut([Environment]::GetFolderPath('Desktop') + '\Etiquetas.lnk');" ^
  "$l.TargetPath = '%PASTA%\INICIAR.bat'; $l.WorkingDirectory = '%PASTA%'; $l.WindowStyle = 7; $l.Save()"
if errorlevel 1 (
    echo ERRO ao criar os atalhos.
    pause
    exit /b 1
)

echo.
echo Pronto:
echo  - O sistema abre sozinho quando este usuario entra no Windows (janela minimizada).
echo  - O atalho "Etiquetas" na area de trabalho abre a pagina (e inicia o sistema se estiver fechado).
echo  - A Zebra (driver ZDesigner) e encontrada sozinha. A impressora padrao nao e usada nem alterada.
echo.
echo Iniciando agora...
start "Etiquetas Espaco Vista" /min "%PASTA%\INICIAR.bat"
pause
