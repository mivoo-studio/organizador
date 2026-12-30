# Regravar PDF grande

- ok: o PDF de teste tem 6 páginas e a 3ª herda o tamanho da pasta
- ok: o original não mudou em nada
- ok: ordem nova, giro somado e tamanho herdado preservado — % pagina-5-fim larg 150 giro 0; % pagina-0-fim larg 100 giro 90; % pagina-3-fim larg 333 giro 270; % pagina-2-fim larg 333 giro 90; 
- ok: as páginas apagadas saíram mesmo do arquivo (não ficam escondidas)
- ok: só girar, sem mudar a ordem
- ok: contagem errada é recusada
- ok: página repetida é recusada
- ok: página que não existe é recusada
- ok: PDF de 360 MB regravado com 160 MB de memória liberada: 50 páginas na ordem certa — levou 1 s; saiu com 300 MB
- ok: o tamanho caiu na proporção das páginas apagadas
- ok: o rascunho em disco é apagado no fim — []
- ok: o original não mudou em nada
- ok: 3 fotos regravadas (a repetida uma vez só; a pequena fica como está) — trocadas 3, chamadas 3, fotos 5104 KB -> 1692 KB
- ok: avisa o andamento página a página — [1/4, 2/4, 3/4, 4/4]
- ok: o arquivo ficou bem menor — 5108 KB -> 1695 KB
- ok: a cópia abre, tem as 4 páginas e desenha igual à original (diferença média por cor, de 0 a 255) — 2.25
- ok: as fotos continuam com os mesmos pontos (1200 de largura) — 1200
- ok: PDF sem fotos: recusa com o motivo e não grava nada — nada
- ok: parar no meio não deixa arquivo — cancelado
- ok: A depois B: as 6 páginas de A na ordem delas e só então as 4 de B — 100 110 333g 333g 140 150 600 600 600 600 
- ok: B depois A: o grupo de B inteiro primeiro, sem misturar — 600 600 600 600 100 110 333g 333g 140 150 
- ok: os originais não mudaram em nada
- ok: a página junta desenha idêntica à do original
- ok: juntar grande (720 MB) com pouca memória: 126 páginas, grupos na ordem — levou 8 s
- ok: o rascunho em disco é apagado no fim — []

TOTAL ok 25 erros 0
