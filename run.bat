@echo off
rem CAMPLE build + run (double-click, or type run.bat in a terminal)
rem Compiles from Main.java with -sourcepath, so no source list file is needed.
rem This works even if the folder path contains Korean letters or spaces.
cd /d "%~dp0"

echo [1/3] Cleaning old build (out)...
if exist out rmdir /s /q out

echo [2/3] Compiling...
javac -encoding UTF-8 -d out -sourcepath src\main\java src\main\java\com\onioncalendar\Main.java
if errorlevel 1 (
    echo.
    echo Compile failed. Check the error messages above.
    pause
    exit /b 1
)

echo [3/3] Running... (closing this window also closes the app; use the tray icon to exit)
java -cp out com.onioncalendar.Main
