$ErrorActionPreference = 'Stop'

$env:JAVA_HOME = 'C:\Java\jdk17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

Set-Location "$PSScriptRoot\..\uat-backend"
mvn -q -DskipTests compile
