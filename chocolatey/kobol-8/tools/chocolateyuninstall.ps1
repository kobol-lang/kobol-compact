$ErrorActionPreference = 'Stop'

$packageName = 'kobol-8'
$version = $env:ChocolateyPackageVersion

Uninstall-BinFile -Name 'kobol-8'
Uninstall-ChocolateyZipPackage `
  -PackageName  $packageName `
  -ZipFileName  "kobol-8-$version.zip"
