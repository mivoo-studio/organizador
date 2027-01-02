# 0.52: galeria em pastas (Tudo), filtros com álbuns, apagar legenda segurando o ícone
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

import base64
VD='file:///home/claude/work/t.webm'
SVG=lambda w,h,c:'data:image/svg+xml;base64,'+base64.b64encode(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}"><rect width="{w}" height="{h}" fill="{c}"/><circle cx="{w/3}" cy="{h/3}" r="{w/6}" fill="#fff"/></svg>'.encode()).decode()
MOCK=MOCK.replace("vibrar:()=>{}","vibrar:t=>{L('vib',t)}").replace("const GAL=[","window.__u={};const GAL=[['DCIM/Ver/p0.jpg',2e6,1e12+9,0],['DCIM/Ver/p1.jpg',2e6,1e12+8,0],['DCIM/Ver/p2.jpg',2e6,1e12+7,0],['Movies/v.mp4',9e6,1e12,1],").replace("window.App=new Proxy({","""
const AG=Date.now();window.__org=()=>({capturas:{q:3,t:3e6,itens:[['DCIM/Ver/p0.jpg',2e6,AG],['DCIM/Ver/p1.jpg',2e6,AG],['DCIM/x.png',1e6,AG-9e8]]},downloads:{q:2,t:5e9,itens:[['Download/a.zip',4e9,1e12],['Download/b.zip',1e9,1e12]]},grandes:{q:1,t:4e9,itens:[['Download/a.zip',4e9,1e12]]},novos:{q:1,t:5,itens:[['Download/novo.pdf',5,AG]]},desfaz:!!window.__df});
window.App=new Proxy({orgLer:()=>{L('orgLer');setTimeout(()=>chegou('org'),30)},orgVer:(r,m)=>{L('orgVer',r,m);return JSON.stringify({n:7,grupos:m?[['2026-11',3,3e6],['2026-12',4,5e6]]:[['Fotos',4,4e6],['PDF',3,9e6]]})},
 orgAplicar:()=>{L('orgAplicar');window.__df=1;window.__of={n:7,falhou:0,separou:'Download'};setTimeout(()=>chegou('orgFez'),30)},orgDesfazer:()=>{L('orgDesfazer');window.__df=0;window.__of={n:7,falhou:0,desfez:true};setTimeout(()=>chegou('orgFez'),30)},
 orgMover:(a,b,c)=>{L('orgMover',a,b,c);window.__of={n:1,falhou:0,destino:c};setTimeout(()=>chegou('orgFez'),30)},orgLixo:(a,b)=>{L('orgLixo',a,b);window.__of={n:2,falhou:0,lixo:true};setTimeout(()=>chegou('orgFez'),30)},
 info:i=>JSON.stringify({w:1600,h:1200,pr:[['Pasta','DCIM/Ver','']],gr:[['Câmera',[['Modelo','S25+',''],['ISO','64','']]]]}),abrir:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['ver'+o.id]={idx:o.idx,url:window.__urls[o.idx]||''};setTimeout(()=>chegou('ver'+o.id),30)},capaVideo:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['vercapa'+o.id]={idx:o.idx,capa:window.__urls[0]};setTimeout(()=>chegou('vercapa'+o.id),20)},
 tiraVideo:i=>{},legendaDe:()=>'',legendaPtDe:()=>'',telaDe:()=>'',galCopiar:(a,b)=>L('galCopiar',a,b),galCompartilharVarios:a=>{L('varios',a);return true},moverMidia:a=>L('moverMidia',a),quadroFoto:(i,s)=>L('quadro',i,s),""").replace("k==='busca'?window.__b:","k==='busca'?window.__b:k==='org'?window.__org():k==='orgFez'?window.__of:k.startsWith('ver')?window.__vx[k]:")
MOCK="window.__urls={0:'%s',1:'%s',2:'%s',3:'%s'};"%(SVG(1600,1200,'#47a'),SVG(900,1600,'#a47'),SVG(1200,1200,'#7a4'),VD)+MOCK
ok=er=0
def ck(n,c,x=''):
  global ok,er
  if c: ok+=1
  else: er+=1; print('  ERRO ',n,x)

EX="""
GALX.length=0;GALX.push(['solta.jpg',2e6,1e12+50,0],['DCIM/direto.png',1e6,1e12+49,0],['nota.pdf',3e6,1e12+48,3],['DCIM/Camera/c1.jpg',1e6,1e12+40,0],['DCIM/Camera/c2.mp4',9e6,1e12+39,1,'LTen'],['DCIM/Obra/antes.jpg',1e6,1e12+30,0],['DCIM/Obra/orc.pdf',1e6,1e12+29,3],['DCIM/Obra/recado.m4a',1e6,1e12+28,2],['DCIM/Obra/Telhado/t1.jpg',1e6,1e12+27,0],['DCIM/Obra/Telhado/t2.jpg',1e6,1e12+26,0],['DCIM/Obra/Plantas/p.pdf',1e6,1e12+25,3],['Download/a.zip',5e6,1e12+20,4],['Download/<b>x<b>.jpg',1e6,1e12+19,0],['Music/r.mp3',4e6,1e12+10,2]);
window.__urls={4:__urls[3]};window.__leg='1\\n00:00:00,000 --> 00:10:00,000\\nYo\\n';window.__pt='1\\n00:00:00,000 --> 00:10:00,000\\nOi\\n';window.__tl=JSON.stringify({de:'en',falas:[{a:0,z:600,x:.1,y:.1,w:.3,h:.1,n:1,o:'Hello',t:'Ola'}]});
App.legendaDe=(g,i)=>i===4?__leg:'';App.legendaPtDe=(g,i)=>i===4?__pt:'';App.telaDe=(g,i)=>i===4?__tl:'';App.apagarLegenda=(i,q)=>{L('apagar',i,q);if(q==='tela')__tl='';if(q!=='tela')__pt='';if(q==='leg')__leg='';return true};
PASTAS.Download=[['a.zip',0,5e6,1e12,0]];
"""
with sync_playwright() as p:
  b=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required']); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK+EX); g=c.new_page(); pe=[]; cd=c.new_cdp_session(g)
  g.on('pageerror',lambda e:pe.append(str(e)[:200])); W=lambda ms=300: g.wait_for_timeout(ms); E=g.evaluate; T=lambda: g.inner_text('main'); LOG=lambda n: E(f'window.__log.filter(x=>x[0]==="{n}")')
  def S(n): g.screenshot(path=f'/home/claude/work/n52-{n}.png')
  def toca(sel,ms=20):
    q=g.locator(sel).first.bounding_box(); cd.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':q['x']+q['width']/2,'y':q['y']+q['height']/2}]}); W(ms); cd.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]})
  P=lambda: E("[...document.querySelectorAll('.pas9 b')].map(x=>x.textContent).join()"); AQ=lambda: E("[...document.querySelectorAll('.arq9 b')].map(x=>x.textContent).join()"); SC=lambda: E("[...document.querySelectorAll('.sc9')].map(x=>x.childNodes[x.querySelector('svg')?1:0].textContent).join()")
  g.goto(U+'#inicio'); W(400); g.tap('nav a >> nth=1'); W(600); S('tudo')
  ck('abre em Tudo, com as pastas e sem DCIM como passo',P()=='Camera,Download,Music,Obra',P()); ck('conta o que há nas pastas de dentro','6 itens' in g.inner_text('.pas9:has-text("Obra")')); ck('soltos da raiz e do DCIM juntos, por tipo',AQ()=='solta,direto,nota' and SC()=='Fotos,Docs',AQ()+SC()); ck('extensão embaixo',E("[...document.querySelectorAll('.arq9 small')].map(x=>x.textContent).join()")=='.jpg,.png,.pdf')
  g.tap('[data-a=gvEsc]'); W(); S('vista'); g.tap('[data-v=nome]'); W(400); S('nome'); ck('por nome: misturado e sem extensão',AQ()=='direto,nota,solta' and g.locator('.arq9 small').count()==0 and SC()=='Fora de pasta',AQ()+SC()); ck('escolha guardada',E('G.dados.gvT')=='nome'); E("acoes.gvPoe('tipo');desenhar()"); W()
  g.tap('.pas9:has-text("Obra")'); W(500); S('obra'); ck('pasta: as de dentro e os arquivos dela',P()=='Plantas,Telhado' and AQ()=='antes,recado,orc' and SC()=='Fotos,Áudios,Docs',P()+AQ()+SC()); g.tap('.pas9:has-text("Telhado")'); W(500); ck('pasta dentro de pasta',AQ()=='t1,t2' and '‹ Obra' in T()); g.tap('[data-a=sairAlbum]'); W(400); ck('voltar sobe um nível',g.inner_text('h1')=='Obra')
  g.tap('[data-a=tipo][data-v=doc]'); W(300); ck('filtro dentro da pasta',g.inner_text('h1')=='Obra' and 'orc.pdf' in T() and 'antes' not in T()); g.tap('[data-a=tipo][data-v=tudo]'); W(300); ck('e volta',P()=='Plantas,Telhado'); g.evaluate('voltarApp()'); W(300); ck('voltar do celular sai da pasta',g.inner_text('h1')=='Galeria' and P()!='')
  g.tap('[data-a=tipo][data-v=foto]'); W(400); S('fotos'); ck('Fotos: álbuns no mesmo nível, como antes',E("[...document.querySelectorAll('.alb b')].map(x=>x.textContent).join()")=='Camera,Download,Obra,Telhado' and g.locator('.pas9').count()==0 and g.locator('.alb .etq').count()==4,E("[...document.querySelectorAll('.alb b')].map(x=>x.textContent).join()")); ck('fora de álbum no fim, só a imagem','Fora de álbum' in T() and g.locator('.cel[data-h]').count()==2 and g.locator('.arq9').count()==0)
  g.tap('.alb:has-text("Obra")'); W(400); S('fotos-obra'); ck('dentro: só imagens, sem nome',g.locator('.cel[data-h]').count()==1 and 'antes' not in T() and '‹ Galeria' in T()); g.tap('[data-a=sairAlbum]'); W(300); ck('volta aos álbuns no mesmo filtro',E('G.tipo')=='foto' and g.locator('.alb').count()==4)
  g.tap('[data-a=tipo][data-v=audio]'); W(300); ck('Áudios',E("[...document.querySelectorAll('.alb b')].map(x=>x.textContent).join()")=='Music,Obra' and 'Fora de álbum' not in T()); g.tap('[data-a=tipo][data-v=tudo]'); W(300)
  # marcar, menu, outros
  toca('.arq9[data-h="0"]',650); W(300); ck('segurar marca',E("Object.keys(G.sel||{}).join()")=='0'); g.tap('.arq9[data-h="2"]'); W(200); S('marcar'); ck('marca outro tipo junto',E("Object.keys(G.sel).join()")=='0,2'); g.tap('.eng9'); W(300); ck('menu com os dois','2' in g.inner_text('#mn') and 'Compactar' in g.inner_text('#mn')); E('mnFecha();G.sel=null;desenhar()'); W()
  toca('.pas9:has-text("Obra")',650); W(300); ck('segurar a pasta abre o menu dela','Mandar para o cofre' in g.inner_text('#mn')); g.tap('#mn [data-a=albApagar]'); W(300); ck('apagar pasta diz que leva as de dentro','6 itens' in g.inner_text('#f') and 'pastas de dentro' in g.inner_text('#f'),g.inner_text('#f')); E('fechar()'); W(300)
  g.tap('.pas9:has-text("Download")'); W(400); S('outros'); ck('zip aparece em Outros',SC()=='Fotos,Outros',SC()); ck('nome estranho não vira código',g.locator('.arq9 b b').count()==0); g.tap('.arq9[data-h="11"]'); W(900); ck('zip abre pelo extrator',LOG('cxVer')!=[] ,str(E('location.hash')));E("fechar();location.hash='galeria'"); W(500)
  E("G.album=null;G.pilha=[];acoes.sub('fav');G.dados.fav={'solta.jpg':1,'Music/r.mp3':1};desenhar()"); W(300); ck('favoritos juntos, sem pastas',AQ()=='solta,r' and g.locator('.pas9').count()==0,AQ()); g.tap('[data-a=sub]'); W(300); ck('estrela volta',P()!='')
  # apagar legenda e tradução
  g.tap('.pas9:has-text("Camera")'); W(400); g.tap('.arq9[data-h="4"]'); W(500); ck('no visor só fotos e vídeos',E('V.l.join()')=='3,4'); E("acoes.x;acaoV('tocar')"); W(900); E('V.ctl=true;pvDesenha()'); W(200); toca('[data-x=pvTrad]',20); W(300); ck('toque normal só oculta',E("vpV().to")==True and g.locator('#pop9').count()==0); toca('[data-x=pvTrad]',20); W(300)
  E('V.ctl=true;pvDesenha()'); W(100); toca('[data-x=pvTrad]',700); W(300); S('apagar'); ck('segurar pergunta antes',LOG('apagar')==[] and 'Apagar a tradução?' in g.inner_text('#pop9')); ck('e não liga nem desliga',not E("vpV().to")); g.tap('#pop9 [data-r=""]'); W(200); ck('cancelar não apaga',LOG('apagar')==[] and g.locator('#pop9').count()==0)
  toca('[data-x=pvTrad]',700); W(300); g.tap('#pop9 [data-r=tela]'); W(300); S('apagada'); ck('apaga e oferece de novo',LOG('apagar')==[['apagar',4,'tela']] and 'Quer fazer de novo' in g.inner_text('#pop9') and g.locator('[data-x=pvTrad]').count()==0); ck('selo some da galeria',E('G.itens[4].g')=='L'); ck('voltar fecha o aviso',E('voltarApp()')==True and g.locator('#pop9').count()==0)
  E('V.ctl=true;pvDesenha()'); W(100); toca('[data-x=pvLeg]',700); W(300); S('apagar2'); ck('legenda com tradução: deixa escolher','Só a tradução' in g.inner_text('#pop9')); g.tap('#pop9 [data-r=pt]'); W(300); ck('só a tradução: a legenda fica',LOG('apagar')[-1]==['apagar',4,'pt'] and E('V.leg[4].length')==1 and E("v.querySelector('.leg').textContent")=='Yo'); g.tap('#pop9 [data-r=""]'); W(200); E('V.ctl=true;pvDesenha()'); W(100); toca('[data-x=pvLeg]',700); W(300); g.tap('#pop9 [data-r=leg]'); W(300); ck('apaga a legenda',LOG('apagar')[-1]==['apagar',4,'leg'] and g.locator('[data-x=pvLeg]').count()==0 and E('G.itens[4].g')=='')
  g.tap('#pop9 [data-r=ja]'); W(400); ck('fazer de novo abre a criação',g.locator('#f').is_visible()); ck('sem erro de código',pe==[],str(pe)); ck('tela não passa da largura',E("document.getElementById('app').scrollLeft")==0 and E('document.documentElement.scrollWidth')<=412)
  print('TOTAL ok',ok,'erros',er); b.close()
