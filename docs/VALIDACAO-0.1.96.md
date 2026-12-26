# Validação local — 0.1.96

- Suítes novas: `--private-gallery`, `--pdf-study`, `--pdf-large` em `tests/browser-check.cjs`.
- PDF sintético de 2.005 páginas: importação pelo fluxo normal, encaminhamento ao modo estudo, navegação à última página, conteúdo renderizado/exportável, nota ancorada, backup validado e cache de bitmaps limitado. O painel cria no máximo 12 linhas de miniaturas por janela de rolagem.
- Estudo: dois PDFs lado a lado, isolamento do papel e da escrita, escrita com evento de caneta, desfazer/refazer, nota ancorada, retorno/reabertura, redimensionamento da janela por evento de toque, exportação, rascunho convertido em nota após confirmação de posição, PDF rolável ao lado, cadeado, favoritos, painel recolhível e rejeição de modelo inválido.
- PDF solto: apenas a primeira página fica selecionada ao inserir várias; o controle de escala usa a referência do início de cada arrasto, evitando multiplicação acumulada.
- Galeria: Windows mantém o seletor padrão; nenhuma imagem aparece antes de escolher uma pasta; o bridge de pasta é independente da listagem de imagens recentes; formatos, paginação, rolagem, engrenagem, configurações e acesso explícito à galeria completa foram verificados.
- Windows: executável recompilado; servidor real respondeu 200 para os três módulos novos. O app.js servido foi usado nas suítes novas e nas regressões de LaTeX, opacidade e primeira seleção.
- Samsung SM-X520: atualização por cima da versão anterior; pasta Documents/Permuta-Teste autorizada pelo seletor nativo, somente seus três arquivos apareceram. PDF sintético de 2.005 páginas importado, nota criada no aparelho, escrita por evento de caneta injetado via ADB e navegação ao número 2.005. Isso não substitui medição com caneta física.
- Regressões executadas: seleção conjunta de imagem/traços, seleção de formas/traços, painel de seleção, texto, LaTeX, opacidades, preenchimento na primeira seleção, camadas Android, imagem Android, cadeado, pinça, controles deslizantes e importação/exportação PDF. O pacote web Android também executou as suítes novas de estudo e PDF grande.

Os resultados usam PDFs sintéticos, não uma amostra de todos os documentos reais, tablets e canetas. O tempo e a memória de documentos complexos dependem do conteúdo e do aparelho. Não há garantia de ausência de bugs. A publicação GitHub não é parte desta validação local.
