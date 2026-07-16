@echo off
setlocal

where node >nul 2>nul
if errorlevel 1 (
  echo Node.js was not found. Install Node.js 22.13.0 or newer first.
  pause
  exit /b 1
)

for /f "delims=" %%v in ('node -p "Number(process.versions.node.split('.')[0])"') do set NODE_MAJOR=%%v
if %NODE_MAJOR% LSS 22 (
  echo Node.js 22.13.0 or newer is required.
  pause
  exit /b 1
)

if not exist node_modules (
  echo Installing dependencies...
  call npm ci
  if errorlevel 1 (
    echo Dependency installation failed.
    pause
    exit /b 1
  )
)

echo Starting Zhixue Demo...
call npm run dev

