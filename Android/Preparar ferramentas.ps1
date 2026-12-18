$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
New-Item -ItemType Directory -Force -Path .tools | Out-Null
$packages = @(
 @{ Name='platform'; Url='https://dl.google.com/android/repository/platform-35_r02.zip'; Sha1='0bb560a90a7a2cbd0dd8348224d518b638fe7949' },
 @{ Name='build-tools'; Url='https://dl.google.com/android/repository/build-tools_r35_windows.zip'; Sha1='af059bb67cf7786f45ee0db85e2d24985df1b4b6' }
)
foreach ($package in $packages) {
 $archive = Join-Path $PSScriptRoot ('.tools\'+$package.Name+'.zip')
 if (-not (Test-Path -LiteralPath $archive)) { Invoke-WebRequest -Uri $package.Url -OutFile $archive -UseBasicParsing }
 if ((Get-FileHash -LiteralPath $archive -Algorithm SHA1).Hash.ToLower() -ne $package.Sha1) { throw ('Arquivo invalido: '+$package.Name) }
 $destination = Join-Path $PSScriptRoot ('.tools\'+$package.Name)
 Expand-Archive -LiteralPath $archive -DestinationPath $destination -Force
}
Write-Host 'Ferramentas oficiais verificadas e extraidas em Android\.tools.'
