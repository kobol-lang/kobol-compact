$ErrorActionPreference = 'Stop'

$packageName = 'kobol-17'
$version = $env:ChocolateyPackageVersion
$toolsDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
$url64 = "https://github.com/kobol-lang/kobol-compact/releases/download/v$version/kobol-17-$version.zip"

$packageArgs = @{
  packageName    = $packageName
  unzipLocation  = $toolsDir
  url64bit       = $url64
  checksum64     = 'PLACEHOLDER_SHA256'
  checksumType64 = 'sha256'
}

Install-ChocolateyZipPackage @packageArgs

$jar = Join-Path $toolsDir 'lib\kobolc-17.jar'
if (-not (Test-Path -LiteralPath $jar)) {
  throw "CLI jar not found after install: $jar"
}

$wrapper = Join-Path $toolsDir 'kobol-17.bat'
$lines = @(
  '@echo off',
  'setlocal',
  "java %JAVA_OPTS% -jar `"$jar`" %*",
  'exit /b %ERRORLEVEL%'
)
$lines | Set-Content -LiteralPath $wrapper -Encoding ASCII

Install-BinFile -Name 'kobol-17' -Path $wrapper
