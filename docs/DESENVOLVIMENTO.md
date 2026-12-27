# Desenvolvimento

O código da interface e do desenho é compartilhado. Windows usa Launcher.cs; Android usa WebView e apresentação nativa de tinta; Linux usa o inicializador Python.

- Windows: execute Compilar.ps1 com o compilador C# do .NET Framework disponível.
- Linux: veja Linux/LEIA-ME.txt e execute `python3 tests/linux-launcher.test.py`.
- Android: JDK 17/21, ferramentas preparadas por Android/Preparar ferramentas.ps1. O apresentador nativo utiliza dependências AndroidX Ink: forneça o manifesto de dependências ao parâmetro InkDependencies de Android/Compilar Android.ps1. A chave oficial não é distribuída; uma assinatura diferente não atualiza a instalação oficial.
- Navegador: `node tests/run-critical-regressions.cjs --bundle=both` com Chrome/Edge disponível. Os testes usam biblioteca sintética; não execute experiências sobre dados pessoais.

Preserve a geometria e o handoff da tinta nativa: configuração validada adaptive:true, skipIdle:true, clearHidden:false. Nunca publique um bitmap mutável que possa ser reusado antes do consumo pelo renderizador. Mudanças nativas também exigem escrita física contínua, traços curtos e movimento logo após levantar a caneta.

Não inclua dados/, perfis de navegador, keystores, caches de build ou backups privados em commits e pacotes.
