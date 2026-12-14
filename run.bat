@echo off
REM Compile and run (Windows). Extra arguments are passed to the program, e.g.: run.bat --validate
if not exist out mkdir out
javac -d out src\*.java
if errorlevel 1 exit /b 1
java -cp out Main %*
