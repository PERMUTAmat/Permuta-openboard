param([string]$JavaHome,[string]$InkDependencies)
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
$inkJars=@();$inkAars=@();$resourceArgs=@();$extraPackages=@()
if($InkDependencies){
 $inkItems=Get-Content -LiteralPath $InkDependencies -Raw | ConvertFrom-Json
 foreach($dep in $inkItems){$inkJars+=([string]$dep.jar);if($dep.aarDir){$inkAars+=([string]$dep.aarDir);$res=Join-Path $dep.aarDir 'res';if(Test-Path -LiteralPath $res){$resourceZip="build\ink-"+$dep.artifact+".zip";Invoke-Checked $aapt.FullName @('compile','--dir',$res,'-o',$resourceZip);$resourceArgs+=@('-R',$resourceZip)};[xml]$manifest=Get-Content (Join-Path $dep.aarDir 'AndroidManifest.xml');if($manifest.manifest.package){$extraPackages+=[string]$manifest.manifest.package}}}
 New-Item -ItemType Directory -Force -Path build/generated | Out-Null
}
$linkArgs=@('link','-o','build\base.apk','-I',$platform.FullName,'--manifest','AndroidManifest.xml','--min-sdk-version','26','--target-sdk-version','35','--auto-add-overlay','-A','web','build\resources.zip')+$resourceArgs
if($InkDependencies){$linkArgs+=@('--java','build\generated','--extra-packages',($extraPackages -join ':'))}
Invoke-Checked $aapt.FullName $linkArgs
$sources = @(Get-ChildItem 'src' -Filter *.java -Recurse | Where-Object {$InkDependencies -or $_.Name -ne 'NativeInkPreview.java'} | ForEach-Object { $_.FullName })
if($InkDependencies){$sources+=@(Get-ChildItem 'build/generated' -Filter *.java -Recurse | ForEach-Object {$_.FullName})}
$classPath=(@($platform.FullName)+$inkJars)-join ';'
Invoke-Checked $javac (@('--release','8','-encoding','UTF-8','-classpath',$classPath,'-d','build\classes') + $sources)
$classFiles = @(Get-ChildItem 'build\classes' -Filter *.class -Recurse | Where-Object {$InkDependencies -or $_.Name -notlike 'NativeInkPreview*'} | ForEach-Object { $_.FullName })
Invoke-Checked $java (@('-cp',(Join-Path $tools 'lib\d8.jar'),'com.android.tools.r8.D8','--min-api','26','--lib',$platform.FullName,'--output','build\dex') + $classFiles + $inkJars)
Copy-Item -LiteralPath 'build\base.apk' -Destination 'build\unsigned.apk' -Force
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open((Join-Path $PSScriptRoot 'build\unsigned.apk'),[IO.Compression.ZipArchiveMode]::Update)
try {
  foreach ($entry in @($zip.Entries | Where-Object { $_.FullName.Contains('\') })) {
    $name=$entry.FullName.Replace('\','/')
    $memory=New-Object IO.MemoryStream
    $input=$entry.Open()
    try { $input.CopyTo($memory) } finally { $input.Dispose() }
    $entry.Delete()
    $replacement=$zip.CreateEntry($name,[IO.Compression.CompressionLevel]::Optimal)
    $output=$replacement.Open()
    try { $memory.Position=0; $memory.CopyTo($output) } finally { $output.Dispose(); $memory.Dispose() }
  }
  foreach($dir in $inkAars){$jni=Join-Path $dir 'jni';if(Test-Path -LiteralPath $jni){foreach($lib in Get-ChildItem $jni -Filter *.so -Recurse){$relative=$lib.FullName.Substring($jni.Length+1).Replace('\','/');[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$lib.FullName,('lib/'+$relative)) | Out-Null}}}
  foreach ($dex in Get-ChildItem 'build\dex'  -Filter *.dex) { [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$dex.FullName,$dex.Name) | Out-Null } } finally { $zip.Dispose() }
Invoke-Checked (Join-Path $tools 'zipalign.exe') @('-f','-p','4','build\unsigned.apk','build\aligned.apk')
# Signing passwords are supplied by process environment or the excluded local config.
$signingConfig = Join-Path $PSScriptRoot 'keystore\assinatura.local.json'
if (Test-Path -LiteralPath $signingConfig) {
  $localSigning = Get-Content -LiteralPath $signingConfig -Raw | ConvertFrom-Json
  if (-not $env:PERMUTA_KEYSTORE_PASSWORD) { $env:PERMUTA_KEYSTORE_PASSWORD = $localSigning.storePassword }
  if (-not $env:PERMUTA_KEY_PASSWORD) { $env:PERMUTA_KEY_PASSWORD = $localSigning.keyPassword }
}
if (-not $env:PERMUTA_KEYSTORE_PASSWORD) {
  if (Test-Path -LiteralPath 'keystore\permuta-desenvolvimento.p12') { throw 'Configure PERMUTA_KEYSTORE_PASSWORD para atualizar usando sua chave existente.' }
  $random = New-Object byte[] 32
  $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
  try { $rng.GetBytes($random) } finally { $rng.Dispose() }
  $env:PERMUTA_KEYSTORE_PASSWORD = [Convert]::ToBase64String($random)
  $env:PERMUTA_KEY_PASSWORD = $env:PERMUTA_KEYSTORE_PASSWORD
  @{storePassword=$env:PERMUTA_KEYSTORE_PASSWORD;keyPassword=$env:PERMUTA_KEY_PASSWORD} | ConvertTo-Json | Set-Content -LiteralPath $signingConfig -Encoding UTF8
}
if (-not $env:PERMUTA_KEY_PASSWORD) { $env:PERMUTA_KEY_PASSWORD = $env:PERMUTA_KEYSTORE_PASSWORD }
# Local development key: keep this directory for updates; not a Play Store release key.
if (-not (Test-Path -LiteralPath 'keystore\permuta-desenvolvimento.p12')) {
 Invoke-Checked $keytool @('-genkeypair','-keystore','keystore\permuta-desenvolvimento.p12','-storetype','PKCS12','-storepass:env','PERMUTA_KEYSTORE_PASSWORD','-keypass:env','PERMUTA_KEY_PASSWORD','-alias','permuta-dev','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=Permuta Openboard Desenvolvimento,O=Permuta,C=BR','-noprompt')
}
Invoke-Checked $java @('-jar',(Join-Path $tools 'lib\apksigner.jar'),'sign','--ks','keystore\permuta-desenvolvimento.p12','--ks-key-alias','permuta-dev','--ks-pass','env:PERMUTA_KEYSTORE_PASSWORD','--key-pass','env:PERMUTA_KEY_PASSWORD','--out','Permuta Openboard Android.apk','build\aligned.apk')
Invoke-Checked $java @('-jar',(Join-Path $tools 'lib\apksigner.jar'),'verify','--verbose','Permuta Openboard Android.apk')
if (Get-Command node -ErrorAction SilentlyContinue) { Invoke-Checked 'node' @('Verificar APK.cjs','Permuta Openboard Android.apk') }
Write-Host 'APK criado: Android\Permuta Openboard Android.apk'
