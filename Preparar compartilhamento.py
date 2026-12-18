from pathlib import Path
import hashlib
import json
import re
import shutil
import zipfile

ROOT = Path(__file__).resolve().parent
OUT = ROOT / 'Compartilhar'
OUT.mkdir(exist_ok=True)
version = re.search(r'android:versionName="([^"]+)"', (ROOT / 'Android/AndroidManifest.xml').read_text(encoding='utf-8')).group(1)
windows_name = f'Permuta-Openboard-Windows-{version}.zip'
android_name = f'Permuta-Openboard-Android-{version}.apk'
source_name = f'Permuta-Openboard-Codigo-Fonte-{version}.zip'

# Keep old public releases separately so the main folder shows the current downloads.
for previous in OUT.glob('Permuta-Openboard-*'):
    match = re.fullmatch(r'Permuta-Openboard-(?:Windows|Android|Codigo-Fonte)-(\d+\.\d+\.\d+)\.(?:zip|apk)', previous.name)
    if not match or match.group(1) == version:
        continue
    archive = OUT / 'Versoes-anteriores' / match.group(1)
    archive.mkdir(parents=True, exist_ok=True)
    assert previous.resolve().is_relative_to(OUT.resolve())
    assert archive.resolve().is_relative_to(OUT.resolve())
    for metadata in ['SHA256SUMS.txt', 'NOTAS-DA-VERSAO.md', 'VERIFICACAO.json']:
        current = OUT / metadata
        if current.exists() and not (archive / metadata).exists():
            shutil.copy2(current, archive / metadata)
    if not (archive / previous.name).exists():
        try:
            shutil.move(str(previous), str(archive / previous.name))
        except PermissionError:
            pass  # A browser may still be uploading the previous release.

windows_help = '''PERMUTA OPENBOARD — WINDOWS PORTÁTIL

1. Extraia TODOS os arquivos do ZIP para uma pasta no seu computador.
2. Abra Permuta Openboard.exe, dentro da pasta extraída.
3. Mantenha os arquivos juntos. Não abra o aplicativo de dentro do ZIP.

Requisitos: Windows 10/11, Microsoft Edge e .NET Framework 4.x.
Não é necessário instalar Python, Node.js ou ferramentas de programação.
O app funciona localmente e não exige conta ou conexão para escrever.

Para criar um atalho, execute Criar atalho.cmd. Se mover a pasta,
crie o atalho novamente. Para caneta Wacom, mantenha o driver instalado
e o Windows Ink habilitado.

A pasta dados será criada no primeiro uso: ela é sua biblioteca pessoal.
Use Backup de tudo e exporte arquivos .permuta regularmente.
Para atualizar, feche o app, faça um backup e substitua os arquivos do
programa na mesma pasta, preservando dados. Não substitua nem apague dados.
Não compartilhe sua pasta dados junto com o programa.

O ZIP de código-fonte é separado e opcional para quem só quer usar o app.
Licença MIT. MathJax usa Apache 2.0; veja os arquivos LICENSE.
'''

android_help = f'''PERMUTA OPENBOARD — ANDROID {version}

1. Baixe {android_name} no tablet ou telefone Android.
2. Abra o APK em Meus Arquivos/Downloads e escolha Instalar.
3. Se o Android solicitar, autorize a instalação pela origem usada.
4. Abra Permuta Openboard. Somente o APK é necessário; não copie
   arquivos de programação ou a pasta Windows para o tablet.

Requisito: Android 8 ou superior, com Android System WebView atualizado.
Testado em Samsung SM-X520 com S Pen. A compatibilidade e o desempenho
em outros aparelhos podem variar. APK para instalação direta, sem loja.

Para atualizar, instale o APK oficial por cima do anterior, sem desinstalar.
Exporte backups .permuta antes de desinstalar ou limpar os dados do app.
Os quadros ficam no aparelho. Não há sincronização automática com Windows.
Use Backup/Exportar e Importar para transferir quadros entre aparelhos.

Escreva com a caneta; arraste o dedo para navegar e use dois dedos para zoom.
O guia rápido e a engrenagem do app explicam as ferramentas e os gestos.
'''

readme = f'''PERMUTA OPENBOARD — DISTRIBUIÇÃO COMUNITÁRIA {version}

ESCOLHA O SEU DOWNLOAD

Windows: {windows_name}
Extraia tudo e abra Permuta Openboard.exe. As instruções estão dentro do ZIP.

Android: {android_name}
Copie/baixe apenas esse APK no aparelho e instale. Veja INSTALAR-ANDROID.txt.

Código aberto: {source_name}
Opcional para usar; contém o projeto editável e instruções de compilação.

O aplicativo é distribuído sob licença MIT: você pode usar, estudar,
modificar e redistribuir mantendo os avisos da licença. O MathJax incluído
usa Apache 2.0. Não é preciso pagar ou criar uma conta no aplicativo.

Esta distribuição começa sem quadros, configurações pessoais ou perfil
de navegador. Não inclui a chave privada usada para assinar o APK.

Para disponibilizar os downloads, leia COMO-PUBLICAR.md.
NOTAS-DA-VERSAO.md pode ser usada na página de lançamento.
TEXTO-PARA-VIDEO.txt contém uma descrição pronta para adaptar.
SHA256SUMS.txt permite conferir se os arquivos baixados são os mesmos.
'''

source_readme = f'''# Permuta Openboard {version}

Aplicativo de escrita e geometria para Windows e Android, distribuído sob MIT.
O código da interface é compartilhado; o Android usa um invólucro WebView nativo.
Os pacotes prontos para uso são distribuídos separadamente.

## Estrutura

- `app.js`, `index.html`, `style.css`: interface e canvas.
- `geometry-core.js`: geometria editável; `geometry.js`: bundle offline.
- `vendor/mathjax-3.2.2`: MathJax incluído, licença Apache 2.0.
- `Launcher.cs`: inicializador/servidor local Windows.
- `Android/src`: invólucro Android; `Android/web`: interface adaptada.
- `tests`: verificações com dados sintéticos, sem bibliotecas de usuários.

## Compilar para Windows

Em Windows com .NET Framework 4.x e seu compilador C#, execute `Compilar.ps1`
no PowerShell, dentro desta pasta. O resultado é `Permuta Openboard.exe`.
Mantenha junto dele index.html, app.js, geometry.js, style.css e os ícones.
O uso normal requer Microsoft Edge. Não é necessário Node.js para usar.

## Compilar para Android

O processo incluído é para Windows. Instale JDK 17 ou 21 e defina JAVA_HOME.
Com Node.js disponível, execute `Android/Preparar ferramentas.ps1` para obter
as ferramentas oficiais do Android SDK 35, com verificação dos downloads.
Depois execute `Android/Compilar Android.ps1`.
O script sincroniza os arquivos da raiz para Android/web e verifica o APK.

Nenhuma chave privada oficial está incluída. O compilador cria uma nova
chave de desenvolvimento local se não houver uma. APKs compilados com
outra chave não atualizam o APK oficial já instalado. Guarde sua própria
chave separadamente dos arquivos públicos.

## Alterar a geometria e verificar

Com Node.js, execute `node "Recriar geometria.cjs"` após editar a geometria.
`node --test tests/geometry.test.cjs` verifica a geometria.
`node tests/browser-check.cjs --universal-rotation --chrome` e os demais
modos do mesmo arquivo verificam a interface com um perfil de teste isolado.
O teste Chromium exige Google Chrome instalado; ele não usa o perfil pessoal.

## Dados

Cada instalação guarda sua própria biblioteca. O Windows cria dados/;
o Android usa armazenamento privado. Backups .permuta podem ser exportados
e importados. Não há sincronização automática entre dispositivos.

## Licenças

Veja LICENSE (MIT), LICENSE-MathJax.txt e vendor/mathjax-3.2.2/LICENSE.
'''

release_notes = f'''# Permuta Openboard {version}

Aplicativo gratuito e de código aberto para escrita à mão, matemática e geometria.

- Windows: ZIP portátil; extraia e abra Permuta Openboard.exe.
- Android: instale o APK, sem precisar de um computador ligado.
- Canetas, marca-texto livre/retangular, borracha, laços e ponteiro laser.
- Formas editáveis, reconhecimento por espera e polígonos por ângulos ou regulares.
- Imagens, texto/LaTeX offline, camadas e múltiplos quadros abertos.
- Copiar/colar objetos e grupos de escrita; estilos, rotação de qualquer seleção e mover para camada.
- Quadros locais com importação/exportação de backups .permuta.

## Downloads

- `{windows_name}` — Windows.
- `{android_name}` — Android 8 ou superior.
- `{source_name}` — projeto completo e instruções de compilação.
- `SHA256SUMS.txt` — hashes dos três arquivos.

Requisitos Windows: Windows 10/11, Microsoft Edge e .NET Framework 4.x.
No Android, mantenha o Android System WebView atualizado.
É uma versão comunitária em desenvolvimento. Testada no ambiente Windows
do projeto e no Samsung SM-X520; o desempenho varia com hardware e conteúdo.
Faça backups dos seus quadros. Não há sincronização automática entre aparelhos.

Licença MIT; MathJax sob Apache 2.0. Não exige conta no aplicativo.
'''

publish = f'''# Como disponibilizar o download

Estes arquivos estão prontos localmente. Nenhum envio ou publicação foi realizado.

## Recomendado: GitHub público + Releases

1. Entre no GitHub e crie um repositório público chamado `permuta-openboard`.
2. Extraia `{source_name}` e envie o conteúdo da pasta do projeto ao repositório.
   Inclua README.md, LICENSE e os fontes. Esse pacote já foi separado dos dados
   pessoais, da chave de assinatura, dos perfis de navegador e das ferramentas baixadas.
3. No repositório, abra Releases → Draft a new release.
4. Crie a tag `v{version}` e o título `Permuta Openboard {version}`.
5. Cole o conteúdo de NOTAS-DA-VERSAO.md na descrição.
6. Anexe estes arquivos como arquivos da release (Assets):
   - {windows_name}
   - {android_name}
   - {source_name}
   - SHA256SUMS.txt
7. Confira os anexos e publique com Publish release.
8. Na descrição do vídeo, coloque o link da release ou o endereço permanente
   da versão mais recente, neste formato (substitua SEU-USUARIO):
   `https://github.com/SEU-USUARIO/permuta-openboard/releases/latest`

Explique ao público: no Windows, baixe o ZIP próprio, extraia e abra o EXE;
no Android, baixe o APK. Os arquivos automáticos “Source code” do GitHub
são para quem quer o código; não são o programa Windows pronto.

Documentação oficial:
https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository

## Alternativa rápida: Google Drive

Envie esta pasta Compartilhar ao Drive. Em Compartilhar → Acesso geral,
selecione “Qualquer pessoa com o link” e função “Leitor”. Copie o link para
o vídeo. Teste o link sem estar conectado à sua conta antes de divulgá-lo.
O GitHub é mais apropriado para manter histórico, código e versões futuras.

Ajuda oficial: https://support.google.com/drive/answer/2494822?hl=pt-BR

## Próximas atualizações

Publique uma release nova com número maior, sem trocar silenciosamente
o arquivo de uma versão já divulgada. Gere novamente os pacotes e hashes.
Guarde Android/keystore em um backup PRIVADO: ela não está nesta pasta e é
necessária para assinar atualizações compatíveis com o APK oficial atual.
Não publique a pasta de trabalho inteira: dados/ contém seus quadros.

Os ZIPs e APK desta pasta já são os arquivos que você pode oferecer ao público.
'''

video = f'''Permuta Openboard — gratuito e de código aberto para Windows e Android.

DOWNLOADS: [COLE AQUI O LINK DA SUA RELEASE OU PASTA PÚBLICA]
CÓDIGO-FONTE: [COLE AQUI O LINK DO REPOSITÓRIO]

Windows: baixe {windows_name}, extraia todos os arquivos e abra Permuta Openboard.exe.
Android: baixe {android_name} no aparelho e instale o APK.

O app funciona localmente e não exige conta para escrever.
Licença MIT. Você pode usar, estudar, modificar e redistribuir mantendo a licença.
Seus quadros ficam no seu aparelho; use os backups .permuta para transferir
entre Windows e Android. Não existe sincronização automática.

Versão {version}, em desenvolvimento. Comentários sobre problemas e sugestões
são bem-vindos na página do projeto.
'''

def write(name, content):
    (OUT / name).write_text(content, encoding='utf-8-sig')

write('LEIA-ME-PRIMEIRO.txt', readme)
write('INSTALAR-ANDROID.txt', android_help)
write('COMO-PUBLICAR.md', publish)
write('NOTAS-DA-VERSAO.md', release_notes)
write('TEXTO-PARA-VIDEO.txt', video)
for name in ['LICENSE', 'LICENSE-MathJax.txt']:
    shutil.copy2(ROOT / name, OUT / name)

runtime = ['Permuta Openboard.exe', 'Abrir Permuta.cmd', 'Criar atalho.cmd',
           'app.js', 'index.html', 'style.css', 'geometry.js',
           'icone-permuta.ico', 'icone-permuta.png', 'LICENSE', 'LICENSE-MathJax.txt']
with zipfile.ZipFile(OUT / windows_name, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in runtime:
        z.write(ROOT / name, 'Permuta Openboard/' + name)
    z.writestr('Permuta Openboard/COMO USAR.txt', windows_help.encode('utf-8-sig'))

shutil.copy2(ROOT / 'Android/Permuta Openboard Android.apk', OUT / android_name)

source_files = [n for n in runtime if not n.endswith('.exe')]
source_files += ['Launcher.cs', 'Compilar.ps1', 'geometry-core.js', 'Recriar geometria.cjs',
                 'Preparar compartilhamento.py']
source_files += ['Android/' + name for name in [
    'AndroidManifest.xml', 'Compilar Android.cmd', 'Compilar Android.ps1',
    'Preparar ferramentas.ps1', 'Sincronizar web.cjs', 'Verificar APK.cjs',
    'Testar interface.cjs', 'LICENSE', 'LICENSE-MathJax.txt']]
for folder in ['vendor/mathjax-3.2.2', 'Android/src', 'Android/res', 'Android/web']:
    source_files += [p.relative_to(ROOT).as_posix() for p in (ROOT / folder).rglob('*') if p.is_file()]
source_files += [p.relative_to(ROOT).as_posix() for p in (ROOT / 'tests').glob('*.cjs')]
source_files += ['assets/floresta-halftone.png', 'assets/PROMPT-fundo.txt']
source_files = sorted(set(source_files))
source_prefix = f'Permuta-Openboard-Codigo-Fonte-{version}/'
ignore = '''dados/
Compartilhar/
Android/.tools/
Android/build/
Android/keystore/
tests/.browser-profile/
tests/.native/
*.apk
*.idsig
*.exe
*.zip
*.p12
*.jks
*.keystore
'''
with zipfile.ZipFile(OUT / source_name, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in source_files:
        z.write(ROOT / name, source_prefix + name)
    z.writestr(source_prefix + 'README.md', source_readme.encode('utf-8'))
    z.writestr(source_prefix + '.gitignore', ignore)
    z.writestr(source_prefix + 'Android/README.md', source_readme.encode('utf-8'))

hashes = []
for name in [windows_name, android_name, source_name]:
    hashes.append(hashlib.sha256((OUT / name).read_bytes()).hexdigest() + '  ' + name)
(OUT / 'SHA256SUMS.txt').write_text('\n'.join(hashes) + '\n', encoding='ascii')

# Inspect contents as well as names; archives are assembled with an explicit allowlist.
for name in [windows_name, source_name]:
    with zipfile.ZipFile(OUT / name) as z:
        assert z.testzip() is None, name
        for entry in z.namelist():
            parts = set(Path(entry).parts)
            assert not parts.intersection({'dados', 'keystore', '.tools', 'build', '.browser-profile', '.native'}), entry
            assert not entry.lower().endswith(('.p12', '.jks', '.keystore', '.dmp', '.lnk')), entry
        if name == windows_name:
            for file in runtime:
                assert z.read('Permuta Openboard/' + file) == (ROOT / file).read_bytes(), file
assert (OUT / android_name).read_bytes() == (ROOT / 'Android/Permuta Openboard Android.apk').read_bytes()
report = {'version': version, 'files': [], 'verification': 'CRC ZIPs, runtime byte match, APK byte match, explicit source allowlist; no user library or signing key'}
for name in [windows_name, android_name, source_name]:
    report['files'].append({'name': name, 'bytes': (OUT / name).stat().st_size, 'sha256': hashlib.sha256((OUT / name).read_bytes()).hexdigest()})
write('VERIFICACAO.json', json.dumps(report, ensure_ascii=False, indent=2))
print(json.dumps(report, ensure_ascii=False, indent=2))
