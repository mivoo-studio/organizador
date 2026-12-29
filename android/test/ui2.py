import subprocess,time
from playwright.sync_api import sync_playwright
MOCK = """
window.__log=[];window.__lixo=[{id:'1700000000000-0',n:'velho.zip',o:'Download/Loja/velho.zip',t:4e8}];
const MAPA={cats:[{id:'videos',total:74e9,qtd:3,arqs:[{c:'Movies/festa.mp4',t:2e9},{c:'Movies/viagem.mp4',t:1e9},{c:'Android/media/x.mp4',t:5e8}]},{id:'zip',total:0,qtd:0,arqs:[]},{id:'imagens',total:0,qtd:0,arqs:[]},{id:'docs',total:0,qtd:0,arqs:[]},{id:'audio',total:0,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:0,qtd:0,arqs:[]}],soma:74e9,lixo:4e8};
const DUPS={grupos:[{t:210e6,arqs:['Movies/festa.mp4','Download/video-<i>recebido<i>.mp4','WhatsApp/x.mp4']},{t:4e6,arqs:['DCIM/a.jpg','Download/a (1).jpg']}]};
const R={mapa:()=>MAPA,dups:()=>DUPS,lixeira:()=>({itens:window.__lixo,total:window.__lixo.reduce((t,x)=>t+x.t,0)}),vazias:()=>({lista:[],ocultas:0})};
let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,livre:74e9}),
 iniciar:k=>{ult[k]=R[k]();setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 moverLista:j=>{window.__log.push(['moverLista',j]);const o=JSON.parse(j);ult.moveu={cat:o.cat,ok:o.idx.filter(i=>i!==2),falhou:o.idx.includes(2)?1:0};setTimeout(()=>chegou('moveu'),30)},
 moverDups:j=>{window.__log.push(['moverDups',j]);ult.moveuDups={n:2,bytes:420e6,falhou:0};setTimeout(()=>chegou('moveuDups'),30)},
 restaurar:j=>{window.__log.push(['restaurar',j]);window.__lixo=[];ult.restaurou={n:1,falhou:0};setTimeout(()=>chegou('restaurou'),30)},
 apagarDeVez:j=>{window.__log.push(['apagarDeVez',j]);window.__lixo=[];ult.apagouDeVez={n:1};setTimeout(()=>chegou('apagouDeVez'),30)},
 apagar:j=>{}};
"""
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8782','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
U='http://localhost:8782/index.html'
try:
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880}); c.add_init_script(MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    def ir(h,sel): g.goto(U+'#'+h); g.reload(); g.wait_for_selector(sel)
    ir('lista/videos','[data-a=sel]'); g.click('[data-a=sel][data-v="0"]'); g.click('[data-a=sel][data-v="2"]'); print('marca','Mover 2 para a lixeira · 2,5 GB' in g.inner_text('main')); g.screenshot(path='/home/claude/work/b1.png')
    g.click('[data-a=moverLista]'); g.click('#f [data-a=moverJa]'); g.wait_for_selector('main .card >> text=lixeira'); t=g.inner_text('main'); print('moveu','1 arquivo foi para a lixeira. 1 não pôde ser movido(s).' in t and 'festa.mp4' not in t and '2 arquivos · 72,0 GB' in t, g.evaluate('window.__log.slice(-1)[0][1]'))
    g.click('a[href="#detalhes"]'); g.wait_for_selector('a[href="#lixeira"]'); print('lixo nos detalhes','2,4 GB' in g.inner_text('main'))
    ir('dups','[data-a=buscarDups]'); g.click('[data-a=buscarDups]'); g.wait_for_selector('[data-a=keep]'); t=g.inner_text('main'); print('dups','Mover 3 cópias para a lixeira · 424,0 MB' in t and '<i>recebido<i>' in t)
    g.click('[data-a=keep][data-v="0:2"]'); g.click('[data-a=pula][data-v="1"]'); g.screenshot(path='/home/claude/work/b2.png'); print('pula','Mover 2 cópias para a lixeira · 420,0 MB' in g.inner_text('main'))
    g.click('[data-a=moverDups]'); g.click('#f [data-a=moverDupsJa]'); g.wait_for_selector('[data-a=buscarDups]'); print('moveu dups',g.evaluate('window.__log.slice(-1)[0][1]'),'2 cópias foram para a lixeira (420,0 MB).' in g.inner_text('main'))
    ir('lixeira','[data-a=lsel]'); t=g.inner_text('main'); print('lixeira','velho.zip' in t and 'Download › Loja' in t and 'Esvaziar lixeira' in t and '1 arquivo · 400,0 MB' in t); g.screenshot(path='/home/claude/work/b3.png')
    g.click('[data-a=lsel]'); g.click('[data-a=restaurar]'); g.wait_for_selector('text=Lixeira vazia'); print('restaurou',g.evaluate('window.__log.slice(-1)[0]'),'1 arquivo restaurado.' in g.inner_text('main'))
    g.evaluate("window.__lixo=[{id:'1700000000001-0',n:'x.bin',o:'x.bin',t:1e6}]"); ir('lixeira','[data-a=esvaziar]'); g.click('[data-a=esvaziar]'); print('confirma','Não dá para desfazer' in g.inner_text('#f')); g.click('#f [data-a=apagarDeVez]'); g.wait_for_selector('text=Lixeira vazia'); print('apagou de vez',g.evaluate('window.__log.pop()'))
    print('erros',er); b.close()
finally: s.terminate()
from PIL import Image
im=Image.new('RGB',(412*3+16,880),'white')
for i in range(3): im.paste(Image.open(f'/home/claude/work/b{i+1}.png'),(i*420,0))
im.resize((940,660)).save('/home/claude/work/apk-telas2.png')
