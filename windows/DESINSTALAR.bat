@echo off
rem Remove so os atalhos. Nao apaga o aplicacao.jar, a contagem nem o banco.
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "Remove-Item -ErrorAction SilentlyContinue ([Environment]::GetFolderPath('Startup') + '\Etiquetas Espaco Vista.lnk');" ^
  "Remove-Item -ErrorAction SilentlyContinue ([Environment]::GetFolderPath('Desktop') + '\Etiquetas.lnk')"
echo Atalhos removidos. Feche a janela "Etiquetas Espaco Vista" para parar o sistema.
pause
