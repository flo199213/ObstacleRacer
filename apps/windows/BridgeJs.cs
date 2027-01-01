// Das Skript, das die Windows-Hülle in jede Seite einfügt: window.ObstacleShell (gleiche Schnittstelle wie Android/iOS).
// Eigene Datei, damit der Test (tests/) es ohne WinForms erzeugen und im Browser prüfen kann.
namespace ObstacleRacer
{
    static class BridgeJs
    {
        public static string Build(string info, string bleState)
        {
            return "(function(){if(window.top!==window)return;var I=" + Json.Quote(info) + ",BS=" + Json.Quote(bleState) + ";" +
                "function P(fn,a){try{window.chrome.webview.postMessage(JSON.stringify({fn:fn,arg:a==null?null:String(a)}));}catch(e){}}" +
                "function Q(fn){var a=[].slice.call(arguments,1).map(function(x){return x==null?null:String(x);});try{window.chrome.webview.postMessage(JSON.stringify({fn:fn,args:a}));}catch(e){}}" +
                // Antworten des Bluetooth-Bausteins an window.ObstacleBLE (bleshim.js) weiterreichen
                "try{window.chrome.webview.addEventListener('message',function(e){var m=e.data;if(typeof m==='string'){try{m=JSON.parse(m);}catch(x){return;}}" +
                "if(!m||!m.ble)return;if(m.ble.t==='state'){BS=m.ble.v;return;}if(window.ObstacleBLE)window.ObstacleBLE(m.ble);});}catch(e){}" +
                "window.ObstacleShell={info:function(){return I;},restart:function(){P('restart');},setOrientation:function(o){}," +
                "setUpdateUrl:function(u){P('setUpdateUrl',u);return '';},exit:function(){P('exit');}," +
                "bleState:function(){return BS;},bleScan:function(ms){Q('bleScan',ms);},bleStopScan:function(){Q('bleStopScan');}," +
                "bleConnect:function(id,r){Q('bleConnect',id,r);},bleDisconnect:function(id){Q('bleDisconnect',id);}," +
                "bleRead:function(id,s,c,r){Q('bleRead',id,s,c,r);},bleWrite:function(id,s,c,d,w,r){Q('bleWrite',id,s,c,d,w?'1':'0',r);}," +
                "bleNotify:function(id,s,c,on,r){Q('bleNotify',id,s,c,on?'1':'0',r);},saveFile:function(n,t){Q('saveFile',n,t);}};})();";
        }
    }
}
