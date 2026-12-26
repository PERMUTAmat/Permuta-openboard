# Validação 0.1.102 — exportação de estudo PDF

Implementação compartilhada entre Windows, Android e Linux.

- Botão Notas com as mesmas dimensões e alinhamento de Rascunho; fechamento da lista maior.
- Desfazer/refazer geral segue a ordem das ações de PDF, notas e rascunhos. Botões dentro do quadro lateral afetam só esse quadro.
- Exportação: Escolher onde salvar, Incluir notas clicáveis e Incluir rascunhos começam desmarcados. Sem marcar, o PDF não recebe notas extras.
- Notas/rascunhos incluídos viram páginas extras com links PDF padrão GoTo, sem depender do Permuta para abrir. Cada página extra tem Voltar ao PDF. Exportar Página atual inclui somente anexos ligados à página escolhida.
- Quadros pessoais originais não são alterados durante a geração.
- Escolha explícita do arquivo usa o seletor do navegador quando disponível em Windows/Linux; se indisponível, o app informa que será usado o download do navegador. Android mantém o seletor nativo de destino.

Testes: study-split (Windows e pacote Android real com ponte simulada), study-v4, pdf-large (2.005 páginas) e interoperability. Os PDFs gerados foram reabertos no PDF.js: contagem de páginas, anotações clicáveis e destinos de ida/volta válidos; sem notas por padrão. Escrita no destino escolhido testada com seletor simulado. Histórico testado intercalando PDF e quadro lateral e com refazer nos dois escopos. Testes não substituem a verificação de todos os leitores externos existentes.

Pacote Linux usa os mesmos arquivos da interface/motor, com o servidor local Linux. Sem publicação no GitHub.

Conferência física adicional: restauração de aba PDF de 835 páginas no Samsung após instalação; corrigida a inicialização quando a aba era restaurada antes dos módulos PDF. Página original voltou a renderizar sem exigir navegação.
