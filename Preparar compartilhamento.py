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

## Estudo de PDF e melhorias de navegação

- Arrasto horizontal limitado ao PDF ampliado, com ou sem rascunho; Shift+roda no computador.
- Prévia rápida e pré-carregamento das páginas próximas; cache distribuído entre as páginas visíveis para evitar recarregamentos contínuos em zoom alto.
- Passagem de seleções do rascunho ao PDF com divisória roxa e resistência; bloqueio por cadeado e desfazer/refazer nas duas áreas.
- Controles alinhados à página na faixa externa. Botão ? na tela inicial resume as novidades da versão instalada.

## PDF e rascunho com navegação independente

- Mesmos cálculos de sensibilidade/inércia dos quadros; ajustes próprios em Movimento do PDF.
- Escrever, grifar e dar zoom no PDF com o rascunho aberto, mantendo conteúdo, seleção, zoom e histórico separados.
- Dois cadeados exclusivos: bloquear navegação ou edição do PDF, ambos inicialmente desligados.
- Copiar/colar entre as áreas, sem arrastar objetos de uma para outra; preservação da visualização normal ao salvar.
- Windows/Linux com mouse, roda e Ctrl+roda; Android com eventos de caneta e pinça.

## Estudo de PDF, notas e galeria

- Leitura parcial de PDFs grandes corrigida no Android, carregamento por demanda, worker PDF separado e reutilização das miniaturas sem invalidar a página inteira.
- Notas móveis, redimensionáveis, com tela cheia, nome editável e ferramentas normais. Fixar rascunho preserva o zoom anterior e não abre a nota automaticamente.
- Formatos aplicados imediatamente a novas notas/rascunhos; conversão herda o formato do rascunho. Marcadores permitem mover, duplicar e apagar.
- Marca-texto preserva o texto do PDF. Escrita e seleção ficam dentro das páginas; cor RGB/opacidade externa configurável.
- Android abre Recentes por padrão; álbuns mostram capas, com Voltar e fechar. Windows conserva o seletor nativo.
- Ações Novo quadro e Estudar PDF agrupadas; versões compartilham o mesmo motor.

- Mini galeria limitada à pasta autorizada, com configuração própria e acesso explícito à galeria do aparelho. No Windows, o seletor do sistema continua como padrão.
- Novo modo Estudar PDF na tela inicial: um ou dois documentos lado a lado, notas ancoradas, rascunhos convertidos em notas, favoritos e painel recolhível.
- PDFs com até 20.000 páginas por arquivo, limite de 512 MB, renderizados sob demanda. Miniaturas e imagens têm cache limitado.
- Notas usam as ferramentas normais, salvamento automático e exportação. Rascunho permite rolar o PDF ao lado e fixar seu conteúdo em uma posição.
- Correção dos vértices e da escala linear de PDFs inseridos como objetos.


- Desfazer/refazer por dois dedos em toda a tela do quadro, sem depender da distância do último traço.
- Correção de etapas vazias de seleção que podiam consumir o desfazer.
- Novas instalações: atalhos desmarcados e reconhecimento de formas ligado; preferências existentes são preservadas.

- Correção do apagamento temporário quando o botão da caneta já estava pressionado antes do contato da ponta.
- Reconhecimento nativo de dois dedos no Android, com tolerância a pequenos desvios e sem duplicar a ação do navegador.
- Windows mostra opções de caneta, mouse e teclado; gestos com os dedos ficam apenas no Android.

- Correção do botão lateral da caneta durante hover, borracha temporária e contatos repetidos.
- Ações independentes de um/dois cliques: ferramenta fixa ou alternância entre duas ferramentas.
- Atalhos configuráveis de mouse e gravação de teclado no Windows.
- Toque com dois dedos mais tolerante, separado de pinça e arrasto.

- Importação offline de PDFs e imagens; recebimento de arquivos via Abrir/Compartilhar no Android.
- Nova aba Atalhos: botão da caneta configurável, borracha temporária e roda de ferramentas por dois cliques. Novas opções desativadas por padrão.
- Fundo de árvores com opacidade aumentada em 10% em relação ao valor anterior.
- Para outros apps, use PDF/PNG; arquivos proprietários precisam ser exportados como PDF na origem.

- Preparação para lançamento: testes ampliados de compatibilidade, interface, salvamento e exportação.
- Roda de cores com bordas suaves, indicador refinado e brilho de 0% a 100%.
- Consulte VALIDACAO-LANCAMENTO.md no repositório para o alcance real dos testes.

- Forma pronta Hexágono regular: seis lados iguais e ângulos de 120°, independentemente da área arrastada.

- Retas levemente tortas têm prioridade sobre o reconhecimento de curvas; curvas bem definidas continuam preservadas.

Aplicativo gratuito e de código aberto para escrita à mão, matemática e geometria.

- Windows: ZIP portátil; extraia e abra Permuta Openboard.exe.
- Android: instale o APK, sem precisar de um computador ligado.
- Canetas, marca-texto livre/retangular, borracha, laços e ponteiro laser.
- Formas editáveis, reconhecimento por espera e polígonos por ângulos ou regulares.
- Imagens, texto/LaTeX offline, camadas e múltiplos quadros abertos.
- Copiar/colar objetos e grupos de escrita; estilos, rotação de qualquer seleção e mover para camada.
- Quadros locais com importação/exportação de backups .permuta.

## Novidades desta versão

- Biblioteca com painel lateral recolhível, busca, categorias, fixados e pastas com contagem de quadros.
- Menu de ações para copiar, fixar, mover e exportar; lixeira com restauração e exclusão definitiva confirmada.
- Pastas e lixeira preservadas no salvamento e nos backups; importação remapeia identificadores sem alterar os quadros existentes.

- Exportar compacto, apenas com ícone, liberando espaço para o botão de construção de triângulos e polígonos no cabeçalho.

- Orientação e rolagem de folhas ficam desativadas e esmaecidas na tela infinita, habilitando automaticamente ao escolher um formato de página.

- Novos quadros vêm com nome automático Sem título, Sem título 1, Sem título 2...; não é necessário digitar nem abrir o teclado para criar.

- Transição de páginas sem apagar a prévia da rolagem; fundo da folha desenhado separadamente e miniaturas existentes preservadas ao adicionar páginas.

- Texto: toque do dedo seleciona/move, mas somente a caneta abre o editor no tablet.
- Folhas contínuas com próxima página em branco, rolagem vertical ou horizontal e miniaturas laterais; exportar PDF/PNG ou excluir uma página com desfazer.

- Prévia por composição durante zoom por pinça no Android, com redesenho vetorial ao soltar; botão Exportar maior e identificado por texto.
- Correção específica de arrasto da fórmula LaTeX, código e alça de mover, com bloqueio da rolagem nativa e captura de ponteiro.

- Arrasto direto das caixas de texto com caneta, dedo e mouse; formatos A4, A5, Carta e quadrado com múltiplas folhas, mantendo tela infinita como padrão.
- Exportação de páginas em PDF e PNG, incluindo conteúdo infinito em uma página ou dividido em A4; ângulos maiores com contraste automático.

- Dez novos sólidos: esfera, semiesfera, tetraedro, pirâmide quadrangular, troncos de cone/pirâmide, prismas triangular/pentagonal/hexagonal e octaedro, com arestas ocultas tracejadas e estilo editável.

- Reconhecimento de curvas mais tolerante a tremores, inclinações e sentido do desenho; ajuste suavizado de parábolas e ondas.

- Criação e edição de quadros usam roda de cores, RGB e hexadecimal no lugar do seletor nativo; cancelar preserva o formulário e a cor da caneta.
- Roda de cores mais luminosa, com intensidade independente e fundo em cache para arrasto fluido.

- Corrige nomes duplicados de camadas e evita repetir nomes ao criar, renomear ou mover para nova camada, sem alterar objetos ou IDs.
- Apenas uma ponta aparece selecionada em cada ferramenta, mesmo quando duas ou três posições têm a mesma espessura.

- Exceção para círculos: proporção permanece ligada na seleção inicial; pode ser desmarcada manualmente para transformar em elipse.

- Formas desenhadas/reconhecidas: proporção desligada na seleção automática logo após soltar a caneta; ligada ao selecionar novamente.
- Botão de proporção com setas na barra principal da seleção, sem abrir Mais; funciona também para texto e imagens.

- Paletas rápidas independentes para caneta, marca-texto e laser, com cinco cores personalizáveis e seleção lembrada por ferramenta.
- Preserva a paleta existente como paleta da caneta e grava corretamente a última cor usada pelo marca-texto.

- Circunferência: Proporção marcada por padrão; ao desmarcar, as quatro alças permitem transformar em elipse com eixos independentes. Marcar novamente preserva a proporção atual.

- Correção do reconhecimento de curvas: aceita parábolas parciais e traços rápidos/assimétricos; limiar calculado no tamanho visível para funcionar em zoom alto.
- Reconhecimento de curvas independente de formas comuns; teste cobre a espera real de 1 segundo e a confirmação sem voltar ao traço original.

- Texto comum e LaTeX: Proporção ativada por padrão, com deformação independente em largura e altura ao desmarcar.
- Reconhecimento por espera de parábolas e ondas de seno/cosseno, com opção em Formas e Configurações. Parábolas possuem três pontos de ajuste.

- Mover objetos para outra camada mantém a camada de origem ativa no Windows, Android e Linux.
- Android: toque edita texto com a ferramenta Texto; arrasto move, e seleção pelo dedo permite mover/ampliar também com a caneta.
- Alças de textos comuns e LaTeX ampliam o conteúdo proporcionalmente, mantendo o canto oposto fixo; área de toque maior nas alças do editor.

- Android: galeria compacta ordenada dos arquivos mais novos para os antigos, com rolagem e carregamento progressivo; título e botão de álbum permanecem fixos.
- Miniaturas de 512 pixels em PNG, sem recorte das bordas, carregadas conforme necessário.

- Android: painel compacto com nove imagens recentes e opção Inserir do álbum para abrir a galeria completa; acesso às recentes depende da permissão de fotos.

- Android: recorte ajustável de uma área do quadro, com cancelar/confirmar e inserção como imagem com proporção, alças e rotação; substitui a mão no cabeçalho.
- Marca-texto com pontas chata e arredondada e três tamanhos próprios salvos, independentes da caneta.
- Ícones de marca-texto e laço redesenhados conforme a referência visual.

- Laço mantém imagem e escrita no mesmo grupo ao redimensionar; Ctrl+T preserva todos os tipos de objetos selecionados.
- Imagens no Windows oferecem alças de ampliação imediatamente, sem exigir Ctrl+T; clique individual mantém edição independente.

- Régua translúcida móvel, rotação contínua por graus e traço guiado pelas duas bordas; ícones redesenhados.
- Marca-texto livre e retangular sobre imagens de papel branco preserva letras escuras; opacidade até 100%.

- Ampliação proporcional de toda a seleção, incluindo forma/marca-texto e escrita interna; alças também para traços individuais.
- Marca-texto selecionado pode ser movido com a caneta mesmo com a ferramenta ativa.
- Opção padrão de marca-texto abaixo da escrita e das formas, mantendo-o acima das imagens e respeitando a ordem das camadas.
- Barra de seleção compacta e ancorada ao objeto, oculta durante movimento; tamanho, rotação e proporção em Mais.
- A opção preta da paleta de criação/edição dos quadros agora usa preto absoluto (#000000).
- Arrasto direto dos controles por eventos de caneta/dedo/mouse, sem esperar pelo controle nativo; captura da ponta e atualização contínua fora da faixa.
- Controles deslizantes sem reconstrução de menus durante o arrasto; gravação adiada até soltar e redimensionamento por quadro de animação.
- Desfazer e Refazer agem no primeiro toque e aceitam toques rápidos consecutivos.
- Nova caneta Pintura suave; tinteiro e caligrafia com pressão progressiva e pontas afinadas.
- Traços antigos preservados; renderização incremental e prévias dos novos tipos.
- Camada ativa destacada com verde mais visível, faixa lateral e nome em negrito.
- Pausa breve com o dedo apoiado cancela o impulso; filtro de tremor e proteção contra saltos após travadas.
- Inércia com direção estável, sem impulso em microarrastos ou ricochete ao soltar.
- Configurações aplicadas e salvas automaticamente ao alterar, sem botão Salvar.
- Arrasto com inércia ativado por padrão em 35%, com intensidade regulável.
- Controles deslizantes de opacidade nas configurações.
- Novos triângulos e polígonos com Proporção ligada por padrão e opção de desligar.
- Ajustes disponíveis no Windows, Android e Linux.

## Correção de imagens incluída

No Android, imagens já selecionadas podem ser movidas, redimensionadas e
rotacionadas com a S Pen mesmo com outra ferramenta ativa. Imagens sem
seleção continuam permitindo escrita por cima.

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
for name in ['LICENSE', 'LICENSE-MathJax.txt','LICENSE-PDFLib.txt']:
    shutil.copy2(ROOT / name, OUT / name)

runtime = ['Permuta Openboard.exe', 'Abrir Permuta.cmd', 'Criar atalho.cmd',
           'library-save.js', 'app.js', 'index.html', 'style.css', 'geometry.js', 'update-check.js','file-gallery.js','pdf-study.js','pdf-split.js','pdf-pages.js','pdf-sources.js',
           'icone-permuta.ico', 'icone-permuta.png', 'LICENSE', 'LICENSE-MathJax.txt','LICENSE-PDFLib.txt']
with zipfile.ZipFile(OUT / windows_name, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in runtime:
        z.write(ROOT / name, 'Permuta Openboard/' + name)
    for pdf_asset in (ROOT / 'vendor/pdfjs').rglob('*'):
        if pdf_asset.is_file(): z.write(pdf_asset, 'Permuta Openboard/pdfjs/' + pdf_asset.relative_to(ROOT/'vendor/pdfjs').as_posix())
    z.writestr('Permuta Openboard/COMO USAR.txt', windows_help.encode('utf-8-sig'))

shutil.copy2(ROOT / 'Android/Permuta Openboard Android.apk', OUT / android_name)

source_files = [n for n in runtime if not n.endswith('.exe')]
source_files += ['Launcher.cs', 'Compilar.ps1', 'geometry-core.js', 'Recriar geometria.cjs',
                 'Preparar compartilhamento.py', 'VALIDACAO-LANCAMENTO.md']
source_files += ['Android/' + name for name in [
    'AndroidManifest.xml', 'Compilar Android.cmd', 'Compilar Android.ps1',
    'Preparar ferramentas.ps1', 'Sincronizar web.cjs', 'Verificar APK.cjs',
    'Testar interface.cjs', 'LICENSE', 'LICENSE-MathJax.txt']]
for folder in ['vendor/mathjax-3.2.2', 'vendor/pdfjs','vendor/pdf-lib', 'Android/src', 'Android/res', 'Android/web', 'Linux']:
    source_files += [p.relative_to(ROOT).as_posix() for p in (ROOT / folder).rglob('*') if p.is_file() and '__pycache__' not in p.parts and p.suffix!='.pyc']
source_files += [p.relative_to(ROOT).as_posix() for p in (ROOT / 'tests').glob('*.cjs')]
source_files += ['README.md','CHANGELOG.md','docs/DOWNLOAD.md','docs/VERSOES.md','docs/DESENVOLVIMENTO.md','docs/VALIDACAO-1.0.0.md','docs/VALIDACAO-1.1.0.md','docs/NOTAS-1.1.0.md','docs/NOTAS-1.2.0.md','docs/images/apresentacao.svg']
source_files += ['assets/floresta-halftone.png', 'assets/PROMPT-fundo.txt', 'tests/linux-launcher.test.py']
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
    # README.md included from the public project presentation.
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
