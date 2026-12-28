# Validação 1.1.0

- Mantenedor conferiu a versão e autorizou publicação.
- 32/32 regressões passaram nos bundles Windows/Android, incluindo escrita longa, laser, PDF/notas/rascunhos, movimentação, Reels, novos padrões de criação e referência Windows.
- 126 combinações de padrão/zoom/DPR/fundo claro-escuro equivalentes ao renderer vetorial. Tablet real: 14 combinações e papel separado da prévia de pinça nos modos infinito, A4 e Reels.
- Geometria/pressão/amostras, quiet scheduler e handoff nativo preservados. classes.dex idêntico à base aprovada.
- 4/4 testes do inicializador/empacotamento Linux passaram localmente no Python Windows; workflow de publicação executa novamente as regressões em Linux real antes de liberar downloads. Não houve teste manual de caneta em computador Linux.
- Testes de navegador não medem latência óptica nem comprovam ausência de bugs em todos os aparelhos.
- Pacotes por lista explícita, sem dados pessoais, chaves de assinatura e backups privados.
- Android mantém versionCode 112 nesta distribuição direta de APK, para preservar a reinstalação da base oficial exata quando necessária. A versão pública e o verificador de atualização usam versionName 1.1.0. Não é uma publicação na Play Store.
