package com.straypex.airos;

/** Air Emülatör sayfası (Air Web içinde açılır). Oyun motoru: EmulatorJS (açık kaynak, GPL-3). */
final class Emu {
    private Emu() { }

    static final String HTML = """
<!doctype html><html lang="tr"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover">
<title>Air Emülatör</title>
<style>
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{margin:0;height:100%;background:#06080e;color:#fff;font-family:system-ui,-apple-system,Roboto,sans-serif}
body{background:radial-gradient(120% 60% at 10% 0%,#13306b 0%,#06080e 55%),#06080e}
#home{padding:26px 18px 40px;max-width:640px;margin:0 auto}
.logo{width:54px;height:54px;border-radius:16px;display:grid;place-items:center;font-size:28px;
 background:linear-gradient(135deg,rgba(255,255,255,.28),rgba(255,255,255,.06));border:1px solid rgba(255,255,255,.25);
 box-shadow:inset 0 1px 0 rgba(255,255,255,.5),0 10px 30px rgba(10,132,255,.35);backdrop-filter:blur(10px)}
h1{font-size:32px;margin:16px 0 4px;font-weight:700;letter-spacing:-.5px}
.sub{color:rgba(255,255,255,.62);font-size:14.5px;line-height:1.45}
.pick{margin-top:22px;display:flex;align-items:center;justify-content:center;gap:10px;height:60px;border-radius:20px;
 background:linear-gradient(135deg,#0a84ff,#5e5ce6);font-size:18px;font-weight:650;box-shadow:0 14px 34px rgba(10,132,255,.4);
 border:1px solid rgba(255,255,255,.25);transition:transform .15s}
.pick:active{transform:scale(.97)}
.sec{margin:26px 4px 10px;font-size:12px;font-weight:650;letter-spacing:.08em;color:rgba(255,255,255,.5)}
.grid{display:grid;grid-template-columns:repeat(2,1fr);gap:10px}
.sys{padding:13px 14px;border-radius:18px;background:linear-gradient(160deg,rgba(255,255,255,.10),rgba(255,255,255,.03));
 border:1px solid rgba(255,255,255,.12);box-shadow:inset 0 1px 0 rgba(255,255,255,.12);transition:transform .15s,border-color .2s}
.sys:active{transform:scale(.97)}
.sys b{display:block;font-size:15px}.sys span{font-size:12px;color:rgba(255,255,255,.55)}
.sys.on{border-color:#0a84ff;background:linear-gradient(160deg,rgba(10,132,255,.32),rgba(10,132,255,.10))}
.note{color:rgba(255,255,255,.45);font-size:12px;margin-top:22px;line-height:1.6}
#play{position:fixed;inset:0;display:none;background:#000}
#game{width:100%;height:100%}
#back{position:fixed;top:calc(env(safe-area-inset-top) + 10px);left:10px;z-index:99;display:none;padding:8px 14px;border-radius:14px;
 background:rgba(20,22,30,.55);border:1px solid rgba(255,255,255,.2);color:#fff;font-size:14px;backdrop-filter:blur(8px)}
#msg{margin-top:14px;color:#ff9f0a;font-size:13.5px;min-height:18px}
</style></head><body>
<div id="home">
 <div class="logo">🎮</div>
 <h1>Air Emülatör</h1>
 <div class="sub">Telefonundaki oyun dosyasını (ROM) seç, direkt burada oyna. Dokunmatik tuşlar ekranda çıkar.</div>
 <label class="pick">📂 Oyun dosyası seç<input id="f" type="file" style="display:none"></label>
 <div id="msg"></div>
 <div class="sec">SİSTEM · otomatik seçilir</div>
 <div class="grid" id="g"></div>
 <div class="note">Desteklenen dosyalar: .nes .sfc .smc .gba .gb .gbc .n64 .z64 .v64 .nds .md .gen .smd .sms .gg .a26 .pce .pbp .chd, ayrıca .zip (sistemi elle seç).<br>
 Kayıtlar bu telefonda saklanır. Air OS oyun dosyası içermez; sahip olduğun oyunları kullan.<br>Oyun motoru: EmulatorJS (açık kaynak). İlk açılışta internet gerekir.</div>
</div>
<button id="back" onclick="location.reload()">‹ Oyunlar</button>
<div id="play"><div id="game"></div></div>
<script>
var S=[['auto','Otomatik','Dosya uzantısından'],['nes','NES','Famicom'],['snes','SNES','Super Nintendo'],['gba','GBA','Game Boy Advance'],
['gb','Game Boy','GB / GBC'],['n64','N64','Nintendo 64'],['nds','DS','Nintendo DS'],['psx','PS1','PlayStation'],
['segaMD','Mega Drive','Sega Genesis'],['segaMS','Master System','Sega'],['segaGG','Game Gear','Sega'],['pce','PC Engine','TurboGrafx'],['atari2600','Atari 2600','Atari']];
var EXT={nes:'nes',fds:'nes',unf:'nes',sfc:'snes',smc:'snes',gba:'gba',gb:'gb',gbc:'gb',n64:'n64',z64:'n64',v64:'n64',nds:'nds',
md:'segaMD',gen:'segaMD',smd:'segaMD',sms:'segaMS',gg:'segaGG',a26:'atari2600',pce:'pce',pbp:'psx',chd:'psx'};
var sel='auto',g=document.getElementById('g'),msg=document.getElementById('msg');
function draw(){g.innerHTML='';S.forEach(function(s){var d=document.createElement('div');d.className='sys'+(s[0]==sel?' on':'');
d.innerHTML='<b>'+s[1]+'</b><span>'+s[2]+'</span>';d.onclick=function(){sel=s[0];draw();};g.appendChild(d);});}
draw();
document.getElementById('f').onchange=function(){var file=this.files&&this.files[0];if(!file)return;
var n=file.name,i=n.lastIndexOf('.'),ext=i>0?n.substring(i+1).toLowerCase():'';
var core=sel!='auto'?sel:EXT[ext];
if(!core){msg.textContent='Bu dosyanın sistemi anlaşılamadı. Aşağıdan sistemi seçip dosyayı tekrar seç.';this.value='';return;}
start(file,core,i>0?n.substring(0,i):n);};
function start(file,core,name){document.getElementById('home').style.display='none';
document.getElementById('play').style.display='block';document.getElementById('back').style.display='block';
window.EJS_player='#game';window.EJS_core=core;window.EJS_gameName=name;window.EJS_gameUrl=file;
window.EJS_pathtodata='https://cdn.emulatorjs.org/stable/data/';window.EJS_startOnLoaded=true;window.EJS_color='#0a84ff';
var s=document.createElement('script');s.src=window.EJS_pathtodata+'loader.js';
s.onerror=function(){alert('Emülatör yüklenemedi. İnternet bağlantını kontrol et.');location.reload();};
document.body.appendChild(s);}
</script></body></html>
""";
}
