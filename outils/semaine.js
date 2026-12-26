// Intègre un fichier de textes réécrits : @<n° du matin><m|p|h>, !notice, texte bref, puis #intertitre et paragraphes
const fs=require('fs');const D=JSON.parse(fs.readFileSync('assets/trios.json','utf8'));
for(const b of fs.readFileSync(process.argv[2],'utf8').split(/^@/m).slice(1)){const l=b.trim().split('\n'),n=+l[0].slice(0,-1)-1,v=D[n][l[0].slice(-1)];v.i=l[1].slice(1);v.x=l[2];v.r=1;v.s=[];for(const p of l.slice(3))p[0]=='#'?v.s.push([p.slice(1),'']):v.s[v.s.length-1][1]+=p;
console.log(n+1,v.n,v.s.reduce((a,x)=>a+x[1].split(/\s+/).length,0))}
fs.writeFileSync('assets/trios.json','[\n'+D.map(r=>JSON.stringify(r)).join(',\n')+'\n]\n');
