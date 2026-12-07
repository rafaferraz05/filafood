# ADR 0015 — Proxy de proteção na F5

O gestor mantém os funcionários da unidade associada ao seu perfil. A unidade informada pela tela
pode ficar desatualizada quando outra aba muda o perfil da sessão. A verificação precisa ocorrer no
servidor a cada consulta e comando.

`FuncionariosRota` chama a interface `GestaoDeFuncionarios`. A implementação entregue à tela é
`FuncionarioProxy`, que compara a unidade da operação com a obtida pela porta `UnidadeDoGestor`.
Se forem iguais, encaminha a chamada para `FuncionarioServicoAplicacao`. O repositório também
busca cada funcionário pelo par formado pela unidade e pelo ID do funcionário. Assim, conhecer o
ID de um cadastro de outra unidade não dá acesso a ele.

O seletor da tela alterna perfis de demonstração e grava a unidade na sessão Vaadin. Segue o modelo
sem login proposto no [ADR 0006](0006-perfil-sem-login.md). Um ambiente com autenticação pode
fornecer a unidade do gestor pela mesma porta, usando o vínculo da conta autenticada.

O teste `e2e/tests/f5.spec.ts` abre uma edição em Boa Viagem, troca a unidade para Centro em outra
aba, tenta salvar a edição antiga e verifica se o cadastro original foi preservado. O Proxy aqui
controla acesso. A discussão sobre cache de fichas do [ADR 0010](0010-padroes-de-projeto-em-f1.md)
continua valendo para aquele caso.
