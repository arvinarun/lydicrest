import React from "react";
const el = React.createElement;
export default function Anatomy({groups,count,goal,openRegion}) {
 const [focus,focusOn]=React.useState(null);
 const svg=el, color=g=>{const t=goal(g)?Math.min(1,count(g)/goal(g)):0;return 'rgb('+[49+129*t,60+159*t,71+177*t].map(Math.round).join(',')+')'};
 const active=g=>groups.includes(g);
 const pairs=[['Neck',114,43],['Chest',105,65],['Biceps',88,88],['Core',111,104],['Lower body',102,172],['Traps',247,49],['Shoulders',269,60],['Back',254,70],['Triceps',274,86],['Forearms',283,116]];
 const y=[25,79,133,187,241];
 function figure(rear,x){
  const node=(d,g,fill)=>el('path',{d,fill:fill||(active(g)?color(g):'#252e36'),stroke:fill?'#647482':'#111b25',strokeWidth:fill?.65:1.1,strokeLinejoin:'round',
    style:{transition:'fill 200ms ease,opacity 200ms ease',cursor:active(g)?'pointer':'default',opacity:focus&&focus!==g?.53:1},
    onMouseEnter:()=>active(g)&&focusOn(g),onMouseLeave:()=>focusOn(null),onClick:()=>active(g)&&openRegion(g)});
  const base=d=>node(d,null,'url(#limb)');
  const contour=d=>el('path',{d,fill:'none',stroke:'#c4e0f7',strokeOpacity:.42,strokeWidth:.7,style:{pointerEvents:'none'}});
  const leg='Lower body',arm=rear?'Triceps':'Biceps';
  const half=flip=>el('g',{transform:'scale('+flip+',1)'},
   base('M0 29L9 30L9 41Q12 46 27 49Q35 50 37 63L42 89Q47 95 49 107L55 128L59 135L59 146L56 150L54 150L51 138L48 143L47 141L48 131L36 110L32 97L24 81L18 103L21 123L26 143L26 166L20 194L22 213L19 230L16 253L16 263L23 275L22 278L10 278L7 274L8 257L5 230L4 210L6 192L2 165L0 147Z'),
   node('M9 34Q6 41 1 50L9 46Z','Neck'),
   rear?node('M1 39L8 40Q10 46 24 49L14 58L1 83Z','Traps'):node('M1 52Q10 48 19 50L25 59L20 71Q14 75 3 72L1 67Z','Chest'),
   node('M21 50Q33 46 36 62L36 69Q30 64 26 64Z','Shoulders'),
   node(rear?'M27 65Q34 64 38 74L41 91L35 86L32 93L26 79Z':'M28 66Q38 65 39 84L36 91L29 85L26 75Z',arm),
   node('M41 91Q47 96 48 108L53 126L49 129L37 106L35 94L43 111L39 99Z','Forearms'),
   contour('M26 61Q34 55 36 66 M37 78L36 85 M45 104L50 121 M51 133L55 131'),
   rear?el('g',null,
     node('M22 53L26 67L21 79L8 72L14 60Z','Back'),
     node('M2 85L9 73L22 80L17 98L10 104L5 116Z','Back'),
     node('M2 91L7 115L17 103L19 122L1 134Z','Back'),
     contour('M1 44L1 80M5 88L18 81M7 115L2 126'),
     node('M2 136L19 122L24 141Q23 154 5 151L1 144Z',leg)
   ):el('g',null,
     node('M13 75L22 72L17 96L19 117L10 123L12 100L10 89Z','Core'),
     ...[0,1,2,3].map(i=>el('g',{key:i,transform:'translate(0 '+(75+i*11)+')'},node(i===3?'M1 0L9 0L7 15L1 24Z':'M1 0L9 1L10 9L1 9Z','Core'))),
     contour('M10 79L20 76M11 85L19 82M12 91L18 88M19 119L2 135M4 56Q12 52 20 56')
   ),
   node(rear?'M7 154L20 151L12 185L9 191L4 167Z':'M10 132L18 125L23 145L16 169L11 178L8 155Z',leg),
   node(rear?'M21 150L25 144L24 165L18 189L14 176Z':'M24 144Q28 163 19 186L14 180Z',leg),
   node(rear?'M4 153L9 181L7 185Z':'M4 145L9 168L12 184L8 189L5 175Z',leg),
   node(rear?'M9 197Q2 209 7 226L12 229L14 205Z':'M18 202Q23 214 17 230L14 249L13 229Z',leg),
   node(rear?'M16 198Q25 210 19 227L15 225Z':'M7 202L11 210L10 238L6 221Z',leg),
   contour('M8 191L12 196L18 191M14 233L12 260M9 266L16 265M18 139L14 154'),
   contour('M0 29L9 30L9 41Q12 46 27 49Q35 50 37 63L42 89Q47 95 49 107L55 128M24 81L18 103L21 123L26 143L26 166L20 194L22 213L19 230L16 253'));
  return el('g',{transform:'translate('+x+' 3) scale(.94 1)'},half(-1),half(1),
   base('M-11 21Q-13 6 0 6Q13 6 11 21L12 19L11 26L9 27L7 33L3 36L-3 36L-7 33L-9 27L-11 26L-12 19Z'),
   contour(rear?'M-9 26Q0 30 9 26':'M-9 18L-7 26L-3 32M9 18L7 26L3 32'),
   el('text',{x:0,y:297,textAnchor:'middle',fill:'#a3b5c5',letterSpacing:2,fontSize:9,fontFamily:'monospace'},rear?'BACK':'FRONT'));
 }
 return el('div',{className:'anatomy'},
   el('svg',{viewBox:'0 0 360 308',width:'100%',role:'img','aria-label':'Weekly completion by region, front and back'},
    el('defs',null,el('linearGradient',{id:'limb'},el('stop',{stopColor:'#26313b'}),el('stop',{offset:'1',stopColor:'#151b22'})),
    el('marker',{id:'pin',viewBox:'0 0 8 8',refX:7,refY:4,markerWidth:6,markerHeight:6,orient:'auto-start-reverse'},el('path',{d:'M0 0L8 4L0 8L2 4Z',fill:'#b0cee4'}))),
    figure(false,120),figure(true,240),
    pairs.map(([g,x,v],i)=>{
     if(!active(g))return null;
     const right=i>=5,yy=y[i%5]+18,s=right?-1:1,start=right?358:2;
     const roads=['M2 43H114','M2 97H62L76 77L94 65H105','M2 151H54L61 123L79 88H88','M2 205H61L99 104H111','M2 259H65L91 172H102','M358 43H305L258 49H247','M358 97H293L280 60H269','M358 151H304L296 100L282 78L266 70H254','M358 205H300L294 137L281 86H274','M358 259H299L290 174L286 116H283'];
          return el('path',{key:g,d:roads[i],fill:'none',stroke:focus===g?'#ecf8ff':'#92b4ce',strokeWidth:focus===g?1.45:.85,strokeOpacity:focus===g?1:.88,strokeLinejoin:'round',pointerEvents:'none',markerEnd:'url(#pin)',style:{pointerEvents:'none'}})
    })),
    pairs.map(([g],i)=>active(g)&&el('button',{key:g,className:'callout '+(i>=5?'right':''),style:{top:(y[i%5]-23)/308*100+'%'},onMouseEnter:()=>focusOn(g),onMouseLeave:()=>focusOn(null),onFocus:()=>focusOn(g),onBlur:()=>focusOn(null),onClick:()=>{focusOn(null);openRegion(g)}},
       el('span',null,g),el('b',null,Math.floor(100*count(g)/goal(g)),el('em',null,'%')))));
}