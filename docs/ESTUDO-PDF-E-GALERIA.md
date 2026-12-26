# Estudo de PDF e imagens — 0.1.100

Na biblioteca, **Novo quadro** e **Estudar PDF** ficam lado a lado. As capas distinguem quadro de escrita de estudo de PDF.

## Estudar PDF

Escolha um ou dois PDFs, com até **512 MB e 20.000 páginas por arquivo**. Dois documentos aparecem lado a lado. O leitor mantém os arquivos separados do salvamento frequente e carrega as páginas necessárias, com cache limitado. Arquivos grandes podem demorar para importar; o tempo depende do dispositivo e do conteúdo.

A leitura fica centralizada enquanto a largura cabe na tela. Ao ampliar além da área visível, permite arrasto horizontal limitado às bordas do PDF, inclusive com rascunho aberto. No computador, Shift+roda também move lateralmente. Há trilho para a rolagem vertical. O painel de páginas inicia aberto e pode ser recolhido; ele mostra miniaturas, favoritos e navegação por número. O cadeado inicia desligado para cada estudo. Ao ativá-lo, o zoom fica bloqueado e no Android a página se move somente com dois dedos. O marca-texto usa multiplicação para preservar o texto escuro do PDF; a escrita e a seleção ficam recortadas às páginas.

**Nota:** escolha Nota e indique um ponto da página. Arraste o cabeçalho da janela para movê-la, use as alças inferiores para redimensionar e o botão de tela cheia para expandir. Clique/toque no nome destacado para renomear. As ferramentas normais, incluindo exportação, configurações e camadas, ficam na barra horizontal rolável. O conteúdo é salvo automaticamente. Feche com ×; o marcador reabre a nota. Arraste o marcador para reposicioná-lo. No Android, segure o marcador; no computador, use o botão direito para editar, renomear, duplicar, mover ou apagar.

**Rascunho:** use o botão ao lado do PDF ou no painel. A janela abre no tamanho padrão e permite redimensionar. Fixar como nota devolve o PDF à visualização anterior ao rascunho e pede um ponto. Ao fixar, a nota fica fechada. Também é possível selecionar parte do conteúdo e usar Criar nota, preservando o restante do rascunho. A nota convertida herda o formato do rascunho.

A engrenagem do painel controla o formato de **novas** notas e rascunhos, além da cor RGB e opacidade da área externa às páginas. As mudanças são imediatas. Recomenda-se usar o mesmo formato nos dois; notas já criadas mantêm seus próprios formatos.

PDF/PNG exportam páginas ou a nota aberta. O backup .permuta preserva o PDF original, escrita, notas editáveis, rascunhos e favoritos. Para outros aplicativos, exporte PDF/PNG: os formatos proprietários desses aplicativos precisam ser exportados como PDF na origem.

## Inserir imagens

No Android, a mini galeria mostra **Recentes por padrão**, com rolagem. A engrenagem e Configurações → Arquivos e galeria permitem escolher uma pasta do dispositivo, um álbum visual da galeria ou toda a galeria. Há Voltar e × na escolha. O acesso às fotos depende da autorização do Android; com acesso parcial, aparecem somente as fotos autorizadas. Inserir do álbum abre explicitamente o seletor completo do aparelho.

No Windows, o seletor de arquivos do sistema permanece como padrão. A mini galeria de pasta é opcional no Edge/Chrome. No Linux, usa-se o seletor do navegador; a seleção persistente de pasta depende de suporte do navegador. A autorização de pasta é local ao aparelho e não acompanha backups.

## PDF e rascunho ao mesmo tempo

Com o rascunho aberto, toque/clique na área que deseja usar. As ferramentas da barra trabalham na área ativa. PDF e rascunho mantêm escrita, seleção, desfazer e zoom separados. A escrita e o redimensionamento não atravessam as áreas. Para mover uma seleção do rascunho ao PDF, arraste pela divisória roxa, avance pelo menos 56 pixels da interface e mantenha por cerca de 0,18 segundo; solte sobre uma página quando aparecer “Solte para mover ao PDF”. O cadeado de ferramentas impede a passagem. Desfazer/refazer trata a transferência como uma operação nas duas áreas. Copiar e Colar continua disponível.

Na faixa cinza acima do PDF, no canto superior direito, há dois cadeados, inicialmente desligados:

- **Navegação:** bloqueia totalmente o arrasto e o zoom do PDF, inclusive com dois dedos. A escrita continua permitida.
- **Ferramentas:** bloqueia a edição do PDF, incluindo colar e desfazer. A navegação continua permitida se o outro cadeado estiver aberto.

O PDF aceita zoom por pinça no Android. No Windows/Linux, use Ctrl+roda ou os botões de zoom; a roda sem Ctrl rola o documento. O rascunho conserva seu próprio zoom.

A engrenagem do painel Estudo PDF inclui **Movimento do PDF**, com sensibilidade, inércia e intensidade independentes. Os valores iniciais seguem os quadros (1,5×, inércia ligada e intensidade 35% nas novas instalações). Alterar os valores do PDF não altera os quadros e vice-versa. O cálculo do gesto e da desaceleração é o mesmo do motor normal.

O botão **?** na parte inferior da tela inicial abre um resumo curto da versão instalada. Ele tem um pequeno indicador até a leitura e funciona sem consultar as notas do GitHub.
