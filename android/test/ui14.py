# 0.41: lista por categoria (marcar todos, opções do arquivo), Compartilhar e Galeria sempre no início
import sys,json
from playwright.sync_api import sync_playwright
U=sys.argv[1]
MOCK = """
window.__log=[];const L=(...a)=>{window.__log.push(a)};
const MAPA={cats:[{id:'videos',total:74e9,qtd:2,arqs:[{c:'Movies/festa.mp4',t:2.1e9},{c:'Movies/outro.mp4',t:9e8}]},{id:'zip',total:4e9,qtd:3,arqs:[{c:'Download/a.zip',t:4e9},{c:'Download/b.zip',t:3e9},{c:'solto.zip',t:1e9}]},{id:'imagens',total:1,qtd:0,arqs:[]},{id:'docs',total:1,qtd:0,arqs:[]},{id:'audio',total:1,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:1,qtd:0,arqs:[]}],soma:80e9};
const PASTAS={'Docs':[['b.pdf',0,5e6,1e12,0],['a.pdf',0,7e6,1e12,0],['x.zip',0,1e6,1e12,0]],'Download':[['Sub',1,0,1e12,2],['a.zip',0,4e9,1e12,0],['b.zip',0,3e9,1e12,0]],'':[['Download',1,0,1e12,3],['solto.zip',0,1e9,1e12,0]]};
const GAL=[['DCIM/Camera/f1.jpg',1e6,1e12,0],['DCIM/Camera/f2.jpg',1e6,1e12,0],['Pictures/Zap/z1.jpg',1e6,1e12,0],['DCIM/Novo/livro b.pdf',3e8,1e12,3],['DCIM/Novo/livro a.pdf',7e8,1e12,3],['DCIM/Novo/nota.txt',1e3,1e12,3]];
window.GALX=GAL;
window.App=new Proxy({temAcesso:()=>true,espaco:()=>JSON.stringify({total:256e9,livre:74e9}),
 iniciar:k=>setTimeout(()=>chegou(k),30),pegar:k=>JSON.stringify(k==='mapa'?MAPA:k==='galeria'?{itens:GAL}:k==='pasta'?window.__pasta:k==='busca'?window.__b:{}),
 listarPasta:r=>{window.__pasta={rel:r,itens:PASTAS[r]||[]};setTimeout(()=>chegou('pasta'),30)},
 listarGaleria:()=>setTimeout(()=>chegou('galeria'),30),
 galPdfContar:j=>JSON.stringify(JSON.parse(j).map(i=>i===4?261:130)),galJuntarPdfs:j=>{L('galJuntarPdfs',j);return true},buscarExt:(r,e)=>{L('buscarExt',r,e);window.__b={ext:e,rel:r,itens:[['Docs/b.pdf',5e6,1e12],['Docs/a.pdf',7e6,1e12],['Download/Sub/z.pdf',1e6,1e12]],cortou:false};setTimeout(()=>chegou('busca'),40)},
 subpastas:r=>{const m={'':['DCIM','Download','Pictures'],DCIM:['Camera','Novo'],Pictures:['Zap']}[r]||[];return JSON.stringify({pastas:m,qtd:m.map((x,i)=>i+2)})},novaPastaEm:(r,n)=>{L('novaPastaEm',r,n);return JSON.stringify({rel:r+'/'+n})},
 galMover:(j,d,n)=>{L('galMover',j,d,n)},
 pdfContar:j=>JSON.stringify(JSON.parse(j).map(i=>i===1?261:130)),juntarPdfs:j=>{L('juntarPdfs',j);return true},
 compartilhar:i=>{L('compartilhar',i);return true},galCompartilhar:i=>{L('galCompartilhar',i);return true},
 dados:()=>'',guardar:()=>{},vibrar:()=>{},mini:()=>{},iaEstado:()=>'{}'},{get:(o,k)=>k in o?o[k]:(...a)=>{L(k,...a);return ''}});
"""
ok=er=0
def ck(n,c,x=''):
  global ok,er
  if c: ok+=1
  else: er+=1; print('  ERRO ',n,x)
with sync_playwright() as p:
  b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True); c.add_init_script(MOCK); g=c.new_page(); pe=[]
  g.on('pageerror',lambda e:pe.append(str(e)[:200])); W=lambda ms=250: g.wait_for_timeout(ms); T=lambda: g.inner_text('main'); LOG=lambda n: g.evaluate(f'window.__log.filter(x=>x[0]==="{n}")')
  g.goto(U+'#detalhes'); g.wait_for_selector('a[href="#lista/zip"]'); ck('detalhes sem a frase riscada','Android não deixa' not in T(),T()[-200:])
  g.tap('a[href="#lista/zip"]'); g.wait_for_selector('[data-a=selTodos]'); t=T()
  ck('lista sem a frase e com Marcar todos','Toque para marcar' not in t and 'Marcar todos' in t and 'a.zip' in t,t)
  ck('nada marcado ainda: sem botão de lixeira',g.locator('[data-a=moverLista]').count()==0)
  g.tap('[data-a=selTodos]'); W(); ck('marcar todos marca os 3',g.locator('.card.sel').count()==3 and 'Mover 3 para a lixeira' in T(),T()[-120:])
  g.tap('[data-a=sel][data-v="1"]'); W(); ck('desmarcar um deixa 2 e tira o visto de Marcar todos',g.locator('.card.sel').count()==2 and 'Mover 2 para' in T() and g.locator('[data-a=selTodos].sel').count()==0)
  g.tap('[data-a=selTodos]'); W(); ck('com parte marcada, Marcar todos completa',g.locator('.card.sel').count()==3)
  g.tap('[data-a=selTodos]'); W(); ck('marcar todos de novo desmarca tudo',g.locator('.card.sel').count()==0 and g.locator('[data-a=moverLista]').count()==0)
  g.tap('[data-a=listaOpc][data-v="1"]'); g.wait_for_selector('#f:not([hidden])'); W(200); f=g.inner_text('#f')
  ck('tocar no nome abre as opções do arquivo certo, na pasta dele','b.zip' in f and all(x in f for x in ['Abrir','Mover','Renomear','Compartilhar','Copiar','lixeira']) and g.evaluate('location.hash')=='#arquivos/Download',f.replace('\n',' | ')+' '+g.evaluate('location.hash'))
  g.tap('#f [data-a=arqEnviar]'); W(); ck('compartilhar manda o arquivo certo (índice 2 da pasta)',LOG('compartilhar')==[['compartilhar',2]],str(LOG('compartilhar')))
  ck('nada foi apagado nem movido sem pedir',not any(x[0] in('moverLista','arqLixo','lixo','arqMover') for x in g.evaluate('window.__log')),str(g.evaluate('window.__log')))
  # arquivo solto na raiz
  g.goto(U+'#lista/zip'); g.wait_for_selector('[data-a=listaOpc]'); g.tap('[data-a=listaOpc][data-v="2"]'); g.wait_for_selector('#f:not([hidden])'); W(200); ck('arquivo da raiz também abre opções','solto.zip' in g.inner_text('#f'),g.inner_text('#f')[:80])
  # galeria sempre no início
  g.goto(U+'#inicio'); W(); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); ck('entrou num álbum',g.evaluate('G.album')!=None)
  g.tap('nav a >> nth=0'); W(); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); W(400); ck('voltar pela barra abre a Galeria no início',g.evaluate('G.album')==None and g.locator('.alb').count()>0 and g.evaluate('G.sub')=='albuns')
  g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); W(400); ck('tocar em Galeria estando nela também volta ao início',g.evaluate('G.album')==None and g.locator('.alb').count()>0)
  # juntar PDFs
  g.goto(U+'#arquivos/Docs'); g.wait_for_selector('[data-a=arqToque]'); g.evaluate("A.sel={0:true,2:true};desenhar();0"); W()
  ck('um PDF só marcado: não oferece juntar','arqSelJuntar' not in str(g.evaluate('Rs')))
  g.evaluate("A.sel={0:true,1:true,2:true};desenhar();0"); W(); ck('dois PDFs marcados: oferece juntar','arqSelJuntar' in str(g.evaluate('Rs')))
  g.tap('.eng9'); g.tap('#mn [data-a=arqSelJuntar]'); W(300); f=g.inner_text('#f')
  ck('lista só os PDFs, em ordem de nome, com as páginas e o total',g.evaluate("[...document.querySelectorAll('#ordp .pgc em')].map(e=>e.textContent).join('|')")=='a.pdf · 261 pág.|b.pdf · 130 pág.' and '391 páginas no total' in f and 'não se misturam' in f,f.replace('\n','|'))
  g.screenshot(path='/home/claude/work/jn.png')
  c1=g.locator('#ordp .pgc >> nth=0').bounding_box(); c2=g.locator('#ordp .pgc >> nth=1').bounding_box()
  g.mouse.move(c1['x']+c1['width']/2,c1['y']+c1['height']/2); g.mouse.down(); g.mouse.move(c2['x']+c2['width']/2,c2['y']+c2['height']/2,steps=8); g.mouse.up(); W(200)
  ck('arrastar troca a ordem dos grupos',g.evaluate("[...document.querySelectorAll('#ordp .pgc')].map(e=>e.querySelector('i').textContent+e.dataset.id).join(',')")=='10,21',g.evaluate("[...document.querySelectorAll('#ordp .pgc')].map(e=>e.querySelector('i').textContent+e.dataset.id).join(',')"))
  g.tap('#f [data-a=jnIr]'); W(300); ck('manda juntar na ordem escolhida (b depois a) e sai da seleção',LOG('juntarPdfs')==[['juntarPdfs','[0,1]']] and 'Juntando' in g.inner_text('#f') and g.evaluate('A.sel')==None,str(LOG('juntarPdfs')))
  g.evaluate("window.__r={nome:'b (junto).pdf',tam:1100e6,paginas:391,quantos:2};App.pegar=k=>JSON.stringify(k==='juntouPdf'?window.__r:k==='pasta'?window.__pasta:k==='busca'?window.__b:k==='galeria'?{itens:window.GALX}:{});chegou('juntouPdf');0"); W(300); f=g.inner_text('#f')
  ck('fim: diz quantos, páginas, tamanho e nome','2 PDFs · 391 páginas' in f and 'b (junto).pdf' in f and 'originais continuam' in f,f.replace('\n','|'))
  g.evaluate("window.__r={erro:'senha'};chegou('juntouPdf');0"); W(300); ck('PDF com senha: explica e não cria','tem senha' in g.inner_text('#f') and 'originais continuam' in g.inner_text('#f'))
  # procurar por extensão
  g.evaluate("fechar();0"); g.goto(U+'#arquivos/Docs'); g.wait_for_selector('[data-a=arqBuscar]'); g.tap('[data-a=arqBuscar]'); W(300)
  ck('campo de procurar por extensão abre com sugestões','Procurar por extensão' in g.inner_text('#f') and 'em "Docs"' in g.inner_text('#f') and g.locator('#f [data-a=arqBuscaIr]').count()>=5,g.inner_text('#f')[:120])
  g.fill('#campo','.PDF'); g.tap('#f .op[data-a=arqBuscaIr]'); W(500); t=T()
  ck('procura a extensão digitada (sem ponto, minúscula) a partir da pasta aberta',LOG('buscarExt')==[['buscarExt','Docs','pdf']] and g.evaluate('location.hash')=='#busca',str(LOG('buscarExt')))
  ck('resultado: título, quantidade, total e arquivos em ordem de nome com a pasta','Arquivos .pdf' in t and '3 arquivos' in t and t.index('a.pdf')<t.index('b.pdf')<t.index('z.pdf') and 'Download / Sub' in t.replace('›','/') ,t.replace('\n','|')[:300])
  ck('a aba Arquivos continua acesa no resultado',g.evaluate("document.querySelector('nav a.on').getAttribute('href')")=='#arquivos')
  g.screenshot(path='/home/claude/work/busca.png')
  g.tap('[data-a=buscaOpc][data-v="1"]'); g.wait_for_selector('#f:not([hidden])'); W(250); ck('os três pontinhos abrem as opções do arquivo certo, na pasta dele','b.pdf' in g.inner_text('#f') and 'Renomear' in g.inner_text('#f') and g.evaluate('location.hash')=='#arquivos/Docs',g.inner_text('#f')[:60])
  g.evaluate("fechar();history.back();0"); W(500); ck('voltar traz o resultado de volta sem procurar de novo','Arquivos .pdf' in T() and len(LOG('buscarExt'))==1,T()[:80])
  g.evaluate("window.__ab=null;const an=abrirArq;abrirArq=i=>{window.__ab=A.itens[i].n};0"); g.tap('[data-a=buscaAbrir][data-v="0"]'); W(600); ck('tocar no nome abre o arquivo',g.evaluate('window.__ab')=='a.pdf',str(g.evaluate('window.__ab')))
  g.goto(U+'#arquivos'); g.wait_for_selector('[data-a=arqBuscar]'); g.tap('[data-a=arqBuscar]'); W(200); g.fill('#campo','a b'); g.tap('#f .op[data-a=arqBuscaIr]'); W(300); ck('texto que não é extensão é recusado',len(LOG('buscarExt'))==1)
  g.evaluate("fechar();0"); g.tap('[data-a=arqBuscar]'); W(200); g.tap('#f .chips [data-a=arqBuscaIr][data-v=zip]'); W(400); ck('sugestão procura direto, no armazenamento todo',LOG('buscarExt')[-1]==['buscarExt','','zip'],str(LOG('buscarExt')[-1]))
  # galeria: Marcar, marcar todos e juntar PDFs
  g.goto(U+'#inicio'); W(); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.evaluate("acoes.tipo('doc');desenhar();0"); W(400); g.tap('.alb'); W(500); t=T()
  ck('álbum de documentos mostra Marcar no lugar do aviso','Marcar' in t and 'segure para ver' not in t and g.locator('[data-a=galMarcar]').count()==1,t[:160].replace('\n','|'))
  g.tap('[data-a=galMarcar]'); W(300); ck('Marcar abre os quadrados na frente e o Marcar todos em cima',g.locator('[data-a=selTudo] .cx').count()==1 and g.locator('main .card.linha .cx').count()==3 and g.locator('#mn button').count()==0,str(g.locator('main .card.linha .cx').count()))
  g.screenshot(path='/home/claude/work/galsel.png')
  g.tap('main .card.linha >> nth=0'); W(200); ck('um PDF só: ainda não oferece juntar',g.locator('#mn button').count()==0 and g.locator('main .card.linha.sel').count()==1)
  g.tap('[data-a=selTudo]'); W(200); ck('marcar todos marca os 3 e aparece Juntar (há 2 PDFs)',g.locator('main .card.linha.sel').count()==3 and '3 de 3' in T())
  g.tap('.eng9'); W(); ck('menu de três oferece Juntar PDFs','Juntar PDFs' in g.inner_text('#mn')); g.tap('#mn [data-a=rJuntar]'); W(300); ck('a lista de juntar traz só os PDFs, com páginas',g.evaluate("[...document.querySelectorAll('#ordp .pgc em')].map(e=>e.textContent).join('|')")=='livro a.pdf · 261 pág.|livro b.pdf · 130 pág.',g.evaluate("[...document.querySelectorAll('#ordp .pgc em')].map(e=>e.textContent).join('|')"))
  g.tap('#f [data-a=jnIr]'); W(300); ck('manda juntar pela galeria, na ordem mostrada, e sai da seleção',LOG('galJuntarPdfs')==[['galJuntarPdfs','[4,3]']] and g.evaluate('G.sel')==None,str(LOG('galJuntarPdfs')))
  g.evaluate("fechar();acoes.galMarcar();acoes.selTudo();acoes.selTudo();desenhar();0"); W(200); ck('marcar todos de novo desmarca tudo',g.locator('main .card.linha.sel').count()==0)
  # fechar e abrir o app: as preferências continuam
  c2=b.new_context(); c2.add_init_script(MOCK.replace("dados:()=>''","dados:()=>localStorage.getItem('d')||'{}',salvarDados:j=>{localStorage.setItem('d',j);return true}")); h=c2.new_page(); h.goto(U+'#inicio'); h.wait_for_timeout(300)
  h.evaluate("Object.assign(G.dados,{fav:{'a.jpg':1},vid:{'v.mp4':{lo:1,li:'pt'}},ord:{'p:DCIM/Novo':{o:'nome',d:false}},pdfPref:{'l.pdf|9':{d:'h',f:0,t:1}},pdfDir:'h',pdfFolha:1,legPacote:'x',tvIdioma:'fr',tvTudo:true,mT:60,vibra:2,mO:[['fav','mover'],[],[],[]]});salvar();0"); antes=h.evaluate("JSON.parse(JSON.stringify(G.dados))"); h.reload(); h.wait_for_timeout(300)
  ck('fechar e abrir o app mantém todas as preferências',h.evaluate("JSON.parse(JSON.stringify(G.dados))")==antes and antes['pdfPref']!={},str(h.evaluate("G.dados"))); c2.close()
  # mover para outro álbum pela Galeria
  R=lambda o: g.evaluate("o=>{const an=App.pegar;App.pegar=k=>k==='galMoveu'?JSON.stringify(o):an(k);chegou('galMoveu');App.pegar=an}",o)
  g.goto(U+'#inicio'); W(); g.evaluate("G.sel=null;0"); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.evaluate("acoes.tipo('doc');desenhar();0"); W(300); g.tap('.alb'); W(400)
  g.evaluate("G.dados.albuns=[{id:'m1',n:'Meu livro',it:[]}];G.dados.vid={'DCIM/Novo/livro a.pdf':{lo:1}};G.dados.fav={'DCIM/Novo/livro a.pdf':1};G.sel={4:true};desenhar();0"); g.tap('.eng9'); W(300); ck('menu do arquivo tem Mover',g.locator('#mn [data-a=rMover]').count()==1)
  g.screenshot(path='/home/claude/work/mv1.png'); g.tap('#mn [data-a=rMover]'); W(300); P=lambda: g.evaluate("[...document.querySelectorAll('#selp .pastas .col')].map(e=>e.textContent).join()"); TR=lambda: g.evaluate("document.querySelector('.trilha').textContent")
  ck('mover começa na raiz e mostra só as pastas da raiz',P()=='DCIM,Download,Pictures' and TR()=='Armazenamento' and 'Mover 1 item' in g.inner_text('#f'),P()+'|'+TR())
  g.screenshot(path='/home/claude/work/mv2.png'); g.tap('#selp .pastas button >> nth=0'); W(200); ck('entrar no DCIM mostra só o que tem dentro dele',P()=='Camera,Novo' and TR()=='Armazenamento›DCIM',P()+'|'+TR())
  g.tap('#selp .pastas button >> nth=1'); W(200); ck('na pasta onde o arquivo já está o botão avisa',g.is_disabled('#selp [data-a=movAqui]') and 'Já está aqui' in g.inner_text('#selp') and 'Nenhuma pasta aqui dentro' in g.inner_text('#selp'))
  g.tap('.trilha button >> nth=1'); W(200); ck('tocar no caminho volta para o DCIM',P()=='Camera,Novo',P()); g.tap('.trilha button >> nth=0'); W(200); ck('e para a raiz',P()=='DCIM,Download,Pictures')
  g.tap('#selp .pastas button >> nth=0'); W(200); g.tap('#selp .pastas button >> nth=0'); W(200); g.screenshot(path='/home/claude/work/mv3.png'); g.tap('#selp [data-a=movAqui]'); W(300)
  ck('manda a posição do arquivo e a pasta escolhida',LOG('galMover')==[['galMover','[4]','DCIM/Camera','']],str(LOG('galMover')))
  R({'ok':[[4,'DCIM/Camera/livro a.pdf']],'falhou':0,'destino':'DCIM/Camera'}); W(400); t=T()
  ck('o arquivo sai do álbum na hora e leva favorito e preferência','livro a.pdf' not in t and 'livro b.pdf' in t and g.evaluate("!!G.dados.fav['DCIM/Camera/livro a.pdf']&&!!G.dados.vid['DCIM/Camera/livro a.pdf']&&!G.dados.fav['DCIM/Novo/livro a.pdf']"),t[:200].replace('\n','|'))
  g.tap('[data-a=galMarcar]'); W(200); g.tap('[data-a=selTudo]'); W(200); ck('barra de seleção é uma faixa só, no lugar do menu',g.locator('.eng9').count()==1 and not g.is_visible('#n') and g.locator('main .btn').count()==0); g.screenshot(path='/home/claude/work/mv4.png')
  g.tap('.eng9'); g.tap('#mn [data-a=rMover]'); W(300); g.tap('#selp .pastas button >> nth=0'); W(200); g.tap('[data-a=movNova]'); W(300); g.fill('#campo','Livros'); g.tap('#f [data-a=ok]'); W(400); ck('nova pasta é criada dentro da aberta e já entra nela',LOG('novaPastaEm')==[['novaPastaEm','DCIM','Livros']] and TR()=='Armazenamento›DCIM›Livros',str(LOG('novaPastaEm'))+TR()); g.tap('#selp [data-a=movAqui]'); W(300)
  ck('vários marcados para um álbum novo',sorted(json.loads(LOG('galMover')[-1][1]))==[3,5] and LOG('galMover')[-1][2:]==['DCIM/Livros',''],str(LOG('galMover')[-1]))
  R({'ok':[[3,'DCIM/Livros/livro b.pdf']],'falhou':1,'destino':'DCIM/Livros'}); W(400); ck('o que não pôde ir é avisado e continua no álbum','1 item ficou onde estava' in g.inner_text('#f') and 'nota.txt' in T() and g.evaluate('G.sel')==None,g.inner_text('#f'))
  g.evaluate("fechar();0"); W(250); g.evaluate("G.sel={5:true};desenhar();0"); g.tap('.eng9'); g.tap('#mn [data-a=rAlbum]'); W(300); g.tap('#f [data-a=rAlbPor]'); W(300); ck('álbum criado no app: entra na lista e o arquivo não muda de pasta',g.evaluate("G.dados.albuns[0].it.join()")=='DCIM/Novo/nota.txt' and len(LOG('galMover'))==2 and g.is_visible('#n'),g.evaluate("G.dados.albuns[0].it.join()"))
  R({'erro':'nome'}); W(300); ck('nome de álbum repetido: explica','Já existe uma pasta com esse nome' in g.inner_text('#f'))
  g.evaluate("fechar();0"); W(250); g.evaluate("G.album=null;acoes.tipo('foto');desenhar();0"); W(300); g.evaluate("abrirAlbum(G.albs.findIndex(a=>a.nome==='Camera'));desenhar();verAbrir(0);0"); W(500); g.evaluate("mvAbrir([0]);0"); W(250); g.evaluate("mvIr('Pictures/Zap','');0"); R({'ok':[[0,'Pictures/Zap/f1.jpg']],'falhou':0,'destino':'Pictures/Zap'}); W(400)
  ck('com a foto aberta em tela cheia: ela sai e aparece a próxima do álbum',g.evaluate("!!V&&V.l.join()")=='1',str(g.evaluate("V&&V.l")))
  ck('sem erros de script',pe==[],str(pe)); print('TOTAL ok',ok,'erros',er); b.close()
