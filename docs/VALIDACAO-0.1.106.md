# Validação 0.1.106

Correções de prévia imediata no PDF, edição de formas, independência da caneta, posicionamento dos menus, fundos e exportação com páginas originais.

Testes automatizados no navegador Windows e no bundle Android: quadro, PDF, PDF com rascunho, nota, edição inicial, marca-texto retangular/livre, imagens, textos e LaTeX, camadas, redimensionamento sem quadro vazio, cache de fundos. Exportação verificada com texto pesquisável, recorte, rotações e marca-texto multiplicado.

Linux validado pelo pipeline antes da publicação. Desempenho real depende do aparelho e documento.

Conferência adicional no Samsung SM-X520: falha de mistura multiply com recorte no canvas acelerado reproduzida. Composição intermediária limitada à região visível corrigiu o grifo; evento nativo de caneta confirmado por leitura de pixels. Traços temporários removidos. Teste automatizado simula esse defeito do WebView.
