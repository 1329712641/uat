$ErrorActionPreference = 'Stop'

Set-Location "$PSScriptRoot\..\uat-frontend"
npm run build
