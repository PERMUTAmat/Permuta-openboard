param([string]$JavaHome)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not $JavaHome) { $JavaHome = $env:JAVA_HOME }
if (-not $JavaHome) {
  $candidate = Get-ChildItem 'C:\Program Files\JetBrains' -Filter javac.exe -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($candidate) { $JavaHome = Split-Path (Split-Path $candidate.FullName) }
}
if (-not (Test-Path -LiteralPath (Join-Path $JavaHome 'bin\javac.exe'))) { throw 'Defina JAVA_HOME com um JDK 17 ou 21.' }
$platform = Get-ChildItem (Join-Path $PSScriptRoot '.tools\platform') -Filter android.jar -Recurse | Select-Object -First 1
$aapt = Get-ChildItem (Join-Path $PSScriptRoot '.tools\build-tools') -Filter aapt2.exe -Recurse | Select-Object -First 1
if (-not $platform -or -not $aapt) { throw 'Execute Preparar ferramentas.ps1 primeiro.' }
$tools = Split-Path $aapt.FullName
$java = Join-Path $JavaHome 'bin\java.exe'
$javac = Join-Path $JavaHome 'bin\javac.exe'
$keytool = Join-Path $JavaHome 'bin\keytool.exe'
function Invoke-Checked([string]$Executable,[string[]]$Arguments) {
  & $Executable @Arguments
  if ($LASTEXITCODE -ne 0) { throw "Falha em $Executable (codigo $LASTEXITCODE)." }
}
if (Get-Command node -ErrorAction SilentlyContinue) { Invoke-Checked 'node' @('Sincronizar web.cjs') }
New-Item -ItemType Directory -Force -Path build,build\classes,build\dex,keystore | Out-Null
Invoke-Checked $aapt.FullName @('compile','--dir','res','-o','build\resources.zip')
Invoke-Checked $aapt.FullName @('link','-o','build\base.apk','-I',$platform.FullName,'--manifest','AndroidManifest.xml','--min-sdk-version','26','--target-sdk-version','35','--auto-add-overlay','-A','web','build\resources.zip')
$sources = @(Get-ChildItem 'src' -Filter *.java -Recurse | ForEach-Object { $_.FullName })
Invoke-Checked $javac (@('--release','8','-encoding','UTF-8','-classpath',$platform.FullName,'-d','build\classes') + $sources)
$classFiles = @(Get-ChildItem 'build\classes' -Filter *.class -Recurse | ForEach-Object { $_.FullName })
Invoke-Checked $java (@('-cp',(Join-Path $tools 'lib\d8.jar'),'com.android.tools.r8.D8','--min-api','26','--lib',$platform.FullName,'--output','build\dex') + $classFiles)
Copy-Item -LiteralPath 'build\base.apk' -Destination 'build\unsigned.apk' -Force
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open((Join-Path $PSScriptRoot 'build\unsigned.apk'),[IO.Compression.ZipArchiveMode]::Update)
try { foreach ($dex in Get-ChildItem 'build\dex' -Filter *.dex) { [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$dex.FullName,$dex.Name) | Out-Null } } finally { $zip.Dispose() }
Invoke-Checked (Join-Path $tools 'zipalign.exe') @('-f','-p','4','build\unsigned.apk','build\aligned.apk')
# Local development key: keep this directory for updates; not a Play Store release key.
if (-not (Test-Path -LiteralPath 'keystore\permuta-desenvolvimento.p12')) {
 Invoke-Checked $keytool @('-genkeypair','-keystore','keystore\permuta-desenvolvimento.p12','-storetype','PKCS12','-storepass','android','-keypass','android','-alias','permuta-dev','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=Permuta Openboard Desenvolvimento,O=Permuta,C=BR','-noprompt')
}
Invoke-Checked $java @('-jar',(Join-Path $tools 'lib\apksigner.jar'),'sign','--ks','keystore\permuta-desenvolvimento.p12','--ks-key-alias','permuta-dev','--ks-pass','pass:android','--key-pass','pass:android','--out','Permuta Openboard Android.apk','build\aligned.apk')
Invoke-Checked $java @('-jar',(Join-Path $tools 'lib\apksigner.jar'),'verify','--verbose','Permuta Openboard Android.apk')
if (Get-Command node -ErrorAction SilentlyContinue) { Invoke-Checked 'node' @('Verificar APK.cjs','Permuta Openboard Android.apk') }
Write-Host 'APK criado: Android\Permuta Openboard Android.apk'
