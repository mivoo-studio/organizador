import subprocess,time,json
from playwright.sync_api import sync_playwright
MOCK = """
window.__apagou=null;window.__acesso=true;
const MAPA={cats:[{id:'videos',total:74e9,qtd:812,arqs:[{c:'Movies/festa.mp4',t:2.1e9},{c:'DCIM/Camera/<img src=x onerror=window.xss=1>.mp4',t:9e8}]},{id:'zip',total:4e9,qtd:3,arqs:[{c:'solto.zip',t:4e9}]},{id:'imagens',total:51e9,qtd:9000,arqs:[]},{id:'docs',total:2e9,qtd:1,arqs:[{c:'Documents/a.pdf',t:2e9}]},{id:'audio',total:3e9,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:5e9,qtd:2,arqs:[]}],soma:139e9};
const VAZ={lista:[{c:'Download/Loja/Recebidos',d:1},{c:'Minhas "ideias"',d:0},{c:'Pictures/<b>Temp<b>',d:2}],ocultas:2};
window.App={temAcesso:()=>window.__acesso,pedirAcesso:()=>{window.__pediu=true},espaco:()=>JSON.stringify({total:256e9,livre:74e9}),
 iniciar:k=>setTimeout(()=>chegou(k),50),pegar:k=>JSON.stringify(k==='mapa'?MAPA:k==='vazias'?VAZ:{n:4}),
 apagar:j=>{window.__apagou=j;setTimeout(()=>chegou('apagou'),50)}};
"""
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8780','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880}); c.add_init_script(MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e))); g.on('console',lambda m:m.type=='error' and er.append(m.text))
    g.goto('http://localhost:8780/index.html'); t=g.inner_text('main'); print('inicio','182,0 GB' in t and '71%' in t and 'livres' in t); g.screenshot(path='/home/claude/work/a1.png')
    g.click('a[href="#detalhes"]'); g.wait_for_selector('a[href="#lista/videos"]'); t=g.inner_text('main'); print('detalhes','74,0 GB' in t and '43,0 GB' in t); g.screenshot(path='/home/claude/work/a2.png')
    g.click('a[href="#lista/videos"]'); g.wait_for_selector('[data-a=sel]'); t=g.inner_text('main'); print('lista','festa.mp4' in t and '<img src=x' in t and 'mostrando os 2 maiores' in t, 'xss', g.evaluate('window.xss'), g.locator('main img').count())
    g.go_back(); g.go_back(); g.click('a[href="#vazias"]'); g.click('[data-a=procurar]'); g.wait_for_selector('[data-a=marca]'); t=g.inner_text('main'); print('vazias','3 pastas encontradas' in t and '<b>Temp<b>' in t and 'Apagar 3 marcadas' in t)
    g.click('[data-a=marca][data-v="1"]'); g.screenshot(path='/home/claude/work/a3.png'); g.click('[data-a=confirmar]'); print('confirma','Apagar 2 pastas?' in g.inner_text('#f')); g.click('#f [data-a=apagar]'); g.wait_for_selector('[data-a=procurar]')
    print('apagou',g.evaluate('window.__apagou'),'4 pastas apagadas' in g.inner_text('main'))
    g.click('nav a >> nth=3'); g.wait_for_timeout(200); print('cofre no menu','Criar o PIN do cofre' in g.inner_text('main'))
    g.evaluate('window.__acesso=false;voltou()'); g.goto('http://localhost:8780/index.html#vazias'); g.click('[data-a=permitir]'); print('permissao',g.evaluate('window.__pediu'))
    print('erros',er); b.close()
finally: s.terminate()
from PIL import Image
im=Image.new('RGB',(412*3+16,880),'white')
for i in range(3): im.paste(Image.open(f'/home/claude/work/a{i+1}.png'),(i*420,0))
im.resize((940,660)).save('/home/claude/work/apk-telas.png')
