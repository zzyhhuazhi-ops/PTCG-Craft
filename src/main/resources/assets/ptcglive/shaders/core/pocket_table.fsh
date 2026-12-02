#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform float HasOpponentMat;
uniform float Material;
uniform float SelectionDim;
uniform vec4 OwnA;
uniform vec4 OwnB;
uniform vec3 OwnC;
uniform vec4 OpponentA;
uniform vec4 OpponentB;
uniform vec3 OpponentC;
uniform vec4 Environment;
uniform vec2 TurnTiles;
uniform float WaterArrival;
in vec2 uv;
in vec4 tint;
in vec2 tablePlane;
in vec2 matUv;
in vec3 layoutCoord;
flat in int planeMotif;
noperspective in vec2 screenUv;
out vec4 fragColor;
// Per-fragment override only for the Live mat; cards and the outside background
// continue to use their normal weights. No extra textures or source-weight uploads.
float waterReveal=-1.0;
vec3 unlitSurface=vec3(0);
float reversePrint=0.0;
vec2 surfaceCoordinates(){
    vec2 p=planeMotif==1?matUv:screenUv;
    p.x=mix(p.x,1.0-p.x,reversePrint);
    return p;
}
vec2 tableCoordinates(){return planeMotif==1?layoutCoord.xy/max(layoutCoord.z,.0001):screenUv;}
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.0),f.x),f.y);}
float hexEdge(vec2 p){
    vec2 r=vec2(1.0,1.73205),a=mod(p,r)-r*.5,b=mod(p-r*.5,r)-r*.5;
    vec2 h=dot(a,a)<dot(b,b)?a:b;return .5-max(abs(h.x),dot(abs(h),vec2(.5,.866025)));
}
float weight(int i,float side){
    float current;
    if(i<4)current=mix(OpponentA[clamp(i,0,3)],OwnA[clamp(i,0,3)],side);
    else if(i<8)current=mix(OpponentB[clamp(i-4,0,3)],OwnB[clamp(i-4,0,3)],side);
    else current=mix(OpponentC[clamp(i-8,0,2)],OwnC[clamp(i-8,0,2)],side);
    if(waterReveal<0.0)return current;
    float target=i==2?1.0:0.0;
    if(waterReveal>=1.0)return target;
    // Invert the existing smooth transition to retain its actual source mixture
    // ahead of the crest, including an interrupted transition containing water.
    float blend=WaterArrival*WaterArrival*(3.0-2.0*WaterArrival);
    float source=clamp((current-target*blend)/max(1.0-blend,.0001),0.0,1.0);
    return mix(source,target,waterReveal);
}
// Stable engine type IDs. These are original materials; no commercial game textures are sampled.
vec3 palette(int id){
    if(id==0)return vec3(.20,.77,.40);
    if(id==1)return vec3(1.0,.33,.10);
    if(id==2)return vec3(.12,.64,.98);
    if(id==3)return vec3(1.0,.84,.20);
    if(id==4)return vec3(.72,.12,.92);
    if(id==5)return vec3(.78,.47,.22);
    if(id==6)return vec3(.26,.42,.60);
    if(id==7)return vec3(.64,.78,.86);
    if(id==8)return vec3(.78,.66,.26);
    if(id==10)return vec3(.98,.43,.71);
    return vec3(.67,.77,.88);
}
float pattern(int id,vec2 p,float t){
    vec2 cell=floor(p),q=fract(p)-.5;float seed=hash(cell);
    if(id==0){
        q=mat2(.8,-.6,.6,.8)*q;float leaf=1.0-smoothstep(.20,.30,length(q*vec2(1.4,.7)));
        float vein=1.0-smoothstep(.012,.028,abs(q.x));return leaf*(.22+vein*.40)*(.75+.25*sin(t*.5+seed*6.28));
    }
    if(id==1){float lava=1.0-smoothstep(.018,.075,abs(sin(p.x*2.4+noise(p*1.7)*3.0)*cos(p.y*2.2)));
        return lava*(.35+.4*noise(p*1.2+vec2(0,-t*.13)));}
    if(id==2){float waves=sin(p.x*3.4+t*.4+sin(p.y*2.1-t*.23))*sin(p.y*3.0-t*.3+sin(p.x));
        float bubble=1.0-smoothstep(.008,.027,abs(length(q+vec2(0,sin(t*.23+seed*6.28)*.12))-(.07+seed*.12)));
        return pow(max(0.0,waves),4.0)*.7+bubble*.22;}
    if(id==3){float kink=sin(p.y*3.0)+sin(p.y*7.0)*.32;float arc=1.0-smoothstep(.018,.055,abs(sin(p.x*1.1+kink*.22)));
        return arc*(.24+.28*sin(t*.6+p.y)*sin(t*.6+p.y));}
    if(id==4){vec2 d=p-vec2(9.0,Environment.w*.43);float orbit=length(d);
        float spiral=.5+.5*sin(orbit*1.35-atan(d.y,d.x)*2.0+t*.17);
        return pow(spiral,2.0)*.95;}
    if(id==5){return (1.0-smoothstep(.015,.075,hexEdge(p+noise(p)*.22)))*.5+noise(p*5.0)*.12;}
    if(id==6){return noise(p*.7+vec2(t*.018,-t*.025))*noise(p*1.4-vec2(t*.03,0))*.65;}
    if(id==7){float line=1.0-smoothstep(.006,.018,min(abs(q.x),abs(q.y)));return line*.35+sin(p.x*95.0)*.025;}
    if(id==8){return (1.0-smoothstep(.025,.065,hexEdge(p*1.4)))*(.3+.2*sin(p.y*2.0+t*.25));}
    if(id==10){vec2 s=abs(q);return pow(max(0.0,1.0-(s.x+s.y)*3.5),5.0)*(.35+.2*sin(t*.4+seed*6.28));}
    return noise(p*.8)*.1;
}
// Printed material families share the Live arena lighting; type changes blend materials,
// rather than laying a pastel tint over the same neutral floor. No extra textures or passes.
vec3 cellSample(vec2 p);
float cellBoundary(vec2 p);
// Six unequal planes produce chipped basalt, retaining the existing nearest-cell search.
vec3 basaltFacet(vec2 delta,vec2 center,float radius){
    float seed=hash(floor(center)+83.0),rotation=seed*6.283185;
    vec3 nearest=vec3(-10,0,0);
    for(int face=0;face<6;face++){
        float variation=hash(vec2(seed*31.0,float(face)));
        float angle=rotation+float(face)*1.047198+(variation-.5)*.22;
        vec2 normal=vec2(cos(angle),sin(angle));
        float distanceToFace=dot(-delta,normal)-radius*(.82+.20*variation);
        if(distanceToFace>nearest.x)nearest=vec3(distanceToFace,normal);
    }
    return nearest;
}
vec3 typeSurface(int id,vec2 p,float t){
    float broad=noise(p*.65),grain=noise(p*32.0);
    if(id==0){
        vec3 grass=mix(vec3(.065,.33,.15),vec3(.09,.43,.22),broad);
        // Three bounded layers of tapered blades share the table plane and ambient clock.
        vec2 g=p*vec2(4.8,2.9);
        g+=vec2(noise(g*.47),noise(g*.47+17.0))*.90;
        vec2 pixel=max(fwidth(g),vec2(.01));
        for(int layer=0;layer<3;layer++){
            vec2 samplePoint=g+vec2(float(layer)*.47,float(layer)*.53);
            samplePoint.x+=hash(vec2(floor(samplePoint.y),float(layer)))*3.0;
            vec2 cell=floor(samplePoint),q=fract(samplePoint);
            float seed=hash(cell+float(layer)*31.0);
            float bladeHeight=min(.98,(.62+.36*seed)*(.84+.22*broad));
            float v=(q.y-(1.0-bladeHeight))/bladeHeight;
            float wind=sin(p.x*.40+p.y*.23+t*.65+seed)*.07;
            float center=.30+.40*hash(cell+13.0)+(1.0-v)*(1.0-v)*(.12+.32*(broad-.5)+wind+(hash(cell+43.0)-.5)*.35);
            float stem=clamp(v,0.0,1.0);
            float bladeWidth=(.10+.18*hash(cell+7.0))*pow(stem,.65)*(1.0-.60*stem);
            float distance=abs(q.x-center);
            float blade=(1.0-smoothstep(bladeWidth,bladeWidth+pixel.x*.7,distance))
                *smoothstep(-pixel.y,pixel.y,v);
            vec3 leaf=mix(vec3(.28,.68,.39),vec3(.07,.40,.18),clamp(v,0.0,1.0));
            leaf*=(.85+.28*seed)*(.92+.14*broad);
            leaf+=vec3(.08,.16,.10)*(1.0-smoothstep(.015,.07,abs(q.x-center+bladeWidth*.35)))*(1.0-v)*.7;
            grass=mix(grass,leaf,blade);
        }
        vec2 emblem=(surfaceCoordinates()-vec2(.5,.435))*vec2(1.0,.74);
        float patchEdge=length(emblem)-.185+(noise(p*2.1)-.5)*.009+(noise(p*8.4)-.5)*.006;
        float pathEdge=max(abs(emblem.y)-.0035,abs(emblem.x)-.32);
        float soilEdge=min(patchEdge,pathEdge);
        float soilMask=1.0-smoothstep(-.0015,.0025,soilEdge);
        vec3 soil=mix(vec3(.485,.385,.240),vec3(.63,.59,.48),smoothstep(-.008,.008,emblem.y));
        soil+=(noise(p*2.2)-.5)*.04+(grain-.5)*.065;
        vec2 stoneUv=p*4.0,stoneCell=floor(stoneUv),stoneLocal=fract(stoneUv)-.5;
        float stoneSeed=hash(stoneCell+61.0);
        // Unequal pebbles sit just inside the soil fringe, with a shaded base
        // and an upper-left highlight rather than uniformly tiny painted dots.
        stoneLocal-=vec2(sin(stoneSeed*23.0),cos(stoneSeed*17.0))*.13;
        vec2 stonePoint=stoneLocal*vec2(1.0,1.15+stoneSeed*.5);
        float stoneDistance=length(stonePoint),stoneRadius=.16+.17*stoneSeed;
        float stoneAa=max(fwidth(stoneDistance),.015);
        float fringe=step(.62,stoneSeed)*(1.0-smoothstep(.004,.020,abs(patchEdge+.010)));
        float stone=1.0-smoothstep(stoneRadius-stoneAa,stoneRadius+stoneAa,stoneDistance);
        float shadow=1.0-smoothstep(stoneRadius,stoneRadius+.10,length(stonePoint-vec2(.035,.06)));
        soil*=1.0-shadow*fringe*.24;
        vec3 normal=normalize(vec3(stonePoint/stoneRadius,.65));
        float light=max(0.0,dot(normal,normalize(vec3(-.55,-.7,1.0))));
        vec3 pebble=mix(vec3(.25,.25,.19),vec3(.68,.65,.52),light);
        soil=mix(soil,pebble,stone*fringe);
        grass+=vec3(0,.045,.008)+vec3(.018,.015,.026)*smoothstep(-.15,.25,emblem.x);
        grass*=1.0-.30*exp(-abs(soilEdge)*190.0);
        return mix(grass,soil,soilMask);
    }
    if(id==1){
        // Wide molten lanes carry smaller islands; the outer banks retain large boulders.
        float laneDistance=abs(abs(p.x-9.0)-3.4)+(noise(p*.8)-.5)*.55;
        float lane=1.0-smoothstep(.55,1.45,laneDistance);
        vec2 warp=vec2(noise(p*.9),noise(p*.9+7.0))*.25;
        vec3 coarse=cellSample(p*.55+warp),fine=cellSample(p*.82+warp+13.0);
        vec2 coarseCenter=p*.55+warp+coarse.xy,fineCenter=p*.82+warp+13.0+fine.xy;
        float coarseSeed=hash(floor(coarseCenter)+83.0),fineSeed=hash(floor(fineCenter)+83.0);
        float coarseRadius=.50+.16*coarseSeed;
        vec3 coarseFacet=basaltFacet(coarse.xy,coarseCenter,coarseRadius);
        float coarseDistance=max(mix(coarseFacet.x,length(coarse.xy)-coarseRadius*.96,.28),.015-coarse.z*.65);
        float islandRadius=.22+.28*fineSeed;
        vec3 fineFacet=basaltFacet(fine.xy,fineCenter,islandRadius);
        float islandDistance=max(mix(fineFacet.x,length(fine.xy)-islandRadius*.96,.42),.015-fine.z*.65);
        float distanceToRock=mix(coarseDistance,islandDistance,lane)+(noise(p*5.7)-.5)*.035;
        float molten=smoothstep(-.065,.055,distanceToRock);
        float hot=smoothstep(-.01,.15,distanceToRock);
        float bevel=1.0-smoothstep(-.20,-.035,distanceToRock);
        vec2 coarseNormal=mix(coarseFacet.yz,normalize(-coarse.xy+vec2(.001)),.28);
        vec2 fineNormal=mix(fineFacet.yz,normalize(-fine.xy+vec2(.001)),.42);
        vec2 normal=normalize(mix(coarseNormal,fineNormal,lane)+vec2(.001));
        float lighting=.60+.40*bevel+.40*dot(normal,vec2(-.6,-.8))*(1.0-bevel);
        vec3 stone=mix(vec3(.085,.088,.102),vec3(.20,.18,.17),broad)*lighting;
        // Mirrored sampling joins edges continuously without requiring a repeat sampler.
        // Detail stays in table space, so it does not swim when the camera moves.
        vec2 detailUv=1.0-abs(fract(p*.16+vec2(.17,.31))*2.0-1.0);
        float rockDetail=textureLod(Sampler1,detailUv,0.0).r;
        stone*=.78+rockDetail*1.1;
        stone+=noise(p*8.0)*.012+grain*.012;
        float fracture=1.0-smoothstep(.009,.035,abs(noise(p*4.0)-.51));
        stone-=fracture*.018*bevel;
        stone+=vec3(.030,.025,.020)*bevel;
        float lip=exp(-abs(distanceToRock+.025)*38.0);
        stone+=vec3(.065,.043,.027)*lip*(.5+.5*dot(normal,vec2(-.6,-.8)));
        float thermalNoise=noise(p*1.15+vec2(t*.028,t*.012));
        float fineHeat=noise(p*4.5+vec2(-t*.06,t*.025));
        float heat=(.15+.85*lane)*(.18+.82*thermalNoise*thermalNoise)*(.82+.30*fineHeat);
        vec3 lava=mix(vec3(.30,.045,.008),vec3(.95,.22,.008),heat);
        lava=mix(lava,vec3(1.20,.65,.055),hot*heat*.70);
        // Unequal hot rims hug the stones; broad molten interiors remain darker.
        float edgeHeat=exp(-abs(distanceToRock-.025)*20.0)*(.25+.75*thermalNoise)*(.4+.6*fineHeat);
        lava+=vec3(.55,.25,.025)*edgeHeat;
        vec3 rockLava=mix(stone,lava,molten)+vec3(.40,.095,.005)*exp(-abs(distanceToRock)*15.0)*heat;
        vec2 emblem=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float disk=1.0-smoothstep(.170,.174,length(emblem));
        float radius=length(emblem);
        vec3 emblemStone=mix(vec3(.115,.12,.135),vec3(.22,.185,.20),smoothstep(-.002,.002,emblem.y));
        emblemStone+=noise(p*1.6)*.026+grain*.009;
        emblemStone+=vec3(.060,.027,.018)*exp(-abs(radius-.168)*500.0);
        float buttonRing=1.0-smoothstep(.001,.003,abs(radius-.043));
        float divider=(1.0-smoothstep(.001,.002,abs(emblem.y)))*smoothstep(.044,.047,radius);
        emblemStone+=vec3(.45,.10,.005)*(divider+buttonRing*.25);
        emblemStone-=vec3(.025)*buttonRing;
        vec3 surface=mix(rockLava,emblemStone,disk);
        // Sparse, deterministic embers cross the printed medallion as well as the lava.
        for(int i=0;i<8;i++){
            float seed=hash(vec2(float(i),59.0)),life=fract(t*.13+seed);
            vec2 center=vec2(2.0+14.0*hash(vec2(float(i),71.0)),8.0-life*6.0);
            center.x+=sin(t*.3+seed*6.283185)*.15;
            float angle=(seed-.5)*1.5+.25*sin(t*.9+seed*6.283185);
            vec2 q=p-center;q=mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*q;
            bool dotSpark=seed<.32;
            q*=dotSpark?vec2(38):vec2(70,11.0+seed*9.0);
            float spark=exp(-dot(q,q))*sin(life*3.141593);
            surface+=(dotSpark?vec3(1.2,.86,.25):vec3(1.15,.18,.045))*spark;
        }
        return surface-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012*disk*smoothstep(-.003,.003,emblem.y));
    }
    if(id==2)return vec3(.045,.24,.60);
    if(id==3){
        // Live storm arena: dark wet rocks, sparse blue-white cracks and a metal medallion.
        vec2 warp=vec2(noise(p*.9),noise(p*.9+11.0))*.48;
        vec2 rockUv=p*vec2(1.18,1.04)+warp;
        vec3 rockCell=cellSample(rockUv);
        float faceSeed=.5+.5*sin(dot(floor(rockUv+rockCell.xy),vec2(19.7,73.2)));
        float edge=rockCell.z;
        float roundness=mix(length(rockCell.xy*vec2(1.05,.92)),max(abs(rockCell.x),dot(abs(rockCell.xy),vec2(.5,.866025))),.20);
        edge=min(edge,(.49+.13*faceSeed-roundness)*.8);
        vec2 normal=normalize(mix(rockCell.xy,sign(rockCell.xy)*vec2(.5,.866025),.15)+vec2(.0001));
        float lip=exp(-edge*17.0)*(1.0-smoothstep(.65,.9,roundness));
        float stoneShape=smoothstep(.006,.065,edge);
        float flash=pow(max(0.0,sin(t*2.1+.8)),12.0)*.65;
        // Each stone has a broad tilted face and a steeper wet bevel. Localized
        // specular reflections replace the broad gritty blue noise of dry rock.
        float bevelWeight=1.0-smoothstep(.025,.10+.10*faceSeed,edge);
        vec2 faceTilt=vec2(sin(faceSeed*9.0),cos(faceSeed*7.0))*.28;
        vec3 wetNormal=normalize(vec3(mix(faceTilt-normal*.12,-normal*.72,bevelWeight),1.0));
        vec3 lightDirection=normalize(vec3(-.55,-.40,.80));
        float diffuse=max(0.0,dot(wetNormal,lightDirection));
        vec3 rocks=mix(vec3(.12,.135,.17),vec3(.19,.205,.24),faceSeed);
        rocks=mix(vec3(.065,.075,.105),rocks*(.63+.42*diffuse),stoneShape);
        // Reuse the original basalt detail in table space: a single bounded texture sample.
        vec2 detailUv=1.0-abs(fract(p*.19+vec2(.37,.13))*2.0-1.0);
        float detail=textureLod(Sampler1,detailUv,0.0).r;
        rocks*=.90+detail*.35;
        vec3 halfVector=normalize(lightDirection+normalize(vec3(.10,-.25,1.0)));
        float glint=pow(max(0.0,dot(wetNormal,halfVector)),28.0+faceSeed*18.0)*stoneShape;
        glint*=(.45+.55*bevelWeight)*(.40+.90*faceSeed);
        rocks+=vec3(.16,.32,.45)*glint*(.75+flash*.8)*(.65+detail);
        rocks+=vec3(.025,.055,.085)*lip*stoneShape*max(0.0,dot(-normal,vec2(-.7,-.7)))*smoothstep(.30,.66,detail);
        vec2 bolt=mat2(.8,.6,-.6,.8)*p;
        float row=bolt.y*2.8,segment=floor(row);
        float zig=mix(hash(vec2(segment,4)),hash(vec2(segment+1.0,4)),fract(row))*1.4;
        float crackDistance=abs(sin(bolt.x*.65+zig));
        float broken=smoothstep(.36,.62,noise(p*.65+vec2(t*.20,0)));
        float crack=(1.0-smoothstep(.012,.045,crackDistance))*broken;
        rocks+=vec3(.19,.22,.20)*crack*(.16+flash);
        rocks+=vec3(.035,.047,.065)*noise(p*1.7+vec2(t*.03,-t*.02));
        vec2 emblem=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(emblem),disk=1.0-smoothstep(.183,.187,radius);
        float hexDistance=hexEdge(p*2.0),aa=max(fwidth(hexDistance),.008);
        float hexLine=1.0-smoothstep(.025,.025+aa,hexDistance);
        vec3 plate=mix(vec3(.050,.064,.075),vec3(.13,.14,.155),smoothstep(-.012,.012,emblem.y));
        plate-=hexLine*.035*(1.0-smoothstep(-.002,.002,emblem.y));
        plate+=vec3(.035,.045,.055)*exp(-abs(hexDistance-.055)*85.0)*(1.0-smoothstep(-.002,.002,emblem.y));
        plate+=noise(p*21.0)*.006;
        float outer=exp(-abs(radius-.178)*650.0),inner=exp(-abs(radius-.161)*700.0);
        plate+=vec3(.26,.29,.31)*outer+vec3(.075,.09,.105)*inner;
        float bevel=smoothstep(.161,.169,radius)*(1.0-smoothstep(.175,.184,radius));
        plate+=vec3(.035,.043,.050)*bevel;
        float seam=(1.0-smoothstep(.001,.004,abs(emblem.y)))*smoothstep(.043,.046,radius);
        plate-=seam*.045;
        float button=1.0-smoothstep(.041,.043,radius);
        plate=mix(plate,vec3(.09,.105,.115),button);
        plate+=vec3(.06,.075,.085)*exp(-abs(radius-.038)*1100.0);
        plate=mix(plate,vec3(.045,.063,.075),1.0-smoothstep(.019,.021,radius));
        // Reference perimeter lattice fades out toward the central rock bed.
        float perimeter=smoothstep(.235,.37,abs(emblem.x));
        float latticeDistance=hexEdge(p*1.4);
        float lattice=1.0-smoothstep(.012,.012+max(fwidth(latticeDistance),.008),latticeDistance);
        rocks+=vec3(.025,.025,.016)*lattice*perimeter;
        float socket=length(emblem-vec2(0,.163));
        plate=mix(plate,vec3(.025,.040,.055),1.0-smoothstep(.0055,.0075,socket));
        plate+=vec3(.13,.15,.17)*exp(-abs(socket-.009)*1300.0);
        return mix(rocks,plate,disk);
    }
    if(id==4){
        // Live psychic arena: a glassy, mist-filled medallion within a soft violet halo.
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(e),aa=max(fwidth(radius),.0006);
        vec2 drift=vec2(t*.020,-t*.014);
        float vapor=noise(p*.8+drift)*.65+noise(p*1.7-drift)*.35;
        float halo=exp(-pow((radius-.240+(vapor-.5)*.020)/.040,2.0));
        halo+=.80*exp(-pow((radius-.365+(vapor-.5)*.025)/.048,2.0));
        vec3 field=vec3(.055,.004,.10)+vec3(.42,.004,.48)*halo;
        field+=vec3(.045,.002,.07)*exp(-pow((radius-.225)/.09,2.0));
        vec2 q=e/.176;
        float depth=sqrt(max(0.0,1.0-dot(q,q)));
        vec3 normal=normalize(vec3(q,depth));
        vec2 cloudUv=q*3.5+vec2(noise(q*2.0+drift),noise(q*2.0+drift+17.0))*.8;
        float cloud=noise(cloudUv+drift)*.65+noise(cloudUv*2.6-drift)*.35;
        float lower=smoothstep(-.004,.004,e.y);
        vec3 glass=mix(vec3(.075,.045,.17),vec3(.29,.13,.60),lower);
        glass+=vec3(.065,.045,.12)*smoothstep(.40,.76,cloud);
        glass+=vec3(.23,.23,.26)*pow(max(0.0,dot(normal,normalize(vec3(-.6,-.5,.5)))),7.0);
        float edge=pow(1.0-depth,3.0);
        float reflection=pow(max(0.0,dot(normal,normalize(vec3(-.43,.35,.83)))),32.0)*.80
            +pow(max(0.0,dot(normal,normalize(vec3(.985,-.04,.16)))),48.0);
        reflection+=pow(max(0.0,dot(normal,normalize(vec3(.75,.52,.40)))),44.0)*.65;
        glass+=vec3(.82,.82,.95)*reflection;
        glass+=vec3(.22,.20,.39)*edge;
        float dust=noise(cloudUv*9.0+drift)*.65+noise(cloudUv*23.0-drift)*.35;
        float nebula=smoothstep(.40,.66,cloud)*smoothstep(.42,.76,dust);
        glass+=vec3(.24,.15,.31)*nebula*mix(.26,.75,lower);
        vec2 cell=floor(cloudUv*9.0),local=fract(cloudUv*9.0)-.5;
        float stars=(1.0-smoothstep(.02,.13,length(local)))*step(.97,hash(cell));
        glass+=vec3(.42,.40,.53)*stars*(.65+.35*sin(t*.8+hash(cell+11.0)*6.28));
        float button=1.0-smoothstep(.040,.043,radius);
        glass=mix(glass,vec3(.085,.05,.16)+cloud*.10,button);
        glass-=vec3(.025)*(1.0-smoothstep(.001,.003,abs(e.y)))*(1.0-button);
        float latticeDistance=hexEdge(p*1.4);
        float lattice=1.0-smoothstep(.012,.012+max(fwidth(latticeDistance),.008),latticeDistance);
        field+=vec3(.045,.012,.065)*lattice*smoothstep(.23,.35,abs(e.x));
        float disk=1.0-smoothstep(.175-aa,.177+aa,radius);
        return mix(field,glass,disk)-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012*disk);
    }
    if(id==5){
        // Fractured sandstone: larger central slabs, finer ground and side boulders.
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(e),disk=1.0-smoothstep(.176,.184,radius);
        vec3 ground=vec3(0),slabs=vec3(0);
        for(int layer=0;layer<2;layer++){
            vec2 rockUv=p*(layer==0?1.35:.72);
            rockUv+=vec2(noise(rockUv*1.4),noise(rockUv*1.4+15.0))*.48;
            vec3 cell=cellSample(rockUv);
            // cell.xy points from the fragment to its seed, so addition keeps one tint per rock.
            float edge=cell.z,seed=hash(floor(rockUv+cell.xy));
            float aa=max(fwidth(edge),.003);
            float bevelWidth=.055+.040*seed;
            float face=smoothstep(.012,bevelWidth,edge);
            // Each stone has its own cut direction, rather than sharing four
            // axis-aligned quadrants across the entire floor.
            vec2 direction=normalize(vec2(seed-.5,fract(seed*7.13)-.5)+vec2(.001));
            mat2 turn=mat2(direction.x,direction.y,-direction.y,direction.x);
            vec2 local=turn*cell.xy;
            vec2 cutNormal=transpose(turn)*(-sign(local)*vec2(.52,.80));
            vec3 normal=normalize(vec3(mix(-cell.xy*.9,cutNormal,.55),.35+edge*2.8));
            float light=max(0.0,dot(normal,normalize(vec3(-.6,-.7,.8))));
            vec3 stone=mix(vec3(.36,.30,.215),vec3(.60,.52,.41),seed);
            stone*=.60+.60*light;
            stone+=vec3(.12,.10,.065)*exp(-abs(edge-bevelWidth)*35.0)*light;
            stone+=vec3(.026,.023,.017)*noise(rockUv*21.0);
            float vein=1.0-smoothstep(.012,.035+aa,abs(noise(rockUv*3.3)-.52));
            stone+=vec3(.030,.025,.018)*vein*face;
            float fracture=local.y+.40*abs(local.x+.20)+.36*(seed-.5);
            float crease=(1.0-smoothstep(.008,.018+aa,abs(fracture)))
                *(1.0-smoothstep(.18,.42,abs(local.x)))*step(.35,seed)*face;
            stone-=vec3(.080,.065,.045)*crease;
            stone+=vec3(.035,.029,.020)*exp(-abs(fracture-.025)*90.0)*face*smoothstep(.03,.12,edge);
            stone=mix(vec3(.19,.15,.10),stone,face);
            if(layer==0)ground=stone;else slabs=stone;
        }
        // Fine relief and distinct upper/lower slabs retain the stone-cut emblem.
        vec2 detailUv=1.0-abs(fract(p*.17+vec2(.23,.41))*2.0-1.0);
        float detail=textureLod(Sampler1,detailUv,0.0).r;
        slabs*=mix(.83,1.05,smoothstep(-.003,.003,e.y));
        vec3 rock=mix(ground,slabs,disk)*(.75+detail*.8);
        float button=1.0-smoothstep(.039,.045,radius);
        rock=mix(rock,ground*.70,button);
        rock-=vec3(.06,.05,.035)*disk*(1.0-smoothstep(.001,.004,abs(e.y)))*(1.0-button);
        rock-=vec3(.075,.06,.035)*exp(-abs(radius-.180)*500.0);
        // Overlapping cut boulders, painted back to front in table coordinates.
        // Their offset silhouettes cast shadows onto the ground and earlier rocks.
        vec2 bank=(tableCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        if(abs(bank.x)>.28){
            float side=sign(bank.x);
            for(int b=0;b<6;b++){
                float index=float(b),rotation=index*1.37+side*.45;
                // Three large blocks and smaller broken ledges form an asymmetric bank.
                vec4 block=vec4(.385,-.122,.059,.070);
                if(b==1)block=vec4(.415,-.021,.071,.063);
                if(b==2)block=vec4(.420,.095,.060,.082);
                if(b==3)block=vec4(.350,-.071,.039,.034);
                if(b==4)block=vec4(.365,.049,.036,.044);
                if(b==5)block=vec4(.439,.176,.043,.036);
                block.xy+=vec2(.010*sin(index*2.1+side),.009*sin(index*3.4-side));
                vec2 q=(vec2(abs(bank.x),bank.y)-block.xy)/block.zw;
                mat2 turn=mat2(cos(rotation),sin(rotation),-sin(rotation),cos(rotation));
                vec2 local=turn*q,shadowLocal=turn*(q-vec2(.12,.20));
                float distance=-10.0,shadowDistance=-10.0;
                vec2 faceNormal=vec2(0);
                for(int f=0;f<6;f++){
                    float angle=float(f)*1.04719755+.20*sin(float(f)*2.4+index+side);
                    vec2 normal=vec2(cos(angle),sin(angle));
                    float limit=.79+.21*sin(index*4.0+float(f)*2.1+side);
                    float plane=dot(local,normal)-limit;
                    if(plane>distance){distance=plane;faceNormal=normal;}
                    shadowDistance=max(shadowDistance,dot(shadowLocal,normal)-limit);
                }
                // Eroded edges follow the same fixed stone coordinates as the shading.
                float grain=detail;
                distance+=(grain-.5)*.075;
                float aa=max(fwidth(distance),.008);
                float silhouette=1.0-smoothstep(-aa,aa,distance);
                float shadow=1.0-smoothstep(-.04,.15,shadowDistance);
                rock*=1.0-shadow*.42;
                vec2 lightDirection=turn*normalize(vec2(-.6*side,-.8));
                float facing=dot(faceNormal,lightDirection);
                // Kinked fracture planes interrupt the formerly uniform gem-like top face.
                float fracture=local.y+.37*abs(local.x+.18)+.14*sin(index+side)+(grain-.5)*.18;
                float split=local.x-.28*abs(local.y-.20)+.21*sin(index*2.0-side)+(detail-.5)*.12;
                float topLight=mix(.78,1.04,smoothstep(-.025,.025,fracture));
                topLight*=mix(.89,1.07,smoothstep(-.02,.02,split));
                float bevel=smoothstep(-.43,-.16,distance);
                float light=mix(topLight,.64+.30*facing,bevel);
                float seam=min(abs(fracture),abs(split)+max(-fracture,0.0));
                light-=.15*exp(-seam*45.0)*(1.0-bevel*.5);
                light+=.055*exp(-abs(fracture-.055)*30.0)*(1.0-bevel);
                float weather=detail;
                vec3 boulder=mix(vec3(.405,.365,.285),vec3(.49,.445,.345),grain)*light*(.82+detail*.40);
                boulder+=vec3(.055,.047,.032)*(weather-.5);
                float strata=abs(detail-.50);
                boulder+=vec3(.045,.038,.025)*(1.0-smoothstep(.025,.07,strata))*(1.0-bevel);
                boulder+=vec3(.15,.125,.080)*max(facing,0.0)*exp(-abs(distance+.34)*17.0);
                rock=mix(rock,boulder,silhouette);
            }
        }
        return rock-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012);
    }
    if(id==6){
        // Persistent Darkness field, separate from the attack flashes seen over it.
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(e),angle=atan(e.y,e.x),aa=max(fwidth(radius),.0006);
        vec2 direction=vec2(cos(angle),sin(angle));
        // Reference shows a broad expanding ink ring over roughly two seconds.
        // Full-cycle timing remains a calibration parameter of this material, not a game tick.
        float ringRadius=radius/(1.0+.55*(.5-.5*cos(t*1.1424)));
        float clouds=noise(p*.55+vec2(t*.016,-t*.01));
        vec3 field=mix(vec3(.17,.14,.36),vec3(.33,.29,.74),clouds);
        field+=vec3(.07,.08,.15)*smoothstep(-.25,.40,e.x)*(1.0-smoothstep(-.15,.20,e.y));
        vec2 facetUv=p*3.0,facetLocal=fract(facetUv),facetCell=floor(facetUv);
        float facets=hash(facetCell+(facetLocal.x+facetLocal.y<1.0?vec2(0):vec2(17.0)));
        field+=vec3(.008,.016,.027)*smoothstep(.72,.95,facets);
        float wave=sin(angle*3.0+t*.25)*.006+sin(angle*7.0-t*.16)*.002;
        float width=.024+.013*sin(angle*2.0+.7);
        float brushNoise=noise(direction*22.0+vec2(t*.08,0));
        float stroke=abs(ringRadius-(.147+wave))-(width+(brushNoise-.5)*.002);
        float ink=1.0-smoothstep(-aa,aa,stroke);
        for(int i=0;i<3;i++){
            float offset=.184+float(i)*.007;
            float thread=abs(ringRadius-offset-wave*.7);
            float strand=(1.0-smoothstep(.0005,.0012+aa,thread));
            strand*=smoothstep(.10,.40,sin(angle*(2.0+float(i))+t*.12+float(i)));
            ink=max(ink,strand);
            float groove=abs(ringRadius-(.132+float(i)*.009+.008*sin(angle*2.0+float(i))));
            float gap=(1.0-smoothstep(.0004,.0010+aa,groove));
            gap*=smoothstep(.25,.55,sin(angle*3.0+float(i)*2.0+t*.10));
            ink*=1.0-gap*.90;
        }
        // Broken bristles follow the circular stroke, rather than forming clean concentric outlines.
        for(int i=0;i<5;i++){
            float phase=float(i)*2.37;
            float bristleRadius=.116+float(i)*.019+.005*sin(angle*3.0+phase);
            float bristle=1.0-smoothstep(.00025,.00065+aa,abs(ringRadius-bristleRadius));
            bristle*=smoothstep(.40,.75,sin(angle*(5.0+float(i))+phase));
            float dry=smoothstep(.38,.60,noise(direction*47.0+phase));
            if(i==1||i==2)ink*=1.0-bristle*dry*.85;
            else ink=max(ink,bristle*dry);
        }
        // Short tapered brush marks enter from either side, with independent widths.
        for(int i=0;i<4;i++){
            float lane=-.14+float(i)*.078+.021*sin(float(i)*9.0+sign(e.x)*3.0);
            float bend=.010*sin(e.x*18.0+float(i)*3.0+t*.1);
            float taper=smoothstep(.23+float(i)*.014,.43,abs(e.x));
            float markWidth=.0005+.011*taper*(.4+.9*hash(vec2(float(i),sign(e.x))));
            markWidth*=.75+.25*noise(p*4.0+float(i));
            float streak=1.0-smoothstep(markWidth-aa,markWidth+aa,abs(e.y-lane+bend+(abs(e.x)-.30)*(1.5-float(i))*.10));
            ink=max(ink,streak*smoothstep(.0,.06,taper));
        }
        // Reference has ragged ink masses at opposite corners, with the dark hex substrate showing.
        // Static masks avoid shimmering edges and keep the fine detail on the same material plane.
        vec2 inkPoint=e*sign(e.x);
        float fringe=noise(p*3.7)*.022+noise(p*14.0)*.011;
        float patchEdge=inkPoint.x-(.397-max(0.0,inkPoint.y-.035)*.48)+fringe;
        float patch=smoothstep(-aa,aa,patchEdge)*smoothstep(.035,.080,inkPoint.y);
        ink=max(ink,patch);
        ink=max(ink,1.0-smoothstep(.040-aa,.042+aa,radius));
        vec2 starUv=p*4.3+vec2(t*.07,t*.04),cell=floor(starUv),local=fract(starUv)-.5;
        float star=(1.0-smoothstep(.025,.19,length(local*vec2(1.4,.8))))*step(.70,hash(cell));
        field+=vec3(.55,.58,.65)*star*(.55+.45*sin(hash(cell+31.0)*6.28+t*.7));
        float substrate=(1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*patch;
        return mix(field,vec3(.001,.001,.005)+vec3(.020,.020,.015)*substrate,ink)
            -vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012);
    }
    if(id==7){
        // Live steel arena: large beveled panels, recessed lamps and a brushed medallion.
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        vec2 a=abs(e);
        float radius=length(e),aa=max(fwidth(radius),.0006);
        float brush=.0045+(noise(p*vec2(3.0,85.0))-.5)*.028;
        vec3 steel=mix(vec3(.29,.31,.34),vec3(.39,.40,.42),broad)+brush;
        steel+=vec3(.045,.005,-.012)*(1.0-smoothstep(-.09,.06,e.y));
        steel+=vec3(.010,.025,.060)*smoothstep(-.03,.14,e.y);
        // Folded panel joints wrap the central disk instead of tiling the whole floor.
        float jointOffset=a.x-(.240+.075*clamp((.145-a.y)/.090,0.0,1.0));
        float joint=abs(jointOffset);
        float crossOffset=a.y-(.085+max(0.0,a.x-.29)*.52);
        float cross=abs(crossOffset);
        float seams=min(joint,max(cross,.29-a.x));
        steel-=vec3(.065)*(1.0-smoothstep(.0007,.0015+aa,seams));
        // A lit panel lip and a narrow recessed side, rather than a symmetric glowing seam.
        float chamfer=smoothstep(.050,.056,a.y)*(1.0-smoothstep(.141,.147,a.y));
        steel+=vec3(.095,.105,.115)*exp(-abs(jointOffset-.0035)*950.0);
        steel+=vec3(.21,.23,.24)*chamfer*(1.0-smoothstep(.0010,.0015+aa,abs(jointOffset-.0035)));
        steel+=vec3(.11,.12,.13)*exp(-abs(crossOffset-.0035)*950.0)*step(.29,a.x);
        steel-=vec3(.040)*smoothstep(.001,.004,-jointOffset)*(1.0-smoothstep(.009,.018,-jointOffset));
        float surround=max(max(a.x,a.y),(a.x+a.y)*.70710678);
        // Broad folded faces carry directional light; keep the outer edge crisp
        // instead of blurring a dark band around the medallion.
        vec2 panelNormal=(a.x+a.y)*.70710678>max(a.x,a.y)
            ? sign(e)*.70710678 : (a.x>a.y ? vec2(sign(e.x),0) : vec2(0,sign(e.y)));
        float panelFacing=dot(panelNormal,vec2(-.6,-.8));
        float panelBand=smoothstep(.208,.212,surround)*(1.0-smoothstep(.251-aa,.251+aa,surround));
        steel*=1.0-panelBand*(.19-.10*panelFacing);
        steel+=vec3(.045,.050,.055)*max(0.0,panelFacing)
            *(1.0-smoothstep(.0008,.0012+aa,abs(surround-.251)));
        // One continuous angular recess per side, with two tapered light faces
        // meeting a dark central bridge. The housing stays connected at y=0.
        vec2 lampPos=abs((tableCoordinates()-vec2(.5,.422))*vec2(1.0,.74));
        float lampX=lampPos.x-(.350-lampPos.y*.18);
        float lampDistance=max(abs(lampX)-(.019+lampPos.y*.035),lampPos.y+lampX*.50-.112);
        float lampAa=max(fwidth(lampDistance),.0006);
        float inset=1.0-smoothstep(-lampAa,lampAa,lampDistance);
        steel-=vec3(.045)*exp(-abs(lampDistance-.003)*150.0)*(1.0-inset);
        steel=mix(steel,vec3(.027,.034,.040),inset);
        steel+=vec3(.085,.095,.105)*exp(-abs(lampDistance+.0015)*1100.0)*inset;
        float faceDistance=max(abs(lampX+.002)-(.003+lampPos.y*.09),max(.012-lampPos.y,lampPos.y+lampX*.65-.096));
        float light=1.0-smoothstep(-lampAa,lampAa,faceDistance);
        steel=mix(steel,vec3(.91,.97,.98),light);
        float disk=1.0-smoothstep(.175,.178,radius);
        vec3 plate=mix(vec3(.050,.064,.070),vec3(.28,.32,.35),smoothstep(-.002,.002,e.y));
        plate+=brush+noise(p*vec2(1.5,20.0))*.005;
        float hexDistance=hexEdge(p*5.0);
        plate+=vec3(.012,.014,.015)*(1.0-smoothstep(.016,.016+max(fwidth(hexDistance),.008),hexDistance))
            *(1.0-smoothstep(-.002,.002,e.y));
        plate+=vec3(.018,.022,.025)*exp(-pow((e.x+.055)*12.0,2.0));
        plate+=vec3(.025,.050,.065)*exp(-pow((e.x+.090)/.115,2.0))*smoothstep(.002,.008,e.y);
        float rim=1.0-smoothstep(.003,.0045,abs(radius-.183));
        steel=mix(steel,vec3(.075,.085,.095),rim);
        steel+=vec3(.17,.18,.19)*exp(-abs(radius-.193)*1200.0);
        steel-=vec3(.12)*(1.0-smoothstep(.001,.003,abs(radius-.173)));
        plate-=vec3(.085)*(1.0-smoothstep(.001,.003,abs(e.y)));
        float button=1.0-smoothstep(.042,.044,radius);
        plate=mix(plate,vec3(.07,.085,.09),button);
        plate+=vec3(.055,.06,.065)*exp(-abs(radius-.043)*1000.0);
        return mix(steel,plate,disk)-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012);
    }
    if(id==8){
        // Live dragon field remains deep blue between attacks; its center is an energy disk.
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(e),aa=max(fwidth(radius),.0006);
        vec2 drift=vec2(t*.035,-t*.022);
        // Broad bent veils drift through the field and disk together, below the rim.
        float curl=noise(p*.38-drift*.6);
        float mist=noise(p*vec2(.42,.85)+vec2(curl*1.4,0)+drift);
        vec3 field=vec3(.017,0,.47)+vec3(.018,0,.10)*smoothstep(.35,.75,mist);
        float wisp=smoothstep(.32,.52,mist)*(1.0-smoothstep(.58,.80,mist));
        field+=vec3(.042,0,.105)*wisp;
        float lower=smoothstep(-.003,.003,e.y);
        vec3 orb=mix(vec3(.14,0,.76),vec3(.025,0,.72),lower);
        orb+=vec3(.065,0,.12)*wisp;
        float rim=exp(-pow((radius-.160)/.0035,2.0));
        float facing=clamp(.55-dot(e,vec2(.8,1.2))*2.0,.15,1.0);
        orb+=vec3(.06,.008,.14)*rim*facing;
        orb-=vec3(.015,0,.10)*exp(-pow((radius-.151)/.0045,2.0));
        orb+=vec3(.022,0,.05)*exp(-pow((radius-.140)/.010,2.0))*facing;
        float button=1.0-smoothstep(.040,.043,radius);
        orb=mix(orb,vec3(.065,0,.63)+mist*vec3(.01,0,.035),button);
        orb-=vec3(.008,0,.045)*(1.0-smoothstep(.001,.003,abs(e.y)))*(1.0-button);
        vec2 sparkUv=p*1.4+vec2(0,t*.08),cell=floor(sparkUv),local=fract(sparkUv)-.5;
        float spark=(1.0-smoothstep(.025,.08,length(local*vec2(1.8,.65))))*step(.985,hash(cell));
        field+=vec3(.12,.025,.18)*spark;
        float disk=1.0-smoothstep(.164-aa,.166+aa,radius);
        float lattice=1.0-smoothstep(.006,.021,hexEdge(p*1.4));
        field+=vec3(.025,.006,.045)*lattice*smoothstep(.23,.35,abs(e.x));
        return mix(field,orb,disk)-vec3(lattice*.012);
    }
    if(id==9){
        // Pastel hex tiles and a translucent mint medallion, not a gray neutral fallback.
        vec2 tileUv=p*2.1,hexUv=tileUv.yx,r=vec2(1.0,1.73205);
        vec2 a=mod(hexUv,r)-r*.5,b=mod(hexUv-r*.5,r)-r*.5;
        vec2 h=dot(a,a)<dot(b,b)?a:b,center=(hexUv-h).yx;
        float edge=.5-max(abs(h.x),dot(abs(h),vec2(.5,.866025)));
        float aa=max(fwidth(edge),.008);
        float outline=1.0-smoothstep(.012,.012+aa,edge);
        float phase=tileUv.x*.38+tileUv.y*.045+t*.14;
        float band=.5+.5*sin(phase);
        vec3 tile=mix(vec3(.49,.75,.67),vec3(.74,.61,.72),smoothstep(.54,.95,band));
        tile=mix(tile,vec3(.83,.80,.59),exp(-pow((band-.34)/.13,2.0))*.8);
        // Live's accent tiles form spaced columns, with an ordinary tile between dots.
        float accent=.5+.5*sin(center.x*1.13+.8+t*.14);
        float alternateRow=1.0-step(1.0,mod(floor(center.y+.25),2.0));
        vec3 accentTint=mix(vec3(.29,.39,.44),vec3(.40,.62,.53),smoothstep(.50,.85,band));
        tile=mix(tile,accentTint,smoothstep(.84,.96,accent)*alternateRow*.72);
        tile+=vec3(.06,.10,.10)*outline*mix(.3,1.0,smoothstep(.35,.85,surfaceCoordinates().x));
        vec2 e=(surfaceCoordinates()-vec2(.5,.422))*vec2(1.0,.74);
        float radius=length(e),pixel=max(fwidth(radius),.0006);
        float disk=1.0-smoothstep(.175-pixel,.177+pixel,radius);
        vec3 glass=mix(vec3(.315,.525,.493),vec3(.451,.621,.588),smoothstep(-.003,.003,e.y));
        float sheen=exp(-pow((e.x+.075)/.105,2.0));
        glass+=vec3(.13,.035,.06)*sheen;
        glass+=vec3(.07,.12,.11)*noise(p*.5+vec2(t*.012,0));
        float button=1.0-smoothstep(.039,.043,radius);
        glass=mix(glass,vec3(.45,.67,.56),button);
        float upper=1.0-smoothstep(-.002,.002,e.y);
        float buttonRim=(1.0-smoothstep(.0015,.0035,abs(radius-.042)))*upper;
        glass=mix(glass,vec3(.51,.76,.67),buttonRim*.65);
        vec3 surface=mix(tile,glass,disk);
        float innerRim=(1.0-smoothstep(.0015,.003,abs(radius-.170)))*upper;
        surface=mix(surface,vec3(.57,.77,.71),innerRim*.55);
        surface=mix(surface,vec3(.57,.88,.80),1.0-smoothstep(.003,.005,abs(radius-.177)));
        return surface-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012);
    }
    if(id==10){
        // Live Gardevoir-GX, PnvOseR2iik 900..902s: layered petals beneath independently turning facets.
        float depth=smoothstep(.17,.70,surfaceCoordinates().y);
        vec3 petals=mix(vec3(.72,.40,.58),vec3(.50,.25,.40),depth);
        petals+=(broad-.5)*vec3(.09,.055,.075);
        for(int layer=0;layer<2;layer++){
            vec2 petalUv=p*(layer==0?2.2:3.2)+float(layer)*17.0;
            float petalPixel=max(length(fwidth(petalUv))*2.8,.025);
            vec2 base=floor(petalUv);
            for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
                vec2 cell=base+vec2(x,y);
                float seed=hash(cell+float(layer)*31.0),angle=seed*6.283185;
                vec2 offset=vec2(hash(cell+7.0),hash(cell+19.0))*.8+.1;
                vec2 q=petalUv-cell-offset;
                q=mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*q;
                q/=mix(.80,1.30,hash(cell+43.0));
                // Taper the base and notch the rounded tip, without a tiled polygon outline.
                float petal=length(vec2(q.x/(.22+.15*smoothstep(-.44,.20,q.y)),q.y/.46))-1.0;
                petal=max(petal,.07-length((q-vec2(0,.46))*vec2(1,1.3)));
                float mask=1.0-smoothstep(-petalPixel,petalPixel,petal);
                float shadow=(1.0-smoothstep(.04,.22,petal))*(1.0-mask);
                petals*=1.0-shadow*.04;
                vec3 tone=mix(vec3(.53,.28,.43),vec3(.87,.52,.72),seed);
                tone*=mix(1.07,.82,depth);
                tone+=vec3(.035,.018,.027)*smoothstep(-.3,.3,-q.y);
                // A curved crease and opposing soft slopes give each petal a folded surface.
                // Keep the detail static in world space; only the crystals animate.
                float crease=q.x-(seed-.5)*.18*sin(q.y*5.0);
                float fold=sin(crease*12.0+q.y*(seed-.5)*4.0);
                float vein=exp(-abs(crease)*45.0)*(1.0-smoothstep(.22,.46,abs(q.y)));
                tone+=(fold*.038-vein*.018+(grain-.5)*.045)*vec3(1.0,.80,.95);
                petals=mix(petals,tone,mask*(layer==0?.80:.67));
            }
        }
        petals+=vec3(.005,.018,.045);
        // A bounded neighbor search gives each crystal its own pose and opacity; no frame allocations.
        vec2 crystalUv=p*.64,base=floor(crystalUv);
        float crystalPixel=max(length(fwidth(crystalUv)),.001);
        float motion=t;
        for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
            vec2 cell=base+vec2(x,y);float seed=hash(cell+79.0);
            if(seed<.24)continue;
            float phase=hash(cell+53.0)*6.283185,angle=phase+motion*(.19+.16*hash(cell+8.0));
            vec2 offset=vec2(hash(cell+23.0),hash(cell+41.0))*.70+.15;
            offset+=.075*vec2(sin(motion*.31+phase),cos(motion*.27+phase));
            vec2 q=crystalUv-cell-offset;
            q=mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*q;
            float size=mix(.36,.82,hash(cell+12.0)),tilt=.42+.58*abs(cos(motion*.64+phase));
            q/=size; q.x/=tilt;
            vec3 bary; bary.x=(q.y+.31)/.93;
            bary.y=(1.0-bary.x)*.5-q.x/1.08;bary.z=(1.0-bary.x)*.5+q.x/1.08;
            float edge=min(bary.x,min(bary.y,bary.z)),aa=max(crystalPixel/(size*tilt),.008);
            float mask=smoothstep(-aa,aa,edge);
            vec3 tip;tip.x=.35+.30*sin(motion*.53+phase);
            tip.y=(1.0-tip.x)*(.5+.40*cos(motion*.61+phase));tip.z=1.0-tip.x-tip.y;
            vec3 fold=bary/tip;
            float face=fold.x<fold.y&&fold.x<fold.z?.99:fold.y<fold.z?.88:.74;
            face+=.07*sin(motion*.6+phase);
            float opacity=.16+.84*smoothstep(-.65,.65,sin(motion*.53+phase));
            petals=mix(petals,vec3(face,face*.97,face)*vec3(1.0,.98,1.0),mask*opacity);
        }
        return petals-vec3((1.0-smoothstep(.006,.021,hexEdge(p*1.4)))*.012);
    }
    return vec3(.61,.63,.64)+broad*.065+grain*.018;
}
float environmentSide(float vertical){return smoothstep(.34,.66,vertical);}
float surfaceLattice(vec2 p){return 1.0-smoothstep(.006,.021,hexEdge(p*1.4));}
vec3 cellSample(vec2 p){
    vec2 cell=floor(p),local=fract(p),nearestDelta=vec2(0);
    float nearest=10.0,secondNearest=10.0;
    // Same bounded nine-cell search for water boundaries and directional rock bevels.
    for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
        vec2 offset=vec2(x,y),seed=cell+offset;
        vec2 delta=offset+.15+.70*vec2(hash(seed),hash(seed+37.0))-local;
        float distanceSquared=dot(delta,delta);
        if(distanceSquared<nearest)nearestDelta=delta;
        secondNearest=min(secondNearest,max(nearest,distanceSquared));
        nearest=min(nearest,distanceSquared);
    }
    return vec3(nearestDelta,sqrt(secondNearest)-sqrt(nearest));
}
float cellBoundary(vec2 p){return cellSample(p).z;}
vec3 environmentSurface(vec2 p,float vertical,bool mat){
    float side=environmentSide(vertical),t=Environment.x;
    vec3 color=vec3(0),detail=vec3(0),surface=vec3(0);
    for(int i=0;i<11;i++){
        float w=weight(i,side);if(w<.0001)continue;
        vec3 tint=palette(i);color+=tint*w;
        if(mat){
            vec3 material=typeSurface(i,p,t);
            surface+=material*w;
            if(i==1||i==6||i==8||i==9||i==10)unlitSurface+=(material+surfaceLattice(p)*.012)*w;
        }
        else if(Environment.z>0.0)detail+=tint*pattern(i,p,t)*w;
    }
    float lattice=surfaceLattice(p);
    if(mat)return surface+lattice*.012;
    return vec3(.035,.055,.085)+color*.065+lattice*.014+detail*.14*Environment.z;
}
// Chamfered Live arena: recessed mat, brushed metal rim and separate team aprons.
float arenaDistance(vec2 p){
    float curve=1.0-pow((p.x-.5)*2.0,2.0);
    float halfWidth=.492-.40*max(.42-p.y,0.0)-.22*max(p.y-.42,0.0);
    return max(abs(p.x-.5)-halfWidth,max(.175+.012*curve-p.y,p.y-(.63+.065*curve)));
}
// Normalized shoreline landmarks from the supplied Live mat. Interpolate the section
// hidden by the Lost Zone portal instead of tracing the overlaid card/portal artwork.
const vec2 shoreProfile[22]=vec2[22](
    vec2(.310,.670),vec2(.32417,.67523),vec2(.29124,.67372),vec2(.26495,.71088),
    vec2(.26284,.72054),vec2(.25196,.73776),vec2(.26405,.73988),vec2(.25921,.74320),
    vec2(.24260,.76224),vec2(.22598,.76012),vec2(.23202,.76495),vec2(.23112,.75650),
    vec2(.23625,.72931),vec2(.23897,.73444),vec2(.23505,.74592),vec2(.24924,.73807),
    vec2(.25680,.73807),vec2(.24350,.72387),vec2(.27402,.71511),vec2(.28882,.71088),
    vec2(.32205,.65952),vec2(.340,.640));
vec2 shoreBounds(float vertical){
    float section=clamp((vertical-.18)/.025,0.0,21.0),t=fract(section);
    int i=int(floor(section));
    vec2 a=shoreProfile[max(i-1,0)],b=shoreProfile[i];
    vec2 c=shoreProfile[min(i+1,21)],d=shoreProfile[min(i+2,21)];
    return .5*((2.0*b)+(-a+c)*t+(2.0*a-5.0*b+4.0*c-d)*t*t+(-a+3.0*b-3.0*c+d)*t*t*t);
}
// Live gameplay TjcznH4LSKI 373.95..374.65s: a filled cyan sheet with curling white
// flow ridges sweeps from the far edge. No captured video pixels or extra texture pass.
float waterArrivalHead(vec2 p){
    float row=(p.y-.175)/.53,age=WaterArrival;
    float tooth=tablePlane.x*2.1+sin(age*7.0)*.15,segment=floor(tooth);
    float jagged=(mix(hash(vec2(segment,5)),hash(vec2(segment+1.0,5)),fract(tooth))-.5)*.08
        +sin(tablePlane.x*8.0+age*12.0)*.012;
    float fine=tablePlane.x*14.3+age*.7,cell=floor(fine);
    float toothHeight=mix(hash(vec2(cell,31)),hash(vec2(cell+1.0,31)),fract(fine));
    // Live's front crosses the far half first, then surges toward the near edge.
    float advance=age*1.4-.05+smoothstep(.38,.52,age)*.60;
    return advance-row+jagged+(toothHeight-.5)*.09;
}
vec3 waterArrivalSurface(vec3 base,vec2 p,float head){
    float age=WaterArrival;
    if(age<=0.0||age>=1.0)return base;
    float coverage=smoothstep(-.004,.012,head);
    coverage*=smoothstep(0.0,.045,age)*(1.0-smoothstep(.94,1.0,age));
    float settling=smoothstep(.38,.68,age);
    float breaking=smoothstep(.62,.84,age);
    float branching=smoothstep(.35,.48,age)*(1.0-smoothstep(.65,.84,age));
    vec2 flow=tablePlane*mix(vec2(3.7,1.8),vec2(2.1,1.25),settling)-vec2(0,age*9.0);
    flow.x+=sin(flow.y*.65+flow.x*.19)*mix(1.4,.35,breaking)
        +sin(flow.y*1.7+flow.x*.3)*mix(.16,.07,breaking)
        +(noise(flow*.2)-.5)*mix(.9,.30,breaking);
    float foam=0.0,veins=0.0,sheen=0.0,shadow=0.0;
    float lane=floor(flow.x),flowAA=max(fwidth(flow.x),.012);
    for(int offset=-2;offset<=2;offset++){
        float band=lane+float(offset),seed=hash(vec2(band,17));
        float second=hash(vec2(band,29));
        float phase=fract(flow.y*mix(.24+.20*seed,.12+.10*seed,breaking)+second);
        float life=sin(phase*3.14159265);
        float taper=pow(max(life,0.0),1.5);
        float center=band+.5+sin(flow.y*(.7+second*.5)+seed*6.28)*.18;
        center+=settling*sin(flow.y*(1.25+seed*.55)+second*5.3)*mix(.14,.04,breaking);
        center+=branching*sin(flow.y*(.35+seed*.65)+second*6.28)*.70;
        // Breaking ridges develop unequal pointed folds between the long curves.
        center+=branching*smoothstep(.42,.60,age)*smoothstep(.30,.65,second)
            *(abs(sin(flow.y*(.7+seed*.5)+second*6.28))-.5)*(.25+.35*seed);
        float width=(.16+.50*seed)*taper;
        width*=.65+.65*noise(vec2(band*9.0,flow.y*2.7));
        float distance=abs(flow.x-center);
        float alpha=smoothstep(0.0,.06,phase)*(1.0-smoothstep(.9,1.0,phase));
        float aa=min(flowAA,width*.5+.001);
        float filled=1.0-smoothstep(width*.8,width+aa,distance);
        // Late foam breaks into unequal tapered slivers rather than outlining
        // both sides of every stream for its entire length.
        float streakAge=clamp((phase-.05)/(.74+.20*second),0.0,1.0);
        float streakTaper=pow(max(sin(streakAge*3.14159265),0.0),1.8);
        float streakSide=second<.5?-1.0:1.0;
        float streakDistance=abs(flow.x-center-streakSide*width*.65);
        float streakWidth=(.025+.115*seed)*streakTaper;
        float streak=(1.0-smoothstep(streakWidth*.45,streakWidth+aa*.35,streakDistance))
            *smoothstep(.0,.07,streakAge)*(1.0-smoothstep(.86,1.0,streakAge));
        float edge=mix(1.0-smoothstep(mix(.018,.012+.025*second,branching),mix(.038,.035+.035*second,branching)+aa*.5,abs(distance-width*.8)),streak,breaking);
        // Broad breaking foam becomes discontinuous white streaks as the sheet settles.
        float contourMix=mix(settling,max(settling,.55+.35*second),branching);
        foam=max(foam,mix(filled,edge,contourMix)*alpha);
        // Unequal side forks grow out of existing contours, then taper into the next stream.
        float forkAge=clamp((phase-.18)/.58,0.0,1.0);
        float forkSide=second<.5?-1.0:1.0;
        float forkOffset=mix(width*.8,.95,forkAge*forkAge);
        forkOffset+=branching*sin(forkAge*3.14159265)*(.18+.35*second);
        float forkDistance=abs(flow.x-center-forkSide*forkOffset);
        float forkWidth=branching*(.025+.065*second)*pow(max(1.0-forkAge,0.0),1.4);
        float fork=1.0-smoothstep(.012+forkWidth,.027+forkWidth+aa*.5,forkDistance);
        fork*=smoothstep(.18,.23,phase)*(1.0-smoothstep(mix(.72,.42,breaking),mix(.92,.66,breaking),forkAge))
            *step(mix(.38,.68,breaking),seed);
        foam=max(foam,fork*settling*alpha);
        // Short counter-branches join the opposite contour only during the
        // turbulent middle; the established front and late slivers stay intact.
        float twigAge=clamp((phase-.30)/.48,0.0,1.0);
        float twigOffset=mix(width*.8,.30+.70*seed,twigAge*twigAge);
        float twigDistance=abs(flow.x-center+forkSide*twigOffset);
        float twig=(1.0-smoothstep(.008+.025*(1.0-twigAge),.022+.025*(1.0-twigAge)+aa*.35,twigDistance))
            *smoothstep(.0,.10,twigAge)*(1.0-smoothstep(.65,1.0,twigAge))*step(.44,second);
        foam=max(foam,twig*branching*alpha);
        veins=max(veins,(1.0-smoothstep(width*.38,width*.62+aa*.5,distance))*alpha*(1.0-settling)*(1.0-branching*.85));
        sheen=max(sheen,(1.0-smoothstep(width,width+.17,distance))*alpha*.5);
        float side=abs(flow.x-center-width-.12);
        shadow=max(shadow,(1.0-smoothstep(.03,.16,side))*alpha*mix(.20,.42,settling));
    }
    float fold=noise(flow*vec2(.7,.4));
    vec3 sheet=mix(vec3(.28,.73,.88),vec3(.50,.94,1.0),.20+.80*fold);
    vec3 calm=mix(vec3(.29,.57,.80),vec3(.42,.82,.98),smoothstep(.18,.85,fold));
    sheet=mix(sheet,calm,settling);
    sheet-=vec3(.10,.16,.08)*shadow;
    sheet=mix(sheet,vec3(.79,1.0,1.0),sheen*(1.0-settling*.75));
    sheet=mix(sheet,vec3(.79,1.04,1.08),foam*.98);
    sheet+=vec3(.20,.23,.23)*veins;
    // A porous white front, with narrow cyan cuts, rather than a glowing outline.
    float froth=noise(vec2(tablePlane.x*10.0,head*18.0-age*3.0));
    float crest=1.0-smoothstep(.025,.14,head+(froth-.5)*.09);
    float cuts=smoothstep(.45,.75,froth)*smoothstep(.015,.09,head);
    sheet=mix(sheet,vec3(.94,1.04,1.06),crest*(1.0-cuts*.70));
    vec3 result=mix(base,sheet,coverage);
    // A few short foam chips stay beside the advancing crest, never over the HUD/cards.
    vec2 sprayUv=vec2(tablePlane.x*6.0,head*38.0+age*1.5);
    vec2 sprayCell=floor(sprayUv),local=fract(sprayUv)-.5;
    float seed=hash(sprayCell+vec2(19,7));
    local.x+=local.y*.35;
    float radius=length(local*vec2(2.3,.8));
    float chip=(1.0-smoothstep(.12,.22,radius))*step(.68,seed);
    chip*=smoothstep(-.065,-.045,head)*(1.0-smoothstep(-.012,.002,head));
    chip*=smoothstep(.02,.10,age)*(1.0-smoothstep(.42,.52,age));
    return mix(result,vec3(.88,1.0,1.0),chip*.8);
}
// At rest no tile noise or edge lighting is needed. The board frame and overlays
// stay in their original coordinate space throughout the handover.
float turnPrint(vec2 p,out float fold,out float seam){
    fold=0.0;seam=0.0;
    if(TurnTiles.x>=1.0)return 1.0-TurnTiles.y;
    if(TurnTiles.x<=0.0)return TurnTiles.y;
    vec2 grid=p*vec2(25.0,15.0),period=vec2(1.0,1.73205);
    vec2 a=mod(grid,period)-period*.5,b=mod(grid-period*.5,period)-period*.5;
    vec2 cell=dot(a,a)<dot(b,b)?a:b;
    vec2 center=grid-cell;
    float row=clamp((center.y/15.0-.16)/.55,0.0,1.0);
    float delay=.51*mix(row,1.0-row,TurnTiles.y)+.22*hash(floor(center*2.0+.5));
    float flip=clamp((TurnTiles.x-delay)/.25,0.0,1.0);
    if(flip<=0.0)return TurnTiles.y;
    if(flip>=1.0)return 1.0-TurnTiles.y;
    // The outgoing printed face narrows to its hinge. The incoming print
    // is already visible in the space it exposes on either side.
    float faceWidth=.5+.5*cos(3.14159*flip);
    vec2 face=abs(cell)/vec2(max(.015,faceWidth),1.0);
    float edge=.5-max(face.x,dot(face,vec2(.5,.866025)));
    float outgoing=step(0.0,edge);
    float tilt=sin(3.14159*flip);
    fold=tilt*outgoing;
    seam=(1.0-smoothstep(.004,.027,abs(edge)*max(.2,faceWidth)))*tilt;
    return mix(1.0-TurnTiles.y,TurnTiles.y,outgoing);
}
vec3 liveSurface(vec2 p,bool customMat){
    vec2 board=p;
    float fold,seam;
    reversePrint=turnPrint(p,fold,seam);
    float arrivalHead=0.0;
    if(WaterArrival>=0.0&&WaterArrival<1.0){
        arrivalHead=waterArrivalHead(p);
        waterReveal=WaterArrival==0.0?0.0:smoothstep(-.004,.012,arrivalHead);
    }
    float side=smoothstep(.35,.67,p.y),d=arenaDistance(p),aa=max(fwidth(d),.0006);
    vec3 apron=mix(vec3(.258,.036,.039),vec3(.012,.113,.34),side);
    apron+=mix(vec3(.30,.025,.018),vec3(.018,.085,.33),side)*exp(-abs(d-.07)*16.0);
    vec2 materialUv=tablePlane*1.6+vec2(9,5.5);
    materialUv.x=mix(materialUv.x,22.6-materialUv.x,reversePrint);
    vec3 mat=environmentSurface(materialUv,p.y,true);
    // Water theme: shallow sand bank, irregular foam and blue caustics. Procedural, no captured UI texture.
    float waterAmount=weight(2,environmentSide(p.y));
    vec3 waterBase=vec3(0);
    if(waterAmount>.0001){
    p.x=mix(p.x,1.0-p.x,reversePrint);
    float bank=step(.49,p.x);
    float wave=(noise(vec2(p.y*74.0,2.0+bank*7.0))-.5)*.004;
    vec2 banks=shoreBounds(p.y);
    float shore=max(banks.x-p.x,p.x-banks.y)+wave;
    float sandGrain=noise(p*vec2(1150,700));
    float sandCloud=noise(p*vec2(17,11))*.6+noise(p*vec2(49,31))*.25;
    vec3 sand=mix(vec3(.42,.34,.21),vec3(.77,.67,.47),.38+sandCloud*.40+sandGrain*.18);
    float sun=exp(-dot((p-vec2(.63,.46))*vec2(6.0,7.0),(p-vec2(.63,.46))*vec2(6.0,7.0)));
    sand=sand*(.86+sun*.125)+vec3(.04,.06,.08)*sun;
    float nearShade=smoothstep(.30,.65,p.y);
    sand.b-=.020*(1.0-sun)*(1.0-nearShade);
    sand+=(vec3(0,.025,.05)+vec3(0,.020,.025)*(1.0-sun))*nearShade;
    // A wide, desaturated wet-sand strip separates the dry island from the foam.
    vec3 wetSand=mix(vec3(.222,.247,.308),vec3(.382,.397,.428),sandCloud+sandGrain*.22);
    sand=mix(sand,wetSand,smoothstep(-.065,-.009,shore)*.92);
    float waterSide=smoothstep(-.005,.012,shore);
    float gridEdge=hexEdge(tablePlane*3.0),gridAa=max(fwidth(gridEdge)*.7,.004);
    float lattice=1.0-smoothstep(.012-gridAa,.012+gridAa,gridEdge);
    vec2 ripple=tablePlane*1.2+vec2(7,4.75);
    ripple+=vec2(noise(ripple*.85),noise(ripple*.85+19.0))*1.4;
    ripple+=.18*vec2(sin(ripple.y*3.1),sin(ripple.x*2.7));
    float cellEdge=cellBoundary(ripple);
    float causticWidth=.055+.20*noise(ripple*1.7);
    float caustic=1.0-smoothstep(causticWidth*.4,causticWidth+fwidth(cellEdge)*.5,cellEdge);
    vec3 water=mix(vec3(.13,.24,.29),vec3(.08,.28,.81),smoothstep(.012,.065,shore));
    float waterSideLight=smoothstep(.35,.75,p.x);
    water=mix(water,vec3(mix(.119,.131,waterSideLight),.282,.99),smoothstep(.04,.10,shore));
    float causticLight=mix(.19,.115,waterSideLight);
    water+=vec3(.025,.36,.36)*(caustic*causticLight+lattice*.12);
    // The breaking edge has a dense crest and porous fingers on its water side.
    // Fixed spatial noise keeps the printed shoreline stable during camera/turn motion.
    float foamNoise=noise(p*vec2(110,72));
    float foamWidth=.003+.012*noise(p*vec2(41,27));
    float foamDistance=abs(shore+(foamNoise-.5)*.012);
    float foam=1.0-smoothstep(foamWidth*.48,foamWidth+.0035,foamDistance);
    float fringe=smoothstep(-.005,.007,shore)*(1.0-smoothstep(.014,.040,shore));
    float fingers=smoothstep(.42,.64,noise(p*vec2(72,46)+foamNoise*.5));
    foam=max(foam,fringe*fingers*.88);
    // Small gaps cut the outer lace without turning the whole crest into speckled noise.
    float channels=smoothstep(.34,.57,noise(p*vec2(183,117)+vec2(7,19)));
    foam*=mix(1.0,.32+.68*channels,smoothstep(.002,.020,shore));
    foam*=.80+.20*noise(p*95.0);
    vec3 beach=mix(sand,water,waterSide);
    beach=mix(beach,vec3(.68,.86,.85),foam*.98);
    // Sparse tiny pebbles sit on dry/wet sand, rather than making a dark tiled shore band.
    vec2 pebbleCell=floor(p*vec2(160,110)),pebbleLocal=fract(p*vec2(160,110))-.5;
    float pebbleSeed=hash(pebbleCell);
    float pebbleRadius=.16+.12*hash(pebbleCell+13.0);
    float pebbleDistance=length(pebbleLocal*vec2(1.0,1.35));
    float pebble=(1.0-smoothstep(pebbleRadius,pebbleRadius+.07,pebbleDistance))
        *step(.991,pebbleSeed)*(1.0-smoothstep(-.025,-.012,shore));
    vec3 pebbleColor=mix(vec3(.22,.23,.22),vec3(.48,.49,.44),smoothstep(-.12,.12,-pebbleLocal.y));
    beach=mix(beach,pebbleColor,pebble*.70);
    // Replace only the already-weighted water contribution; preserve the other types.
    mat+=waterAmount*(beach-typeSurface(2,materialUv,Environment.x)-vec3(surfaceLattice(materialUv)*.012));
    waterBase=beach*waterAmount;
    p=board;
    }
    // Subtle printed Pok茅 Ball emblem stays on the mat, under every card and effect.
    vec2 emblem=(surfaceCoordinates()-vec2(.5,.435))*vec2(1.0,.74);
    float radius=length(emblem);
    float disk=1.0-smoothstep(.185,.189,radius);
    float ring=1.0-smoothstep(.008,.012,abs(radius-.046));
    float divider=(1.0-smoothstep(.006,.009,abs(emblem.y)))*smoothstep(.052,.056,radius);
    float printedEmblem=1.0-weight(1,environmentSide(p.y))-weight(6,environmentSide(p.y))-weight(8,environmentSide(p.y))-weight(9,environmentSide(p.y))-weight(10,environmentSide(p.y))-waterAmount;
    // Lava, ink, Dragon energy, glass and Fairy facets provide their own emblem lighting; mixtures remain linear.
    mat-=unlitSurface+waterBase;
    mat=mix(mat,mat*1.16+vec3(.035,.045,.055)*printedEmblem,disk*.46);
    mat*=1.0-(ring+divider)*disk*.10;
    // The beach print has a smaller, fine-lined button and a higher center in the supplied Live frame.
    // Shade its already-weighted contribution separately so interrupted type blends remain linear.
    if(waterAmount>.0001){
        vec2 waterEmblem=(surfaceCoordinates()-vec2(.5,.407))*vec2(1.0,.74);
        float waterRadius=length(waterEmblem),waterDisk=1.0-smoothstep(.185,.189,waterRadius);
        float waterRing=1.0-smoothstep(.002,.004,abs(waterRadius-.034));
        float waterDivider=(1.0-smoothstep(.002,.003,abs(waterEmblem.y)))*smoothstep(.036,.039,waterRadius);
        waterBase=mix(waterBase,waterBase*1.16+vec3(.035,.045,.055)*waterAmount,waterDisk*.46);
        waterBase*=1.0-(waterRing+waterDivider)*waterDisk*.10;
    }
    mat+=unlitSurface+waterBase;
    bool opponentSkin=HasOpponentMat>.5&&reversePrint>.5;
    if(customMat||opponentSkin){
        vec2 skinUv=vec2((p.x-.02)/.96,(p.y-.175)/.53);
        vec4 skin=opponentSkin?texture(Sampler2,skinUv):texture(Sampler0,skinUv);
        mat=mix(mat,skin.rgb,skin.a);
    }
    mat=waterArrivalSurface(mat,p,arrivalHead);
    mat*=1.0-fold*.32*Environment.z;
    mat=mix(mat,vec3(.89,.94,1.0),seam*.68*Environment.z);
    vec3 metal=vec3(.38,.40,.43)+(.5-p.y)*.065;
    metal+=vec3(.08,.075,.12)*smoothstep(.25,.70,p.y);
    float nearReflection=smoothstep(.36,.68,p.y);
    metal+=vec3(.030,.035,.035)*nearReflection;
    metal+=noise(p*vec2(1700,9))*.006;
    metal=mix(vec3(.10,.12,.15),metal,smoothstep(.0005,.006,d));
    metal+=vec3(.075)*(1.0-smoothstep(.001,.004,abs(d-.007)));
    float rimWidth=mix(.035,.048,smoothstep(.36,.44,abs(p.x-.5)));
    metal=mix(metal,vec3(.17,.19,.22),smoothstep(rimWidth-.004,rimWidth-.0008,d));
    metal+=vec3(.12)*exp(-abs(d-(rimWidth-.004))*1700.0);
    // Fully covered metal must not inherit rounding flicker from animated HDR lava.
    vec3 result=d>=aa?metal:mix(mat,metal,smoothstep(-aa,aa,d));
    // The near team stripe catches a narrow blue reflection at its inner lip.
    // Keep the falloff inside the two metal bands, not across the player apron.
    apron+=vec3(.050,.172,.405)*exp(-max(d-rimWidth,0.0)*vec3(95,45,125))
        *nearReflection*(1.0-smoothstep(.060,.070,d));
    result=mix(result,apron,smoothstep(rimWidth-aa,rimWidth+aa,d));
    // A second metal band sits outside the team-color stripe, with distinct front/back bevels.
    float railDistance=abs(d-.078),rail=1.0-smoothstep(.018-aa,.018+aa,railDistance);
    vec3 railMetal=vec3(.42,.44,.49)+vec3(.12)*exp(-abs(d-.062)*1400.0);
    railMetal+=vec3(.058,.058,.087)*nearReflection;
    railMetal=mix(railMetal,vec3(.075,.085,.11),smoothstep(.092,.096,d));
    result=mix(result,railMetal,rail);
    float sidePanel=smoothstep(.415,.445,abs(p.x-.5));
    // Inset diagonal steel strips on both near corners: dark housing, blue reflection, narrow white edge.
    float stripEnds=smoothstep(.487,.499,p.y)*(1.0-smoothstep(.633,.645,p.y));
    float stripDistance=abs(d-.027),stripMask=(1.0-smoothstep(.012-aa,.012+aa,stripDistance))*stripEnds*sidePanel;
    float stripFace=1.0-smoothstep(.008,.011,stripDistance);
    vec3 strip=vec3(.025,.032,.05);
    strip+=stripFace*(vec3(.035,.065,.16)+vec3(.16,.20,.30)*exp(-abs(d-.026)*240.0));
    strip+=vec3(.66,.72,.82)*exp(-abs(d-.034)*1500.0);
    strip+=vec3(.20,.26,.38)*exp(-abs(d-.019)*1200.0);
    result=mix(result,strip,stripMask);
    // Yellow lamps have a dark recessed housing and compact bright core, rather than a blurred streak.
    float lampEnds=smoothstep(.197,.205,p.y)*(1.0-smoothstep(.350,.358,p.y));
    float lampDistance=abs(d-.028),lampArea=lampEnds*smoothstep(.38,.42,abs(p.x-.5));
    float housing=(1.0-smoothstep(.010-aa,.010+aa,lampDistance))*lampArea;
    result=mix(result,vec3(.11,.12,.08),housing);
    float lamp=(1.0-smoothstep(.006-aa,.006+aa,lampDistance))*lampArea;
    vec3 lampColor=mix(vec3(.61,.65,.13),vec3(.98,.97,.40),1.0-smoothstep(.001,.006,lampDistance));
    lampColor=mix(lampColor,vec3(1.0,1.0,.88),exp(-abs(d-.0295)*1600.0)*.85);
    return mix(result,lampColor,lamp);
}
vec4 turnTileColor(vec2 coord,bool live){
    if(live)coord=tableCoordinates();
    vec2 p=coord*vec2(18.0,Environment.w)*.62;
    vec2 lattice=vec2(1.0,1.73205);
    vec2 a=mod(p,lattice)-lattice*.5,b=mod(p-lattice*.5,lattice)-lattice*.5;
    vec2 local=dot(a,a)<dot(b,b)?a:b;
    vec2 tile=p-local;
    float row=clamp(tile.y/(Environment.w*.62),0.0,1.0);
    float sweep=mix(1.0-row,row,TurnTiles.y);
    float age=TurnTiles.x-(.40*sweep+.12*hash(floor(tile/lattice*2.0+.5)));
    float pulse=smoothstep(.0,.13,age)*(1.0-smoothstep(.15,.47,age));
    float rim=1.0-smoothstep(.018,.055,hexEdge(p));
    float reveal=smoothstep(.0,.13,age);
    float side=mix(1.0-TurnTiles.y,TurnTiles.y,reveal);
    vec3 hue=mix(vec3(.87,.45,.74),vec3(.34,.72,.98),side);
    float motif=.5+.5*cos(coord.x*14.0+mix(-1.0,1.0,side)*coord.y*10.0);
    // Live's printed material returns to its exact colors after the finite sweep.
    float settled=live?0.0:.055+.075*motif;
    float alpha=(settled+pulse*(.24+.48*rim))*Environment.z;
    if(live){
        float d=arenaDistance(tableCoordinates()),aa=max(fwidth(d),.0006);
        alpha*=1.0-smoothstep(-aa,aa,d);
    }
    return vec4(mix(hue,vec3(1),pulse*rim*.65),alpha);
}
void main(){
    vec4 c=tint;
    float edge=min(min(uv.x,1.0-uv.x),min(uv.y,1.0-uv.y));
    if(Material<0.5)c*=texture(Sampler0,uv);
    else if(Material<1.5){
        vec2 p=(uv-.5)*vec2(1.0,1.4);float ring=1.0-smoothstep(.008,.025,abs(length(p)-.25));
        c.rgb=mix(vec3(.22,.48,.68),vec3(.56,.82,.90),uv.y);
        c.rgb=mix(c.rgb,vec3(.9,.98,1),max(ring,1.0-smoothstep(.012,.022,abs(p.y)))*.75);
        c.rgb=mix(vec3(.94,.97,1),c.rgb,smoothstep(.015,.04,edge));
    }else if(Material<2.5){
        c.rgb=liveSurface(tableCoordinates(),false);
    }else if(Material<3.5){c.a*=mix(.06,.55,1.0-smoothstep(.01,.035,edge));}
    else if(Material<4.5){
        // A card casts a soft rounded rectangle, including contact at all four corners.
        vec2 q=abs(uv-.5)-vec2(.40);
        float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-.025;
        c.a*=1.0-smoothstep(-.025,.075,d);
    }
    else if(Material>12.5){
        // One projected empty slot: translucent cyan well, white rim and detached corner brackets.
        vec2 pixel=max(fwidth(uv),vec2(.0001));
        vec2 p=abs((uv-.5)/pixel),halfCard=vec2(.5/1.24)/pixel;
        float radius=clamp(min(halfCard.x,halfCard.y)*.08,1.0,4.0);
        vec2 q=p-halfCard+radius;
        float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-radius;
        float rim=1.0-smoothstep(.5,1.5,abs(d));
        float bracketDistance=max(p.x-halfCard.x-3.0,p.y-halfCard.y-3.0);
        float corner=step(halfCard.x*.62,p.x)*step(halfCard.y*.62,p.y);
        float bracket=(1.0-smoothstep(1.0,2.2,abs(bracketDistance)))*corner;
        float glow=exp(-abs(d)/3.0)*.35;
        float interior=(1.0-smoothstep(-1.0,0.0,d))*.12;
        float pulse=.9+.1*sin(Environment.x*3.0);
        c.rgb=mix(c.rgb,vec3(1.0),rim*.85);
        c.a*=max(max(rim*.82,bracket),max(glow,interior))*pulse*smoothstep(0.0,.008,edge);
    }
    else if(Material>11.5){c=turnTileColor(uv,true);}
    else if(Material>10.5){
        vec2 q=(uv-.5)*2.0;float r=length(q),angle=atan(q.y,q.x),phase=Environment.x*.35;
        float rim=.62+.035*sin(angle*3.0+phase)+.025*cos(angle*5.0-phase);
        float core=1.0-smoothstep(.45,.65,r);
        float halo=exp(-abs(r-rim)*17.0);
        vec3 glow=mix(vec3(.18,.75,.63),vec3(.52,.14,.80),.5+.5*sin(angle*2.0+phase));
        c.rgb=mix(vec3(.055,.045,.14),glow,halo*.9);
        c.a*=max(core*.83,halo*.94)*(1.0-smoothstep(.88,1.0,r));
    }
    else if(Material>9.5){c.rgb=liveSurface(tableCoordinates(),true);}
    else if(Material>8.5){
        // Recessed card wells use derivative-sized rounded bevels, without a texture allocation.
        vec2 pixel=max(fwidth(uv),vec2(.0001));
        float bevel=clamp(min(1.0/pixel.x,1.0/pixel.y)*.035,1.2,4.0),radius=bevel*1.5;
        vec2 q=abs((uv-.5)/pixel)-(.5/pixel-vec2(radius));
        float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-radius;
        c.a*=1.0-smoothstep(-.6,.6,d);
        vec3 well=mix(vec3(.32,.33,.35),vec3(.27,.28,.30),uv.y);
        well*=1.0-.25*exp(-max(0.0,-d-bevel)*.5);
        float frame=smoothstep(-bevel*1.7,-bevel,d);
        c.rgb=mix(well,tint.rgb*.70,frame);
        c.rgb+=exp(-abs(d+bevel*.65)*1.5)*tint.rgb*.42;
    }else if(Material>7.5){
        // The cosmetic quad is 1.24 times the card; its halo never enters hit testing.
        // Derivatives keep the bright inner edge even in the far, projected row.
        vec2 pixel=max(fwidth(uv),vec2(.0001));
        vec2 halfCard=vec2(.5/1.24)/pixel;
        float radius=clamp(min(halfCard.x,halfCard.y)*.055,1.0,3.0);
        vec2 q=abs((uv-.5)/pixel)-halfCard+radius;
        float distance=length(max(q,0.0))+min(max(q.x,q.y),0.0)-radius;
        float spread=clamp(min(halfCard.x,halfCard.y)*.16,2.0,12.0);
        float glow=exp(-pow(max(distance,0.0)/spread,2.0)*1.6);
        float core=1.0-smoothstep(.25,1.25,abs(distance-.25));
        float pulse=.88+.07*sin(Environment.x*2.4);
        c.rgb=mix(c.rgb,vec3(1.0),core*.85);
        c.a*=max(core,glow*.62*pulse)*smoothstep(-1.2,-.3,distance)*smoothstep(0.0,.008,edge);
    }else if(Material>6.5){c=turnTileColor(uv,false);}
    else if(Material>5.5){
        vec2 p=uv*vec2(Environment.y*9.0,9.0);
        c.rgb=environmentSurface(p,uv.y,false);
        vec3 nearColor=vec3(0),farColor=vec3(0);
        for(int i=0;i<11;i++){nearColor+=palette(i)*weight(i,1.0);farColor+=palette(i)*weight(i,0.0);}
        float nearGlow=exp(-dot((uv-vec2(.18,.92))*vec2(Environment.y,1),(uv-vec2(.18,.92))*vec2(Environment.y,1))*4.0);
        float farGlow=exp(-dot((uv-vec2(.82,.08))*vec2(Environment.y,1),(uv-vec2(.82,.08))*vec2(Environment.y,1))*4.0);
        c.rgb+=nearColor*nearGlow*.16+farColor*farGlow*.12;
    }
    // Dim the playfield, never card faces, their shadows, or the target halo.
    if(SelectionDim>0.0&&((Material>1.5&&Material<2.5)||(Material>5.5&&Material<7.5)||(Material>8.5&&Material<12.5)))
        c.rgb*=1.0-SelectionDim;
    if(c.a<.003)discard;
    fragColor=c;
}
