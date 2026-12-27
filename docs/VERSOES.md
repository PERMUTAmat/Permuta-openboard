# Versões estáveis e beta

## Marco 1.0

A versão 1.0.0 marca a consolidação das funções principais: escrita, quadros, geometria e estudo de PDF com notas e rascunhos. O marco foi aprovado pelo mantenedor após testes no PC e tablet. Ele não significa que todos os dispositivos foram testados nem que não existirão bugs.

Usamos `MAIOR.MENOR.CORREÇÃO`: correções compatíveis podem gerar 1.0.1; novas funções compatíveis, 1.1.0; mudanças que exijam migração incompatível serão documentadas numa versão maior. As versões antigas 0.1.x permanecem no histórico.

## Canais

- **Estável:** GitHub Release com tag `vX.Y.Z`, sem marca de pré-lançamento, indicada como Latest. O verificador do app consulta esse canal.
- **Beta:** tag `vX.Y.Z-beta.N`, marcada Pre-release. Uso voluntário; faça backup antes. Não é oferecida automaticamente como estável.
- **Em desenvolvimento:** código em main; não garante uma versão empacotada e validada.

Não apagamos releases anteriores para anunciar uma nova. Cada release deve ter um resumo, requisitos, downloads por plataforma e SHA-256. O changelog apresenta o resultado para quem usa o app; relatórios técnicos registram verificações e limitações.

## Antes de publicar

1. Confirmar versão interna, manifesto Android e número dos pacotes.
2. Executar regressões de escrita, laser, objetos, PDF e fundos; registrar falhas e limites.
3. Validar no Windows e Android com dados preservados. Executar as verificações Linux disponíveis, distinguindo testes automatizados de uso com caneta em aparelho real.
4. Aprovação do mantenedor, conferência de APK/pacotes e exclusão de bibliotecas pessoais e chaves privadas.
5. Publicar notas e downloads. Manter o histórico e acompanhar problemas reportados.
