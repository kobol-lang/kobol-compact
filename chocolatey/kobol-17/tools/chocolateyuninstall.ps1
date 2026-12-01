$ErrorActionPreference = 'Stop'

$packageName = 'kobol-17'
$version = $env:ChocolateyPackageVersion

Uninstall-BinFile -Name 'kobol-17'
Uninstall-ChocolateyZipPackage `
  -PackageName  $packageName `
  -ZipFileName  "kobol-17-$version.zip"
