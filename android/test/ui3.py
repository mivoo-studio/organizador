import subprocess,time,json
from playwright.sync_api import sync_playwright
MOCK = """
window.__log=[];
const PX='data:image/gif;base64,R0lGODlhAQABAIAAAP///wAAACH5BAEAAAAALAAAAAABAAEAAAICRAEAOw==';
const D=1766000000000;
const IT=[['DCIM/Camera/praia.jpg',4200000,D,0],['DCIM/Camera/festa.mp4',900000000,D-1e8,1],['Pictures/Loja/<b>x<b>.png',100000,D-2e8,0],['DCIM/Camera/a10.heic',2000000,D-3e8,0],['DCIM/Camera/a2.jpg',9000000,D-4e8,0],['Download/logo.webp',5000,D-5e8,0]];
let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]=k==='galeria'?{itens:IT}:k==='mapa'?{cats:['videos','zip','imagens','docs','audio','apk','outros'].map(id=>({id,total:1e9,qtd:1,arqs:[]})),soma:7e9,lixo:0}:{itens:[{id:'1-0',n:'a.jpg',o:'DCIM/a.jpg',t:5},{id:'2-0',n:'b.jpg',o:'b.jpg',t:7}],total:12};setTimeout(()=>chegou(k),30)},
 pegar:k=>JSON.stringify(ult[k]),
 miniaturas:j=>{const o=JSON.parse(j);const m={};o.idx.forEach(i=>m[i]=i===5?'':PX);ult['mini'+o.id]={m};setTimeout(()=>chegou('mini'+o.id),20)},
 abrir:j=>{const o=JSON.parse(j);ult['ver'+o.id]={idx:o.idx,url:IT[o.idx][3]?'file:///nada.mp4':PX};setTimeout(()=>chegou('ver'+o.id),20)},
 info:i=>JSON.stringify({w:4000,h:3000,gps:i===0,pr:[['Aparelho','Samsung SM-S936B','']].concat(i===0?[['@local','','']]:[]),gr:[]}),
 abrirMapa:i=>{window.__log.push(['mapa',i]);return true},
 renomear:(i,n)=>{window.__log.push(['renomear',i,n]);return JSON.stringify({c:'DCIM/Camera/'+n+'.jpg'})},
 renomearAlbum:(i,n)=>{window.__log.push(['renomearAlbum',i,n]);return i===0?'{"erro":true}':JSON.stringify({de:'Pictures/Loja',para:'Pictures/'+n})},
 moverMidia:j=>{window.__log.push(['moverMidia',j]);ult.moveuMidia={ok:JSON.parse(j),falhou:0};setTimeout(()=>chegou('moveuMidia'),20)},
 dados:()=>sessionStorage.d||'{}',salvarDados:j=>{sessionStorage.d=j;return true},
 restaurar:j=>{},apagarDeVez:j=>{},apagar:j=>{}};
"""
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8784','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
U='http://localhost:8784/index.html'
try:
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    cdp=c.new_cdp_session(g); W=lambda ms=250: g.wait_for_timeout(ms)
    def toque(x,y,ms=0):
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x,'y':y}]}); g.wait_for_timeout(ms)
      cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W(200)
    def arrasta(x,y,x2,y2,passos=6):
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x,'y':y}]}); g.wait_for_timeout(60)
      for i in range(1,passos+1): cdp.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':[{'x':x+(x2-x)*i/passos,'y':y+(y2-y)*i/passos}]}); g.wait_for_timeout(30)
      cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W(250)
    def centro(sel): bb=g.locator(sel).first.bounding_box(); return bb['x']+bb['width']/2, bb['y']+bb['height']/2
    def segura(sel): x,y=centro(sel); toque(x,y,650); g.wait_for_timeout(120); g.locator('.eng9').count() and g.tap('.eng9'); g.wait_for_timeout(80)
    nomes=lambda: g.locator('.alb b').all_inner_texts()
    D=lambda: json.loads(g.evaluate('sessionStorage.d'))
    g.goto(U); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); W()
    print('albuns em grade',nomes()); g.screenshot(path='/home/claude/work/c1.png')
    g.tap('.alb >> nth=0'); g.wait_for_selector('.cel[data-h]'); t=g.inner_text('main'); print('toque abre album so com fotos','Camera' in t and '3 itens' in t); g.tap('[data-a=sairAlbum]'); W()
    segura('.alb >> nth=0'); t=g.inner_text('#mn'); print('segurar mostra opcoes',all(x in t for x in ['Abrir','Detalhes','Renomear','Fixar no topo','Trocar a capa','Mandar para o cofre','Apagar álbum']) and g.locator('#mn button').count()==7 and not g.locator('.cel[data-h]').count())
    g.tap('#mn [data-a=albInfo]'); W(); t=g.inner_text('main'); print('DBG',t[:260].replace(chr(10),' | ')); print('info = cartao novo, so fotos','3 | fotos' in t.replace(chr(10),' | ') and 'festa.mp4' not in t and 'DCIM / Camera' in t and 'no total' in t and '5 dias' in t); g.screenshot(path='/home/claude/work/c2.png')
    g.tap('[data-a=filtrar]'); t=g.inner_text('#f'); print('filtro na info','Nome' in t and 'Só .heic' in t and 'Só vídeos' in t); g.tap('#f [data-v=heic]'); W(); print('so heic','1 item' in g.inner_text('main'))
    g.tap('.card[data-h]'); g.wait_for_selector('#v .sl.at img'); toque(206,300); W(500); print('foto da lista abre e o toque mostra o menu, sem barra em cima',g.locator('#mn .mn9').count()==1 and g.locator('#v .vb').count()==0); g.evaluate('voltarApp()'); g.go_back(); W(); g.tap('[data-a=sairAlbum]'); W()
    segura('.alb >> nth=0'); g.tap('#mn [data-a=albRen]'); g.fill('#campo','Fotos'); g.tap('#f [data-a=ok]'); W(); print('camera nao renomeia','Não deu para renomear' in g.inner_text('#f')); g.tap('#f [data-a=x]'); W()
    segura('.alb >> nth=2'); g.tap('#mn [data-a=albRen]'); g.fill('#campo','Clientes'); g.tap('#f [data-a=ok]'); W(); print('renomeou pasta',nomes(), g.evaluate('G.itens[2].c'))
    segura('.alb >> nth=2'); g.tap('#mn [data-a=albFix]'); W(); print('fixou no topo',nomes()[0]=='Download', D()['fix'])
    segura('.alb >> nth=0'); g.tap('#mn [data-a=albFix]'); W()
    g.tap('[data-a=filtrar]'); print('ordenar albuns','Mais recentes' in g.inner_text('#f') and 'Manual' in g.inner_text('#f')); g.tap('#f [data-a=organizar]'); W(); print('modo organizar','Organização manual' in g.inner_text('main'))
    x1,y1=centro('.alb >> nth=0'); x3,y3=centro('.alb >> nth=2'); antes=nomes(); arrasta(x1,y1,x3,y3); print('arrastou',antes,'->',nomes()); g.screenshot(path='/home/claude/work/c3.png')
    g.tap('.alb >> nth=0'); W(); print('em organizar o toque nao abre',g.locator('.cel[data-h]').count()==0)
    g.tap('[data-a=orgFim]'); W(); salvo=nomes(); print('salvou manual',D()['ordAlb'],D()['manual'])
    g.reload(); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); W(); print('ordem manual continua depois de reabrir',nomes()==['Download','Camera','Loja'])
    g.evaluate("acoes.sub('todas');desenhar();0"); g.wait_for_selector('.cel[data-h]'); W(); print('todas','5 itens' in g.inner_text('main'), g.locator('.cel').count())
    segura('.cel[data-h="0"]'); g.tap('#mn [data-a=rFav]'); W(); g.tap('[data-a=sub][data-v=fav]'); W(); print('favoritos','1 item' in g.inner_text('main'))
    g.tap('.cel[data-h="0"]'); g.wait_for_selector('#v .sl.at img'); arrasta(206,600,206,300); t=g.inner_text('#v'); print('info com mapa','Ver no mapa' in t); g.screenshot(path='/home/claude/work/c4.png')
    g.tap('[data-x=mapa]'); W(); print('avisa antes','vai para o app de mapas' in g.inner_text('#f')); g.tap('#f [data-a=mapaJa]'); W(); print('abriu mapa',g.evaluate('window.__log.slice(-1)[0]')); g.go_back(); W()
    g.evaluate("acoes.sub('albuns');0"); g.tap('[data-a=tipo][data-v=video]'); W(500); print('videos: soltos',g.locator('.cel[data-h]').count())
    g.tap('[data-a=tipo][data-v=foto]'); W(); k=nomes().index('Camera'); segura(f'.alb >> nth={k}'); g.tap('#mn [data-a=albCapa]'); W(); print('escolher capa','Toque na foto que vai ser a capa' in g.inner_text('main')); g.tap('.cel[data-h="4"]'); W(); print('capa',D()['capa'])
    g.tap('[data-a=sairAlbum]'); W(); k=nomes().index('Loja'); segura(f'.alb >> nth={k}'); g.tap('#mn [data-a=albApagar]'); W(); print('apagar avisa','1 item vai para a Lixeira' in g.inner_text('#f')); g.tap('#f [data-a=lixoJa]'); W(); print('apagou album',g.evaluate('window.__log.slice(-1)[0]'),nomes())
    g.goto(U+'#lixeira'); g.reload(); g.wait_for_selector('[data-a=lselTudo]'); g.tap('[data-a=lselTudo]'); W(); print('lixeira selecionar tudo','Apagar de vez 2' in g.inner_text('main'))
    print('erros',er); b.close()
finally: s.terminate()
from PIL import Image
im=Image.new('RGB',(412*4+24,880),'white')
for i in range(4): im.paste(Image.open(f'/home/claude/work/c{i+1}.png').resize((412,880)),(i*420,0))
im.resize((1180,621)).save('/home/claude/work/apk-telas4.png')
