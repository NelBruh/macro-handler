REM args: nombre:str, veces:int
REM Macro de prueba: escribe un saludo en macro-test.txt (carpeta TEMP).
REM Sirve para comprobar el listado y el paso de argumentos.
@echo off
echo hola %1, veces: %2 > "%TEMP%\macro-test.txt"
