// Reads the actual Kotlin mesh export. No second implementation of fitting formulas.
const petNames={cat:'Котик',dog:'Собачка',mouse:'Мышка',capybara:'Капибара',rabbit:'Зайчик',fox:'Лисёнок',panda:'Панда'};
const itemNames={none:'Без одежды',blue_shirt:'Синяя футболка',pink_shirt:'Розовая футболка',blue_hoodie:'Синяя толстовка',pink_hoodie:'Розовая толстовка',dress:'Платье',overalls:'Комбинезон',jacket:'Куртка путешественника'};
const assets='../../app/src/main/res/drawable-nodpi/';
const loadImage=src=>new Promise((resolve,reject)=>{const im=new Image();im.onload=()=>resolve(im);im.onerror=reject;im.src=src});

class MeshRenderer{
  constructor(){
    this.canvas=document.createElement('canvas');this.canvas.width=this.canvas.height=960;
    const gl=this.gl=this.canvas.getContext('webgl',{alpha:true,premultipliedAlpha:true,preserveDrawingBuffer:true,antialias:true});
    if(!gl)throw Error('WebGL недоступен');
    const shader=(type,source)=>{let sh=gl.createShader(type);gl.shaderSource(sh,source);gl.compileShader(sh);if(!gl.getShaderParameter(sh,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(sh));return sh};
    const program=this.program=gl.createProgram();
    gl.attachShader(program,shader(gl.VERTEX_SHADER,'attribute vec2 position;attribute vec2 uv;attribute float shade;varying vec2 tex;varying float tint;void main(){gl_Position=vec4((position.x+.1)/1.2*2.-1.,1.-(position.y+.1)/1.2*2.,0.,1.);tex=uv;tint=shade;}'));
    gl.attachShader(program,shader(gl.FRAGMENT_SHADER,'precision mediump float;uniform sampler2D image;varying vec2 tex;varying float tint;void main(){vec4 c=texture2D(image,tex);gl_FragColor=vec4(c.rgb*tint,c.a);}'));
    gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
    this.attributes=['position','uv','shade'].map(name=>({location:gl.getAttribLocation(program,name),buffer:gl.createBuffer()}));
    this.indices=gl.createBuffer();gl.enable(gl.BLEND);gl.blendFuncSeparate(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA,gl.ONE,gl.ONE_MINUS_SRC_ALPHA);
  }
  texture(image){let gl=this.gl,t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.LINEAR);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,image);return t}
  draw(texture,positions,uv,indices,shades){
    let gl=this.gl;gl.clearColor(0,0,0,0);gl.clear(gl.COLOR_BUFFER_BIT);gl.bindTexture(gl.TEXTURE_2D,texture);
    [positions.flat(),uv.flat(),shades||positions.map(()=>1)].forEach((values,i)=>{const a=this.attributes[i];gl.bindBuffer(gl.ARRAY_BUFFER,a.buffer);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(values),gl.STREAM_DRAW);gl.enableVertexAttribArray(a.location);gl.vertexAttribPointer(a.location,i===2?1:2,gl.FLOAT,false,0,0)});
    gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,this.indices);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,new Uint16Array(indices),gl.STREAM_DRAW);gl.drawElements(gl.TRIANGLES,indices.length,gl.UNSIGNED_SHORT,0);gl.finish();return this.canvas;
  }
}

// Same front/back order as PetComposite: body, fitted garment, head and uncovered paws.
function foreground(c,pet,entry,image){
  function restore(path){c.save();c.clip(path);c.drawImage(image,0,0,1000,1000);c.restore()}
  let head=new Path2D();head.rect(0,0,1000,(entry.item==='jacket'?pet.neck[1]+.005:pet.body[1]+.006)*1000);restore(head);
  if(entry.item==='jacket'){
    let n=pet.neck,p=new Path2D();p.moveTo(n[0]*1000,(n[1]-.04)*1000);p.lineTo(n[2]*1000,(n[1]-.04)*1000);p.lineTo(n[2]*1000,(n[1]+.01)*1000);p.quadraticCurveTo((n[0]+n[2])*500,(n[1]+.03)*1000,n[0]*1000,(n[1]+.01)*1000);p.closePath();restore(p);
  }
  for(let i=0;i<2;i++){
    let sh=pet.shoulders[i],paw=pet.paws[i],r=pet.pawRadius,arm=[paw[0]-sh[0],paw[1]-sh[1]],length=Math.hypot(...arm),side=[-arm[1]/length*r[0]*.82,arm[0]/length*r[0]*.82],start=sh.map((x,j)=>x+arm[j]*entry.armFraction),p=new Path2D();
    p.moveTo((start[0]-side[0])*1000,(start[1]-side[1])*1000);p.lineTo((start[0]+side[0])*1000,(start[1]+side[1])*1000);p.lineTo((paw[0]+side[0])*1000,(paw[1]+side[1])*1000);p.lineTo((paw[0]-side[0])*1000,(paw[1]-side[1])*1000);p.closePath();restore(p);
    let foot=new Path2D();foot.ellipse(paw[0]*1000,paw[1]*1000,r[0]*1000,r[1]*1000,0,0,Math.PI*2);restore(foot);
  }
}

(async()=>{
  const data=await fetch('../../app/build/reports/clothing-fit/meshes.json').then(r=>{if(!r.ok)throw Error('Сначала запустите FittedClothingTest');return r.json()});
  const waveData=await fetch('../../app/build/reports/clothing-fit/waves.json').then(r=>r.ok?r.json():null);
  const renderer=new MeshRenderer(),cloth=renderer.texture(await loadImage(assets+'outfits_body.png'));
  const images=Object.fromEntries(await Promise.all(Object.entries(data.pets).map(async([id,p])=>[id,await loadImage(assets+p.file)])));
  const composite=document.createElement('canvas');composite.width=composite.height=1000;const c=composite.getContext('2d');
  const outfit=document.querySelector('#outfit'),pose=document.querySelector('#pose'),grid=document.querySelector('#grid'),status=document.querySelector('#status');
  outfit.innerHTML='<option value="all">Все вещи</option>'+Object.keys(itemNames).map(id=>'<option value="'+id+'">'+itemNames[id]+'</option>').join('');
  const params=new URLSearchParams(location.search);if(params.get('dark')==='1')document.body.classList.add('dark');outfit.value=params.get('item')||'all';pose.value=params.get('pose')||'idle';
  const draw=()=>{
    grid.replaceChildren();let cases=(outfit.value==='none'?Object.keys(data.pets).map(pet=>({pet,item:'none'})):data.cases).filter(x=>(outfit.value==='all'||x.item===outfit.value)&&(!params.get('pet')||x.pet===params.get('pet')));grid.style.gridTemplateColumns='repeat('+Math.min(7,cases.length)+',minmax(0,1fr))';
    for(const entry of cases){
      const pet=data.pets[entry.pet],source=entry.source,shade=entry.uv?.map(p=>1-.08*Math.abs((p[0]-source[0])/(source[2]-source[0])-.5)*2);
      c.clearRect(0,0,1000,1000);c.drawImage(images[entry.pet],0,0,1000,1000);c.save();
      if(entry.hiddenRear?.length){let visible=new Path2D();visible.rect(-100,-100,1200,1200);entry.hiddenRear.forEach((p,i)=>i?visible.lineTo(p[0]*1000,p[1]*1000):visible.moveTo(p[0]*1000,p[1]*1000));visible.closePath();c.clip(visible,'evenodd')}
      if(entry.item!=='none')c.drawImage(renderer.draw(cloth,entry.positions,entry.uv,entry.indices,shade),-100,-100,1200,1200);c.restore();if(entry.item!=='none')foreground(c,pet,entry,images[entry.pet]);
      if(pose.value==='wave'&&!waveData)throw Error('Сначала запустите PetWaveRigTest');
      const frame=pose.value==='wave'?waveData[entry.pet].frames[Number(params.get('waveFrame')||3)]:null;
      const t=renderer.texture(composite),rendered=renderer.draw(t,frame?.body||pet.poses[pose.value],data.bodyUv,data.bodyIndices),article=document.createElement('article');
      if(entry.pet==='panda')article.className='dark';const canvas=document.createElement('canvas');canvas.width=canvas.height=360;const out=canvas.getContext('2d');out.drawImage(rendered,0,0,360,360);
      article.append(canvas);
      const title=document.createElement('h2');title.textContent=petNames[entry.pet];article.append(title);const label=document.createElement('p');label.textContent=itemNames[entry.item];article.append(label);grid.append(article);renderer.gl.deleteTexture(t);
    }
    status.textContent=cases.length+' сочетаний · '+pose.selectedOptions[0].textContent;document.title='READY — Примерка одежды';
  };
  outfit.onchange=draw;pose.onchange=draw;document.querySelector('#theme').onclick=()=>document.body.classList.toggle('dark');draw();
})().catch(e=>{document.querySelector('#status').textContent=e.message;document.title='ERROR — '+e.message;console.error(e)});
