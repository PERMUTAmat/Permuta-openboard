# Permuta Openboard 0.1.38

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
