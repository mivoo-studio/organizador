# 0.48: botão voltar um passo por vez; vibração fraca nos toques comuns
import sys,json
from playwright.sync_api import sync_playwright
U=sys.argv[1]
MOCK = """
window.__log=[];const L=(...a)=>{window.__log.push(a)};
const MAPA={cats:[{id:'videos',total:74e9,qtd:2,arqs:[{c:'Movies/festa.mp4',t:2.1e9},{c:'Movies/outro.mp4',t:9e8}]},{id:'zip',total:4e9,qtd:3,arqs:[{c:'Download/a.zip',t:4e9},{c:'Download/b.zip',t:3e9},{c:'solto.zip',t:1e9}]},{id:'imagens',total:1,qtd:0,arqs:[]},{id:'docs',total:1,qtd:0,arqs:[]},{id:'audio',total:1,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:1,qtd:0,arqs:[]}],soma:80e9};
const PASTAS={'Cheia':[...Array(60)].map((_,i)=>['S'+String(i).padStart(2,'0'),1,0,1e12,0]),'Cheia/S40':[['k.pdf',0,1,1e12,0]],'Docs':[['b.pdf',0,5e6,1e12,0],['a.pdf',0,7e6,1e12,0],['x.zip',0,1e6,1e12,0]],'Download':[['Sub',1,0,1e12,2],['a.zip',0,4e9,1e12,0],['b.zip',0,3e9,1e12,0]],'':[['Download',1,0,1e12,3],['solto.zip',0,1e9,1e12,0]]};
const GAL=[...Array(90)].map((_,i)=>['DCIM/Muitas/m'+i+'.jpg',1e6,1e12-i,0]).concat([['DCIM/Camera/f1.jpg',1e6,1e12,0],['DCIM/Camera/f2.jpg',1e6,1e12,0],['Pictures/Zap/z1.jpg',1e6,1e12,0],['DCIM/Novo/livro b.pdf',3e8,1e12,3],['DCIM/Novo/livro a.pdf',7e8,1e12,3],['DCIM/Novo/nota.txt',1e3,1e12,3]]);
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
 dados:()=>'',guardar:()=>{},vibrar:t=>{L('vib',t)},mini:()=>{},iaEstado:()=>'{}'},{get:(o,k)=>k in o?o[k]:(...a)=>{L(k,...a);return ''}});
"""
ok=er=0
def ck(n,c,x=''):
  global ok,er
  if c: ok+=1
  else: er+=1; print('  ERRO ',n,x)
with sync_playwright() as p:
  b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True); c.add_init_script(MOCK); g=c.new_page(); pe=[]
  g.on('pageerror',lambda e:pe.append(str(e)[:200])); W=lambda ms=300: g.wait_for_timeout(ms); E=lambda x: g.evaluate(x)
  def V():   # o mesmo que o app faz quando se aperta voltar no celular
    if E('voltarApp()') is not True: g.go_back()
    W(450)
  H=lambda: E('location.hash')
  g.goto(U+'#inicio'); W(); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb')
  g.tap('.alb:has-text("Muitas")'); g.wait_for_selector('.cel[data-h]'); W(); E("m.scrollTop=900;0"); W(); y=E('m.scrollTop'); g.tap('.cel[data-h="30"]'); W(500); ck('foto aberta',E('!!V'))
  E("V.info=true;ver();0"); W(); V(); ck('1: fecha as informações e fica na foto',E('!!V&&!V.info')); V(); ck('2: sai da foto e fica no álbum, na mesma altura',E('!V') and E('G.album!==null') and abs(E('m.scrollTop')-y)<3,str([E('m.scrollTop'),y,H()]))
  E("opcoes(30);0"); W(); V(); ck('pop-up aberto: voltar só fecha o pop-up',E('f.hidden') and E('G.album!==null') and H()=='#galeria')
  g.tap('[data-a=galMarcar]'); W(); V(); ck('marcando: voltar cancela a seleção e fica no álbum',E('G.sel===null&&G.album!==null'))
  V(); ck('álbum volta para a lista de álbuns, não para o início',H()=='#galeria' and E('G.album===null') and g.locator('.alb').count()>1)
  E("document.querySelector('[data-a=tipo][data-v=doc]').click();0"); W(); g.tap('.alb'); W(); V(); ck('álbum de documentos volta para os álbuns de documentos',E("G.tipo")=='doc' and E('G.album===null')); V(); ck('e depois para fotos, onde estava antes',E("G.tipo")=='foto' and H()=='#galeria')
  g.tap('.alb:has-text("Muitas")'); W(); g.tap('nav a >> nth=2'); W(); V(); ck('sair do álbum para Arquivos e voltar: reabre o mesmo álbum',H()=='#galeria' and E('G.album!==null')); V(); V(); ck('por fim volta ao Início',H()=='#inicio',H())
  g.goto(U+'#arquivos/Cheia'); g.wait_for_selector('[data-a=arqToque], .pch'); W(); E("m.scrollTop=700;0"); W(); y=E('m.scrollTop'); E("location.hash='#arquivos/Cheia/S40';0"); W(500); ck('pasta nova começa do topo',E('m.scrollTop')==0); V(); ck('voltar na pasta cai na pasta de cima, na mesma altura',H()=='#arquivos/Cheia' and abs(E('m.scrollTop')-y)<3 and y>300,str([H(),E('m.scrollTop'),y]))
  E("M={ids:[0],rel:'DCIM/Camera'};seletor();0"); W(); V(); ck('escolhendo pasta: voltar sobe um nível',E('M.rel')=='DCIM' and not E('f.hidden')); V(); V(); ck('e na raiz fecha a escolha',E('f.hidden') and H()=='#arquivos/Cheia')
  g.goto(U+'#inicio'); W(); E("location.hash='#detalhes';0"); W(); print(g.inner_text('main')[:300]) if not g.locator('a[href="#lista/zip"]').count() else 0; g.tap('a[href="#lista/zip"]',timeout=3000); W(); n=E('history.length'); g.tap('a.sub:has-text("Voltar")'); W(450); ck('"‹ Voltar" da tela anda para trás de verdade',H()=='#detalhes'); V(); ck('então o próximo voltar vai para o Início, sem ficar em círculo',H()=='#inicio',H())
  E("window.__log=[];0"); g.goto(U+'#lista/zip'); g.wait_for_selector('[data-a=selTodos]'); g.tap('[data-a=selTodos]'); W(); g.tap('[data-a=moverLista]'); W(); vb=[x[1] for x in E('window.__log') if x[0]=='vib']; ck('toque comum vibra fraco e mandar para a lixeira vibra como antes',vb==[0,2],str(vb))
  ck('sem erros de script',pe==[],str(pe)); print('TOTAL ok',ok,'erros',er); b.close()
