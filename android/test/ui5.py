import subprocess,time,json
from playwright.sync_api import sync_playwright
MOCK = """
window.__log=[];const PX='data:image/gif;base64,R0lGODlhAQABAIAAAP///wAAACH5BAEAAAAALAAAAAABAAEAAAICRAEAOw==';const D=1766000000000;
const K={pin:sessionStorage.pin||null,aberto:false,erros:0,itens:[{id:'5-0',n:'rg.jpg',o:'DCIM/Camera/rg.jpg',t:4000000,m:D},{id:'4-0',n:'contrato <b>.pdf',o:'Download/contrato <b>.pdf',t:300000,m:D},{id:'3-0',n:'v.mp4',o:'Movies/v.mp4',t:9000000,m:D}]};
window.__K=K;let ult={};
const IT=[['DCIM/Camera/praia.jpg',4200000,D,0],['DCIM/Camera/a2.jpg',9000000,D-4e8,0]];
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]={itens:IT};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 miniaturas:j=>{},abrir:j=>{},info:i=>'{}',dados:()=>'{}',salvarDados:j=>true,
 listarPasta:rel=>{ult.pasta={rel,itens:[['Pasta',1,-1,D,1],['doc.pdf',0,100,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 cofreEstado:()=>JSON.stringify({temPin:!!K.pin,aberto:K.aberto,espera:K.erros>=5?30:0,bloqueio:true}),
 cofreDefinir:p=>{if(K.pin&&!K.aberto)return false;K.pin=p;sessionStorage.pin=p;K.aberto=true;window.__log.push(['definir',p]);return true},
 cofreAbrir:p=>{if(p===K.pin){K.aberto=true;K.erros=0}else K.erros++;return JSON.stringify({ok:p===K.pin,espera:K.erros>=5?30:0,erros:K.erros})},
 cofreDigital:()=>{window.__log.push(['digital']);setTimeout(()=>{K.aberto=true;abriuCofre()},40);return true},
 cofreTrancar:()=>{window.__log.push(['trancar']);K.aberto=false},seguro:b=>{window.__log.push(['seguro',b])},
 cofreListar:()=>{ult.cofreLista=K.aberto?{itens:K.itens,total:K.itens.reduce((t,x)=>t+x.t,0)}:{fechado:true};setTimeout(()=>chegou('cofreLista'),30)},
 cofreMinis:j=>{const o=JSON.parse(j),m={};o.ids.forEach(i=>m[i]=PX);ult['cmini'+o.id]={m};setTimeout(()=>chegou('cmini'+o.id),20)},
 cofreVer:id=>K.aberto?PX:'',
 cofreGuardarMidia:j=>{window.__log.push(['guardarMidia',j]);ult.cofreGuardou={galeria:true,ok:JSON.parse(j),falhou:0};setTimeout(()=>chegou('cofreGuardou'),30)},
 cofreGuardarArq:j=>{window.__log.push(['guardarArq',j]);ult.cofreGuardou={galeria:false,ok:JSON.parse(j),falhou:0};setTimeout(()=>chegou('cofreGuardou'),30)},
 cofreTirar:j=>{window.__log.push(['tirar',j]);const a=JSON.parse(j);K.itens=K.itens.filter(x=>!a.includes(x.id));ult.cofreTirou={n:a.length,falhou:0};setTimeout(()=>chegou('cofreTirou'),30)},
 cofreApagar:j=>{window.__log.push(['apagar',j]);const a=JSON.parse(j);K.itens=K.itens.filter(x=>!a.includes(x.id));ult.cofreApagou={n:a.length};setTimeout(()=>chegou('cofreApagou'),30)}};
"""
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8792','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
U='http://localhost:8792/index.html'
try:
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    cdp=c.new_cdp_session(g); W=lambda ms=250: g.wait_for_timeout(ms); LOG=lambda n: g.evaluate(f'window.__log.filter(x=>x[0]==="{n}")')
    def segura(sel):
      bb=g.locator(sel).first.bounding_box(); x=bb['x']+bb['width']/2; y=bb['y']+bb['height']/2
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x,'y':y}]}); g.wait_for_timeout(650); cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W()
    def digita(t,ok=True):
      for ch in t: g.tap(f'[data-a=tecla][data-v="{ch}"]')
      if ok: g.tap('[data-a=tecla][data-v=OK]')
      W()
    T=lambda: g.inner_text('main')
    g.goto(U); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); segura('.cel[data-h="0"]'); W(); g.tap('.eng9'); g.tap('#mn [data-a=rCofre]'); W(); print('sem PIN pede para criar','Crie o PIN do cofre primeiro' in g.inner_text('#f')); g.tap('#f a[href="#cofre"]'); W()
    print('tela de criar','Criar o PIN do cofre' in T() and 'Desinstalar o Organizador apaga o cofre' in T(), LOG('seguro'))
    digita('12'); print('curto','Use pelo menos 4' in T()); digita('4821'); print('confirma','Digite de novo' in T()); digita('4822'); print('nao bateu','não bateram' in T())
    digita('4821'); digita('4821'); g.wait_for_selector('.cel'); t=T(); print('criou e abriu',LOG('definir'),'3 arquivos' in t and 'contrato <b>.pdf' in t and g.locator('main b >> text=contrato').count()==1); g.screenshot(path='/home/claude/work/k1.png')
    print('miniaturas',g.locator('.cel img[src]').count())
    g.tap('.cel >> nth=0'); g.wait_for_selector('#v .sl.at img'); print('ver foto',g.is_visible('#v')); g.mouse.click(206,500); W(500); print('opcoes na foto','Tirar do cofre' in g.inner_text('#f') and 'Apagar de vez' in g.inner_text('#f')); g.tap('#f [data-a=x]'); g.go_back(); W(); print('fechou',not g.is_visible('#v'))
    segura('.card[data-hc]'); print('pdf: opcoes com Abrir','Tirar do cofre' in g.inner_text('#f') and g.locator('#f [data-a=cofrePdf]').count()==1 and g.locator('#f [data-a=cofreVer]').count()==0); g.tap('#f [data-a=cofreTirarUm]'); W(); g.tap('#f [data-a=cofreTirarJa]'); W(400); print('tirou',LOG('tirar'),'1 arquivo voltou para as pastas' in T())
    segura('.cel >> nth=0'); g.tap('#f [data-a=cofreSel]'); W(); g.tap('[data-a=cofreSelTudo]'); W(); print('selecao','2 de 2' in T()); g.tap('.eng9'); g.tap('#mn [data-a=cofreApagarSel]'); W(); print('avisa','não dá para desfazer' in g.inner_text('#f')); g.tap('#f [data-a=x]'); g.tap('[data-a=cofreSelCancela]'); W()
    g.tap('[data-a=cofreTrancar]'); W(); print('trancou','Digite o PIN' in T() and g.locator('.cel').count()==0)
    digita('0000'); print('PIN errado','PIN errado' in T()); digita('4821'); g.wait_for_selector('.cel'); print('abriu com PIN',g.locator('.cel').count()==2)
    g.tap('nav a >> nth=0'); W(); print('sair da aba tranca',g.evaluate('window.__K.aberto')==False, LOG('seguro')[-1]); g.tap('nav a >> nth=3'); W(); print('volta trancado','Digite o PIN' in T())
    g.tap('[data-a=cofreDigital]'); g.wait_for_selector('.cel'); print('abre pela digital',g.locator('.cel').count()==2)
    g.tap('[data-a=cofreTrancar]'); W(); g.tap('[data-a=cofreEsqueci]'); W(); g.tap('#f [data-a=cofreEsqueciJa]'); W(400); print('esqueci -> novo PIN','Novo PIN' in T()); digita('9999'); digita('9999'); W(); print('trocou',LOG('definir')[-1])
    g.evaluate('window.__K.aberto=false;trancou()'); W(); print('sair do app tranca a tela','Digite o PIN' in T())
    (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.tap('.alb'); g.wait_for_selector('.cel[data-h]'); segura('.cel[data-h="0"]'); W(); g.tap('.eng9'); g.tap('#mn [data-a=rCofre]'); W(); print('com PIN confirma','Mover 1 para o cofre?' in g.inner_text('#f')); g.tap('#f [data-a=cofreGuardaG]'); W(400); print('guardou da galeria',LOG('guardarMidia'),'1 arquivo foi para o cofre' in T(), g.locator('.cel[data-h]').count())
    g.tap('nav a >> nth=2'); g.wait_for_selector('[data-a=arqToque]'); segura('[data-a=arqToque] >> nth=1'); g.tap('#f [data-a=arqCofreUm]'); W(); g.tap('#f [data-a=cofreGuardaA]'); W(400); print('guardou de arquivos',LOG('guardarArq'),'1 arquivo foi para o cofre' in T())
    segura('[data-a=arqToque] >> nth=0'); print('pasta agora tem opcao de cofre',g.locator('#f [data-a=arqCofreUm]').count()==1)
    print('erros',er); b.close()
finally: s.terminate()
