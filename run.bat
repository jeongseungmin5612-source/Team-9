@echo off
rem CAMPLE build + run (double-click, or type run.bat in a terminal)
rem Compiles from Main.java with -sourcepath, so no source list file is needed.
rem This works even if the folder path contains Korean letters or spaces.
setlocal
cd /d "%~dp0"

where javac >nul 2>nul || (echo [ERROR] javac not found. Install JDK 17+ and add it to PATH. & pause & exit /b 1)
where java >nul 2>nul || (echo [ERROR] java not found. & pause & exit /b 1)

echo [1/3] Cleaning old build (out)...
if exist out rmdir /s /q out

echo [2/3] Compiling...
javac -encoding UTF-8 -d out -sourcepath src\main\java src\main\java\com\onioncalendar\Main.java
if errorlevel 1 (
    echo.
    echo [ERROR] Compile failed. Check the messages above.
    pause
    exit /b 1
)

echo [3/3] Running... (closing this window also closes the app; use the tray icon to exit)
java -cp "out;src\main\resources" com.onioncalendar.Main
if errorlevel 1 (
    echo.
    echo [ERROR] Program exited with code %errorlevel%.
    pause
)
endlocal
