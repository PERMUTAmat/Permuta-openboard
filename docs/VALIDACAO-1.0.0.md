# Validacao da versao 1.0.0

Versao aprovada pelo mantenedor em uso no PC/tablet. Regressoes automatizadas da rodada final: 22/22 passaram nos bundles Windows e Android, incluindo escrita, laser, selecao/arraste, rascunhos/notas, PDF, fundos e controles de geometria.

A rodada anterior teve um timeout isolado no caso object-drag Android; a rodada completa seguinte passou, incluindo esse caso. Testes de navegador nao medem FPS fisico nem latencia optica. Nao garantem compatibilidade com todo aparelho.

Mantida a publicacao imutavel da imagem de tinta e configuracao nativa adaptive:true, skipIdle:true, clearHidden:false. A renumeracao para 1.0.0 e as notas da atualizacao nao alteram o motor de desenho. Android recompilado com as mesmas dependencias e assinatura; pacotes usam lista explicita sem bibliotecas pessoais ou chaves.

Fundos agora usam espacamento do mundo escalado pelo zoom, com tile pequeno reutilizado; removida a normalizacao que causava saltos. Configuracoes Geometria incluem controles correspondentes ao menu Formas sem modificar a cor/espessura da caneta. Textos visiveis padronizados para caneta.

Linux compartilha os arquivos de interface; verificacoes do inicializador e regressao em Linux sao executadas pelo workflow. Nao houve teste fisico com caneta num computador Linux local nesta rodada.
