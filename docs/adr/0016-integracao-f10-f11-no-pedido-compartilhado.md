# ADR 0016 — F10 e F11 sobre o pedido compartilhado

A F10 (pedido com cupom e cálculo do total) e a F11 (fila de preparo e prazo prometido) precisam do
mesmo pedido que a F4 cria, a F1 baixa e a F2 despacha. Criar um segundo pedido, ou uma segunda tela
de pedido do cliente, duplicaria estados e deixaria cada funcionalidade com uma versão diferente da
mesma história.

## Decisão

1. **Um pedido, uma tela.** O cliente continua em **Meu pedido**, da F4. O
   `PedidoClienteServicoAplicacao` chama o `PedidoComCupomServicoAplicacao` antes de gravar o envio:
   montagem com o preço do momento (F10 RN 2), ficha técnica (F1 RN 2), configuração de preparo e prazo
   prometido (F11 RN 2 e RN 3), cupom (F10 RN 3) e total (F10 RN 4). Se alguma regra recusar, nada é
   gravado e o rascunho continua editável. Depois do registro da F4, a mesma transação grava o uso do
   cupom, os valores, os preços dos itens, o prazo e os itens de preparo.
2. **Estado no registro compartilhado.** A tabela `pedido` continua sendo a fonte do estado. A
   `pedido_transicao` grava toda mudança de estado, venha de qual fluxo vier, com data, hora e motivo
   (F10 RN 5). A F11 lê enviado, em preparo e concluído dessas transições e grava só o que é dela: prazo,
   itens prontos e alertas.
3. **Preparo pela F1.** Iniciar o preparo na fila da F11 aciona a mesma baixa da tela **Preparo do
   pedido**, e o último item pronto conclui pela F1, que encaminha a entrega à F2.
4. **Decorator para liberar o cupom.** `PreparoQueLiberaOCupom` estende o `PreparoServicoAplicacao`
   da F1 e libera o uso do cupom na recusa da baixa e no cancelamento com devolução (F10 RN 6). O
   composition root registra essa versão no lugar da original; a F1 não muda.
5. **Coordenada pela região.** Não há geocodificação. A coordenada da entrega é o centro da zona
   ativa com o mesmo nome da região informada na F4. Com ela, a F10 escolhe a zona e estima a taxa, e a
   F2 cria a entrega quando o pedido é concluído. Região sem zona de mesmo nome segue o fluxo da F4 sem
   taxa estimada, e a taxa sai no despacho. Endereço localizado fora das zonas da unidade é recusado
   com `nenhuma zona atende o endereço`.

## Consequências

- O **valor do pedido** (subtotal − desconto) passa a ocupar a coluna `valor`, que a F2 já usava para
  isentar a taxa. O total exibido no envio usa a taxa estimada; o total final usa a taxa gravada no
  despacho.
- Retirada na unidade não tem endereço, taxa nem entrega. A região continua obrigatória porque a F4
  escolhe a unidade por ela.
- Os pedidos da F4 anteriores à F10 aparecem sem valores detalhados; o seed V916 coloca os pedidos
  enviados de demonstração na fila de preparo.
- Um produto sem ficha técnica ou sem configuração de preparo deixa de ser aceito no envio, em vez de
  falhar só na baixa.
