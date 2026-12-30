# PDF com uma imagem maior que 4 MB numa página (o leitor pedia o pedaço inteiro de uma vez e a ponte recusava: página em branco)
import sys
from playwright.sync_api import sync_playwright
MOCK = """
const D=1766000000000;let ult={};window.__maior=0;
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>'{}',vibrar:()=>{},miniaturas:j=>{},salvarDados:j=>{},iaEstado:()=>'{}',pdfTela:()=>'',
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['folhas.pdf',0,PDF_TAM,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:2,tam:PDF_TAM}),pdfPagina:(id,n)=>{},pdfInfo:()=>JSON.stringify({tam:PDF_TAM,cofre:false,mod:D,local:'DCIM'}),
 // igual à ponte de verdade: recusa pedido maior que 4 MB
 pdfLer:(ini,n)=>{window.__maior=Math.max(window.__maior,n);if(n<=0||n>4*1024*1024)return '';let s='';const fim=Math.min(PDF_TAM,ini+n);for(let i=ini;i<fim;i+=32768)s+=String.fromCharCode.apply(null,PDF_BIN.subarray(i,Math.min(fim,i+32768)));return btoa(s)}};
"""
OK=[0,0]
def ck(nome,cond,extra=''):
  OK[0 if cond else 1]+=1; print(('  ok  ' if cond else '  ERRO '),nome,extra)
dados=open('/home/claude/work/grande.pdf','rb').read()
import base64
with sync_playwright() as p:
  b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
  c.add_init_script("const PDF_TAM=%d,PDF_BIN=Uint8Array.from(atob('%s'),ch=>ch.charCodeAt(0));"%(len(dados),base64.b64encode(dados).decode())+MOCK); g=c.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e)))
  g.goto(sys.argv[1]+'#arquivos'); g.wait_for_selector('[data-a=arqToque]'); g.tap('[data-a=arqToque]'); g.wait_for_selector('.pag canvas',timeout=30000); g.wait_for_timeout(6000)
  r=g.evaluate("""(()=>{const c=document.querySelector('.pag[data-p="0"] canvas'),x=c.getContext('2d'),fundo=[...x.getImageData(Math.floor(c.width*.5),Math.floor(c.height*.6),1,1).data],tarja=[...x.getImageData(Math.floor(c.width*.5),Math.floor(c.height*.125),1,1).data];return {fundo,tarja,maior:window.__maior}})()""")
  ck('página com imagem de mais de 4 MB aparece desenhada (papel amarelado e a tarja escura)',r['fundo'][0]>170 and r['fundo'][2]<215 and r['fundo'][:3]!=[255,255,255] and r['tarja'][0]<110,str(r))
  ck('o leitor nunca pede à ponte um pedaço maior do que ela aceita',r['maior']<=4*1024*1024,str(r['maior']))
  g.evaluate("irPag(1)"); g.wait_for_timeout(3500)
  r2=g.evaluate("""(()=>{const c=document.querySelector('.pag[data-p="1"] canvas');if(!c)return null;const x=c.getContext('2d');return [...x.getImageData(Math.floor(c.width*.5),Math.floor(c.height*.6),1,1).data]})()""")
  ck('a página seguinte (imagem menor) continua aparecendo',r2 is not None and r2[:3]!=[255,255,255] and r2[0]>170,str(r2))
  ck('sem erro de script',not er,str(er[:3])); b.close()
print('TOTAL ok',OK[0],'erros',OK[1])
