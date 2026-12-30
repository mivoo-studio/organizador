# 0.41: lista por categoria (marcar todos, opções do arquivo), Compartilhar e Galeria sempre no início
import sys
from playwright.sync_api import sync_playwright
U=sys.argv[1]
MOCK = """
window.__log=[];const L=(...a)=>{window.__log.push(a)};
const MAPA={cats:[{id:'videos',total:74e9,qtd:2,arqs:[{c:'Movies/festa.mp4',t:2.1e9},{c:'Movies/outro.mp4',t:9e8}]},{id:'zip',total:4e9,qtd:3,arqs:[{c:'Download/a.zip',t:4e9},{c:'Download/b.zip',t:3e9},{c:'solto.zip',t:1e9}]},{id:'imagens',total:1,qtd:0,arqs:[]},{id:'docs',total:1,qtd:0,arqs:[]},{id:'audio',total:1,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:1,qtd:0,arqs:[]}],soma:80e9};
const PASTAS={'Docs':[['b.pdf',0,5e6,1e12,0],['a.pdf',0,7e6,1e12,0],['x.zip',0,1e6,1e12,0]],'Download':[['Sub',1,0,1e12,2],['a.zip',0,4e9,1e12,0],['b.zip',0,3e9,1e12,0]],'':[['Download',1,0,1e12,3],['solto.zip',0,1e9,1e12,0]]};
const GAL=[['DCIM/Camera/f1.jpg',1e6,1e12,0],['DCIM/Camera/f2.jpg',1e6,1e12,0],['Pictures/Zap/z1.jpg',1e6,1e12,0]];
window.App=new Proxy({temAcesso:()=>true,espaco:()=>JSON.stringify({total:256e9,livre:74e9}),
 iniciar:k=>setTimeout(()=>chegou(k),30),pegar:k=>JSON.stringify(k==='mapa'?MAPA:k==='galeria'?{itens:GAL}:k==='pasta'?window.__pasta:{}),
 listarPasta:r=>{window.__pasta={rel:r,itens:PASTAS[r]||[]};setTimeout(()=>chegou('pasta'),30)},
 listarGaleria:()=>setTimeout(()=>chegou('galeria'),30),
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
  g.goto(U+'#inicio'); W(); g.tap('nav a >> nth=1'); g.wait_for_selector('.alb'); g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); ck('entrou num álbum',g.evaluate('G.album')!=None)
  g.tap('nav a >> nth=0'); W(); g.tap('nav a >> nth=1'); W(400); ck('voltar pela barra abre a Galeria no início',g.evaluate('G.album')==None and g.locator('.alb').count()>0 and g.evaluate('G.sub')=='albuns')
  g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); g.tap('nav a >> nth=1'); W(400); ck('tocar em Galeria estando nela também volta ao início',g.evaluate('G.album')==None and g.locator('.alb').count()>0)
  # juntar PDFs
  g.goto(U+'#arquivos/Docs'); g.wait_for_selector('[data-a=arqToque]'); g.evaluate("A.sel={0:true,2:true};desenhar();0"); W()
  ck('um PDF só marcado: não oferece juntar',g.locator('[data-a=arqSelJuntar]').count()==0)
  g.evaluate("A.sel={0:true,1:true,2:true};desenhar();0"); W(); ck('dois PDFs marcados: oferece juntar',g.locator('[data-a=arqSelJuntar]').count()==1)
  g.tap('[data-a=arqSelJuntar]'); W(300); f=g.inner_text('#f')
  ck('lista só os PDFs, em ordem de nome, com as páginas e o total',g.evaluate("[...document.querySelectorAll('#ordp .pgc em')].map(e=>e.textContent).join('|')")=='a.pdf · 261 pág.|b.pdf · 130 pág.' and '391 páginas no total' in f and 'não se misturam' in f,f.replace('\n','|'))
  g.screenshot(path='/home/claude/work/jn.png')
  c1=g.locator('#ordp .pgc >> nth=0').bounding_box(); c2=g.locator('#ordp .pgc >> nth=1').bounding_box()
  g.mouse.move(c1['x']+c1['width']/2,c1['y']+c1['height']/2); g.mouse.down(); g.mouse.move(c2['x']+c2['width']/2,c2['y']+c2['height']/2,steps=8); g.mouse.up(); W(200)
  ck('arrastar troca a ordem dos grupos',g.evaluate("[...document.querySelectorAll('#ordp .pgc')].map(e=>e.querySelector('i').textContent+e.dataset.id).join(',')")=='10,21',g.evaluate("[...document.querySelectorAll('#ordp .pgc')].map(e=>e.querySelector('i').textContent+e.dataset.id).join(',')"))
  g.tap('#f [data-a=jnIr]'); W(300); ck('manda juntar na ordem escolhida (b depois a) e sai da seleção',LOG('juntarPdfs')==[['juntarPdfs','[0,1]']] and 'Juntando' in g.inner_text('#f') and g.evaluate('A.sel')==None,str(LOG('juntarPdfs')))
  g.evaluate("window.__r={nome:'b (junto).pdf',tam:1100e6,paginas:391,quantos:2};App.pegar=k=>JSON.stringify(k==='juntouPdf'?window.__r:k==='pasta'?window.__pasta:{});chegou('juntouPdf');0"); W(300); f=g.inner_text('#f')
  ck('fim: diz quantos, páginas, tamanho e nome','2 PDFs · 391 páginas' in f and 'b (junto).pdf' in f and 'originais continuam' in f,f.replace('\n','|'))
  g.evaluate("window.__r={erro:'senha'};chegou('juntouPdf');0"); W(300); ck('PDF com senha: explica e não cria','tem senha' in g.inner_text('#f') and 'originais continuam' in g.inner_text('#f'))
  ck('sem erros de script',pe==[],str(pe)); print('TOTAL ok',ok,'erros',er); b.close()
