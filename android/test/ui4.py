import subprocess,time,json
from playwright.sync_api import sync_playwright
MOCK = """
window.__log=[];const D=1766000000000;
const FS={'':[['DCIM',1,-1,D,2],['Download',1,-1,D,4],['solto.txt',0,300,D,0]],
 'Download':[['Loja & Cia',1,-1,D,2],['contrato.pdf',0,310000,D-1e8,0],['fotos.zip',0,48000000,D-2e8,0],['praia.jpg',0,4200000,D-3e8,0],['<i>x<i>.pdf',0,2000000,D-4e8,0],['recado.m4a',0,900,D,0],['notas.txt',0,40,D,0],['planilha.xlsx',0,7000,D,0]],
 'Download/Loja & Cia':[['a.jpg',0,10,D,0],['b.jpg',0,20,D,0]]};
let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]={itens:[['Download/praia.jpg',4200000,D,0]]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{window.__log.push(['listar',rel]);ult.pasta=FS[rel]?{rel,itens:FS[rel]}:{rel,erro:true};setTimeout(()=>chegou('pasta'),30)},
 arqRenomear:(i,n)=>{window.__log.push(['renomear',i,n]);return n==='ruim'?'{"erro":true}':'{"ok":true}'},
 arqNovaPasta:n=>{window.__log.push(['nova',n]);return '{"ok":true}'},
 arqLixo:j=>{window.__log.push(['lixo',j]);ult.arqMoveu={n:JSON.parse(j).length,falhou:0};setTimeout(()=>chegou('arqMoveu'),30)},
 arqResumo:i=>{ult.resumo={nome:'Loja & Cia',arq:2,pastas:0,bytes:30,mod:D,c:'Download/Loja & Cia'};setTimeout(()=>chegou('resumo'),30)},
 cxVer:i=>{ult.cxVer={i,tipo:'zip',cortado:false,itens:[['praia.jpg',1000,1],['sub/<b>jantar<b>.jpg',2000,1]],total:3000,qtd:3};setTimeout(()=>chegou('cxVer'),30)},
 cxExtrair:i=>{window.__log.push(['extrair',i]);ult.cxFim={pasta:'Download/fotos',inteiros:3,pedacos:0,ruins:0};setTimeout(()=>chegou('cxFim'),30)},
 arqMinis:j=>{const o=JSON.parse(j);window.__log.push(['minis',o.idx.length]);const m={};o.idx.forEach(i=>m[i]='data:image/gif;base64,R0lGODlhAQABAIAAAP///wAAACH5BAEAAAAALAAAAAABAAEAAAICRAEAOw==');ult['amini'+o.id]={rel:o.rel,m};setTimeout(()=>chegou('amini'+o.id),20)},
 arqUrl:i=>'file:///musica.m4a',arqTexto:i=>JSON.stringify({texto:'linha <um> e linha dois',cortado:false}),abrirFora:i=>{window.__log.push(['fora',i]);return true},
 subpastas:rel=>JSON.stringify(FS[rel]?{pastas:FS[rel].filter(x=>x[1]).map(x=>x[0])}:{erro:true}),
 arqMover:(j,d)=>{window.__log.push(['mover',j,d]);ult.arqMoveuPara={n:JSON.parse(j).length,falhou:0,destino:d};setTimeout(()=>chegou('arqMoveuPara'),30)},
 pdfArq:i=>JSON.stringify({paginas:11}),pdfPagina:(id,n)=>{ult['pdf'+id]={n,url:'data:image/gif;base64,R0lGODlhAQABAIAAAP///wAAACH5BAEAAAAALAAAAAABAAEAAAICRAEAOw=='};setTimeout(()=>chegou('pdf'+id),15)},
 miniaturas:j=>{},abrir:j=>{const o=JSON.parse(j);ult['ver'+o.id]={idx:o.idx,url:'data:image/gif;base64,R0lGODlhAQABAIAAAP///wAAACH5BAEAAAAALAAAAAABAAEAAAICRAEAOw=='};setTimeout(()=>chegou('ver'+o.id),20)},
 info:i=>'{}',dados:()=>'{}',salvarDados:j=>true};
"""
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8791','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
U='http://localhost:8791/index.html'
try:
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    cdp=c.new_cdp_session(g); W=lambda ms=250: g.wait_for_timeout(ms); L=lambda: g.evaluate('window.__log.slice(-1)[0]')
    def segura(sel):
      g.locator(sel).first.scroll_into_view_if_needed(); g.wait_for_timeout(150); bb=g.locator(sel).first.bounding_box(); x=bb['x']+bb['width']/2; y=bb['y']+bb['height']/2
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x,'y':y}]}); g.wait_for_timeout(650); cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W()
    nomes=lambda: g.locator('main .card b').all_inner_texts()
    g.goto(U); g.tap('nav a >> nth=2'); g.wait_for_selector('[data-a=arqToque]'); print('raiz',nomes(),'2 pastas · 1 arquivo' in g.inner_text('main'))
    g.tap('[data-a=arqToque] >> nth=1'); W(400); print('entrou',g.evaluate('location.hash'),nomes()); g.screenshot(path='/home/claude/work/f1.png')
    print('sem html',g.locator('main i').count()==0 and '<i>x<i>.pdf' in g.inner_text('main'))
    print('miniaturas pedidas',g.evaluate('window.__log.filter(x=>x[0]==="minis").map(x=>x[1])'),'com imagem:',g.locator('.bola img[src]').count(),'de',g.locator('.bola img').count())
    g.tap('[data-a=arqFiltrar]'); t=g.inner_text('#f'); print('filtro','Só .pdf' in t and 'Só .zip' in t and 'Tamanho' in t); g.tap('#f [data-v=pdf]'); W(); print('so pdf',nomes(),'só .pdf' in g.inner_text('main'))
    g.tap('[data-a=arqFiltrar]'); g.tap('#f [data-a=arqFiltro] >> nth=0'); W(); g.tap('[data-a=arqFiltrar]'); g.tap('#f [data-v=tam]'); W(); print('por tamanho',nomes())
    def linha(n): return f'[data-a=arqToque] >> nth={nomes().index(n)}'
    g.tap(linha('fotos.zip')); W(); t=g.inner_text('#f'); print('toque no zip abre o conteudo','3 arquivos · 3,0 KB' in t and '<b>jantar<b>' in t and 'e mais 1' in t)
    g.tap('#f [data-a=cxTira]'); W(400); print('extraiu',g.evaluate('window.__log.filter(x=>x[0]==="extrair").length'),'3 arquivos extraídos' in g.inner_text('#f')); g.evaluate('fechar()'); W(300)
    g.tap(linha('praia.jpg')); g.wait_for_selector('#v .sl.at img'); print('toque na foto abre direto',g.is_visible('#v') and not g.is_visible('#f')); g.go_back(); W(); print('voltou para arquivos','Arquivos' in g.inner_text('main') and not g.is_visible('#v'))
    g.tap(linha('contrato.pdf')); W(600); print('toque no pdf abre direto',g.locator('#v .pg').count(),'11 pág.' in g.inner_text('#v')); g.tap('[data-x=maisPag]'); W(500); print('mais paginas',g.locator('#v .pg').count()); g.go_back(); W(); print('fechou pdf',not g.is_visible('#v'))
    g.tap(linha('recado.m4a')); W(); print('audio toca dentro do app',g.locator('#f audio').count()==1, g.locator('#f audio').get_attribute('src')); g.tap('#f [data-a=x]'); W(); print('fechar para o audio',g.locator('audio').count()==0)
    g.tap(linha('notas.txt')); W(); print('texto abre dentro do app','linha <um>' in g.inner_text('#f .txt') and g.locator('#f .txt um').count()==0); g.tap('#f [data-a=x]'); W()
    g.tap(linha('planilha.xlsx')); W(); print('outros tipos vao para Abrir com',g.evaluate('window.__log.filter(x=>x[0]==="fora")'))
    segura(linha('contrato.pdf')); t=g.inner_text('#f'); print('segurar mostra opcoes',all(x in t for x in ['Abrir','Copiar','Mover','Abrir com outro app','Renomear','Selecionar vários','Mover para o cofre','Mover para a lixeira']), 'icones:',g.locator('#f .op .oi svg').count()+g.locator('#f .rap svg').count()); g.screenshot(path='/home/claude/work/f2.png')
    g.tap('#f [data-a=arqRen]'); print('renomear sem extensao',g.input_value('#campo')); g.fill('#campo','acordo'); g.tap('#f [data-a=ok]'); W(); print('renomeou',g.evaluate('window.__log.filter(x=>x[0]==="renomear")[0]'))
    segura('[data-a=arqToque] >> nth=0'); t=g.inner_text('#f'); print('segurar pasta','Abrir' in t and 'Detalhes' in t and g.evaluate('location.hash').endswith('Download')); g.tap('#f [data-a=arqInfo]'); W(); t=g.inner_text('#f'); print('info pasta','Arquivos' in t and 'Subpastas' in t and 'Loja & Cia' in t and g.locator('#f .cartao .kv').count()>=5); g.tap('#f [data-a=x]'); W()
    segura('[data-a=arqToque] >> nth=0'); g.tap('#f [data-a=arqSel]'); W(); g.tap('[data-a=arqToque] >> nth=2'); W(); print('selecao','2 de' in g.inner_text('main') and g.locator('main .eng9').count()==1,g.evaluate('location.hash').endswith('Download')); g.tap('.eng9'); g.tap('#mn [data-a=arqSelLixo]'); W(); g.tap('#f [data-a=arqLixoJa]'); W(400); print('lixo',g.evaluate('window.__log.filter(x=>x[0]==="lixo")[0][1]'),'2 arquivos foram para a lixeira' in g.inner_text('main'))
    g.tap('[data-a=arqNova]'); g.fill('#campo','Clientes'); g.tap('#f [data-a=ok]'); W(); print('nova pasta',g.evaluate('window.__log.filter(x=>x[0]==="nova")[0]'))
    segura(linha('contrato.pdf')); g.tap('#f [data-a=arqMovUm]'); W(); t=g.inner_text('#f'); print('seletor','Mover 1 item' in t and 'Armazenamento' in t and 'Mover para cá' in t)
    g.tap('#f [data-a=movEntrar] >> nth=0'); W(); g.tap('#f [data-a=movAqui]'); W(400); print('moveu',g.evaluate('window.__log.filter(x=>x[0]==="mover")[0]'),'1 item movido para "DCIM"' in g.inner_text('main'))
    n0=g.evaluate('window.__log.filter(x=>x[0]==="listar").length'); g.evaluate('A.em=0;voltou()'); W(300); print('voltar ao app atualiza a pasta',g.evaluate('window.__log.filter(x=>x[0]==="listar").length')==n0+1, 'sem botao Atualizar:', g.locator('text=Atualizar').count()==0)
    g.tap('[data-a=arqToque] >> nth=0'); W(400); print('subpasta com & no nome',g.evaluate('decodeURIComponent(location.hash)'),nomes()); g.go_back(); W(); print('voltar sobe',g.evaluate('location.hash'))
    g.tap('main a[href="#arquivos"]'); W(400); print('migalha',g.evaluate('location.hash'),nomes())
    g.goto(U+'#arquivos/Nada'); g.reload(); W(500); print('pasta invalida','Não consegui abrir esta pasta' in g.inner_text('main'))
    print('erros',er); b.close()
finally: s.terminate()
from PIL import Image
im=Image.new('RGB',(412*2+8,880),'white')
for i in range(2): im.paste(Image.open(f'/home/claude/work/f{i+1}.png'),(i*420,0))
im.save('/home/claude/work/apk-telas6.png')
