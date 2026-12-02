#version 150
in vec2 effectUV;
in vec4 tint;
uniform vec4 Phase;
uniform float Element;
out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);}
float cloud(vec2 p){return noise(p)*.57+noise(p*2.03+5.1)*.28+noise(p*4.07-2.9)*.15;}
float gaussian(float x){return exp(-x*x);}
// Fine spray follows the curl of the leading leaves, then splits into drifting flecks.
vec4 leafSpray(vec2 p,float time){
    float grow=smoothstep(.04,.19,time);
    vec2 q=(p-vec2(-.06,-.065)*grow)*vec2(.98,1.09);
    float r=length(q),angle=atan(q.y,q.x);
    float crown=.5+.5*cos(angle+2.32);
    float reach=(.15+grow*.31)*(.83+.35*crown);
    vec2 flow=q*8.+vec2(time,-time*2.);
    float wobble=Phase.w>.5?noise(flow):cloud(flow);
    float winding=angle-r*2.7+time*3.8+wobble*.94;
    vec2 grainUV=vec2(r*13.-time*4.8,sin(winding)*9.+q.x*4.);
    float grains=Phase.w>.5?noise(grainUV):cloud(grainUV);
    float ridges=.5+.5*sin(winding*8.+2.6*grains);
    float haze=1.-smoothstep(reach-.12,reach+.08,r+.11*(.5-grains));
    float gap=smoothstep(.12,.30,r+(time-.20)*.55);
    float strands=smoothstep(.27,.81,ridges*.67+grains*.47);
    float spray=haze*gap*(.36+.64*crown)*strands;
    float edge=(r-reach+.065+.084*(.5-wobble))/.092;
    float film=exp(-edge*edge);
    float flecks=film*smoothstep(.49,.76,grains+.17*ridges)*strands;
    vec3 rgb=mix(vec3(.21,.83,.035),vec3(.84,1.,.13),clamp(.55*grains+.47*ridges,0.,1.));
    return vec4(rgb,clamp(spray*.66+flecks*.43,0.,.84)*Phase.z)*tint;
}
vec4 psychicImpact(vec2 p,float time,bool reduced,bool fairy){
    float r=length(p),a=atan(p.y,p.x);
    vec2 flow=p*4.5+vec2(time*1.3,-time*1.8);
    float n=reduced?noise(flow):cloud(flow);
    vec2 grainUV=p*15.+vec2(time*-3.,time*2.);
    float grain=reduced?noise(grainUV):cloud(grainUV);
    float wobble=.029*sin(3.*a-time*7.)+.044*(n-.5);
    float grow=smoothstep(.065,.165,time);
    float radius=.22+.16*grow+wobble*.63;
    if(fairy)radius=.20+.19*smoothstep(.045,.38,time)+wobble*.47;
    float disc=1.-smoothstep(radius-.12,radius+.04,r);
    float violet=disc*(.48+.38*n);
    float perimeter=gaussian((r-radius)/.067);
    float surface=gaussian((r-radius+.025+.020*sin(a*4.-time*7.))/.015);
    float ribbons=0.,fine=0.;
    for(int i=0;i<4;i++){
        if(reduced&&i>1)break;
        float k=float(i);
        float tilt=k*1.82+time*(i%2==0?2.4:-1.7);
        vec2 q=mat2(cos(tilt),-sin(tilt),sin(tilt),cos(tilt))*p;
        q.y*=1.03+.105*k;
        float turn=atan(q.y,q.x)+time*(3.+k);
        float orbit=radius*(.98+.09*sin(turn*2.+k))+.034*sin(turn*3.+n*3.+k);
        float segment=.24+.76*smoothstep(-.55,.77,sin(turn+k*2.7));
        float d=length(q)-orbit;
        ribbons+=gaussian(d/(.017+.014*n))*segment;
        fine+=gaussian((d-.032-.012*n)/.009)*segment;
    }
    float spikes=0.,tips=0.,facets=0.;
    for(int i=0;i<15;i++){
        if(reduced&&i>=9)break;
        float k=float(i),seed=hash(vec2(k,2.));
        float angle=k*2.39996+.18*sin(4.*k+time*9.);
        vec2 axis=vec2(cos(angle),sin(angle));
        float along=dot(p,axis),across=dot(p,vec2(-axis.y,axis.x));
        float reach=.40+.47*seed;
        float u=clamp((along-.23)/(reach-.23),0.,1.);
        across+=(fairy?.021:.085)*sin(u*2.9+k+time*7.)*u;
        float width=(.072+.067*seed)*(1.-u)*(.62+.68*grain);
        float mask=smoothstep(.17,.36,along)*(1.-smoothstep(reach-.06,reach,along));
        spikes+=mask*(1.-smoothstep(width*.35,width+.043,abs(across+.018*(grain-.5))));
        tips+=mask*gaussian((across+.013*sin(u*12.+k))/(.008+.27*width));
        if(fairy){
            float cut=across/max(.01,width)+.6*u;
            facets+=mask*(1.-smoothstep(.65,1.15,abs(cut)))*smoothstep(-.15,.38,cut);
        }
    }
    float flare=(1.-smoothstep(.31,.57,time))*grow;
    float shell=Phase.z*(.43+.57*smoothstep(.16,.24,time))*(1.-.45*smoothstep(.35,.76,time));
    float wake=gaussian((r-radius-.065)/.19)*smoothstep(.30,.68,grain+.18*sin(4.*a+9.*r-time*7.));
    float dissolve=smoothstep(.49,.83,time);
    float arcLight=(.60+.31*grain)*(1.-.72*dissolve);
    float diskColor=clamp(.28+.62*n+.17*cos(a+r*8.-time*7.),0.,1.);
    vec3 rgb=mix(vec3(.37,.035,.53),vec3(.96,.22,1.),diskColor);
    if(fairy){
        // Fantasia Force holds a darker orb behind a pair of turning luminous rims.
        rgb=mix(vec3(.32,.045,.43),vec3(.96,.27,.85),diskColor);
        violet=disc*(.81+.18*n);
        float inner=radius*(.78+.085*sin(2.*a-time*6.));
        fine+=gaussian((r-inner)/.014)*(.54+.42*cos(a-time*4.));
        shell=Phase.z*(.52+.48*smoothstep(.08,.18,time));
    }
    float emission=clamp(ribbons*.58+perimeter*.26+spikes*flare*(fairy?.45:.69),0.,1.);
    rgb=mix(rgb,vec3(1.,.31,.98),emission);
    if(fairy){
        rgb=mix(rgb,vec3(.53,.13,.72),clamp(facets*flare*.74,0.,1.));
        arcLight*=.86*(1.-.62*smoothstep(.47,.65,time));
    }
    rgb=mix(rgb,vec3(1.,.97,1.),clamp((fine*.74+ribbons*.51+surface)*arcLight+tips*flare*(fairy?.39:.81)+grain*.26*wake,0.,1.));
    float lead=1.-smoothstep(.023,.065,time);
    float pulse=.75+.25*smoothstep(.12,.17,time);
    float flash=Phase.y*(1.-smoothstep(.18,.59*pulse+.39*lead,r+.034*sin(a*7.)+.09*(n-.5)));
    if(fairy){
        float spoke=pow(max(0.,cos(5.*a+.72)),7.);
        float second=smoothstep(.047,.084,time);
        float initial=1.-smoothstep(0.,.043,time);
        float tip=.18+.09*initial+.20*second+spoke*(.18+.19*second);
        flash=Phase.y*(1.-smoothstep(.095,tip,r+.043*(n-.5)));
        flash*=1.-.32*second*smoothstep(.49,.72,grain)*smoothstep(.12,.25,r);
        flash+=Phase.y*second*gaussian((r-.30-.07*sin(6.*a+grain))/.085)
            *(.38+.29*smoothstep(.3,.71,n));
    }
    float halo=gaussian(r/.72)*.39;
    if(fairy)halo=gaussian(r/.76)*(.76+.18*n)*(1.-.62*smoothstep(.48,.70,time));
    rgb=mix(rgb,vec3(1.,.99,1.),clamp(flash*1.42+.24*lead*Phase.y,0.,1.));
    float alpha=clamp(flash*1.62+shell*(violet+perimeter*.54+halo+(ribbons+fine*.52)*(1.-.64*dissolve)+spikes*flare+wake*.62),0.,1.);
    if(fairy){
        float fringe=Phase.y*gaussian((r-.24)/.21)*.28;
        rgb=mix(rgb,vec3(1.,.62,.96),fringe*(1.-min(flash,1.)));
        alpha=min(1.,alpha+fringe);
        // The two contact pulses light the air around the star as well as its white core.
        float bloom=Phase.y*gaussian(r/(.59+.09*cos(5.*a+.72)))*(.88+.10*n);
        rgb=mix(rgb,vec3(1.,.84,.98),bloom*(1.-min(flash*1.42,1.)));
        alpha+=bloom*(1.-alpha);
    }
    return vec4(rgb,alpha*(1.-smoothstep(.86,1.,r)))*tint;
}
vec4 fightingImpact(vec2 p,float time,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    float grow=smoothstep(.139,.30,time);
    vec2 dustUV=p*4.7+vec2(.35*time,1.6*time);
    float n=reduced?noise(dustUV):cloud(dustUV);
    float grit=noise(p*18.+vec2(-time*2.,time));
    float reach=.31+.16*grow+.034*(n-.5)+.018*sin(2.*a+time*6.);
    float rotation=a+time*2.9;
    float outer=gaussian((r-reach)/(.017+.022*n+.009*cos(rotation*2.)));
    float inner=gaussian((r-reach+.090+.026*sin(rotation*2.))/.016);
    float gap=smoothstep(-.66,.0,sin(rotation*3.+.6*n));
    float rings=(outer*(.31+.69*gap)+inner*(.64+.36*cos(rotation*2.)))*smoothstep(.22,.34,time);
    float curling=.12*sin(3.*a-r*7.+time*5.)+.21*(n-.5);
    float dust=gaussian((r-reach-.06-curling)/.17)*smoothstep(.28,.64,n+.20*grit);
    float fill=(1.-smoothstep(reach-.14,reach+.03,r))*(.30+.34*n);
    float rays=0.,hot=0.;
    for(int i=0;i<12;i++){
        if(reduced&&i>=8)break;
        float k=float(i),seed=hash(vec2(k,14.));
        float angle=2.39996*k+.18*seed;
        vec2 axis=vec2(cos(angle),sin(angle));
        float along=dot(p,axis),across=abs(dot(p,vec2(-axis.y,axis.x)));
        float extent=.42+.39*seed;
        float tapered=(.035+.083*seed)*clamp(1.-along/extent,0.,1.);
        float mask=smoothstep(.03,.22,along)*(1.-smoothstep(extent-.05,extent,along));
        rays+=mask*(1.-smoothstep(tapered*.66,tapered+.012,across));
        hot+=mask*gaussian(across/(.006+.30*tapered));
    }
    float burst=1.-smoothstep(.235,.38,time);
    float collapse=1.-.80*smoothstep(.025,.067,time);
    float flash=Phase.y*collapse*(1.-smoothstep(.17,.72,r+.035*(n-.5)));
    vec2 axis=normalize(vec2(.94,-.32+.53*smoothstep(.017,.125,time)));
    float slash=gaussian(dot(p,vec2(-axis.y,axis.x))/.024)+gaussian(dot(p,axis)/.035);
    float cross=slash*(1.-smoothstep(.76,1.,r))*(1.-smoothstep(.053,.153,time));
    float firstRing=gaussian((r-.56)/.016)*Phase.y;
    vec3 rgb=mix(vec3(.50,.28,.12),vec3(.92,.67,.33),n+.12*grit);
    rgb=mix(rgb,vec3(1.,.65,.03),clamp(fill*1.9+rings+rays*burst,0.,1.));
    float amberHalo=gaussian((r-.50)/.063)*Phase.y*collapse;
    rgb=mix(rgb,vec3(1.,.78,.09),amberHalo*.88);
    rgb=mix(rgb,vec3(1.,.96,.62),clamp(inner*.82+outer*.43+hot*burst,0.,1.));
    float core=gaussian(r/.34)*burst;
    float second=gaussian((time-.184)/.066);
    rgb=mix(rgb,vec3(1.,.99,.94),clamp(flash*1.55+cross+firstRing+(core*1.35+.68*hot)*second,0.,1.));
    float dustAmount=.38-.19*smoothstep(.43,.76,time);
    float veil=gaussian(r/.83)*gaussian((time-.104)/.049)*.32*(.60+n*.40);
    float alpha=clamp(flash*1.52+amberHalo*.52+cross+firstRing+veil+Phase.z*(fill*.60+rings+dust*dustAmount+rays*burst+core),0.,1.);
    return vec4(rgb,alpha*(1.-smoothstep(.86,1.,r)))*tint;
}
vec4 darknessImpact(vec2 p,float time,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    float travel=smoothstep(.037,.104,time);
    vec2 flow=p*5.+vec2(time*1.6,-time*2.8);
    float n=reduced?noise(flow):cloud(flow);
    float grain=noise(p*17.+vec2(-time*3.,time));
    float dim=1.-smoothstep(.29,.86,r+.12*(n-.5));
    float after=smoothstep(.17,.42,time);
    float smoke=gaussian((r-.21-.16*travel)/.25)*smoothstep(.20,.78,n+.15*sin(a*4.-7.*r+time*9.));
    float strokes=0.,rim=0.,shards=0.;
    for(int i=0;i<13;i++){
        if(reduced&&i>=9)break;
        float k=float(i),seed=hash(vec2(k,23.));
        float direction=k*2.39996+.39*sin(k*3.7)+.46*seed+time*(seed-.55)*2.2;
        vec2 axis=vec2(cos(direction),sin(direction));
        float along=dot(p,axis),across=dot(p,vec2(-axis.y,axis.x));
        float extent=(.30+.38*seed)*travel*(.75+.36*max(0.,-axis.y));
        float u=clamp(along/max(.025,extent),0.,1.);
        float bend=(seed-.28)*.34*u*u*(.70+.4*travel);
        float width=(.024+.073*seed)*sin(3.14159*u)*(.58+.55*grain);
        float d=across-bend;
        float mask=smoothstep(.015,.12,along)*(1.-smoothstep(extent-.028,extent,along));
        float breakup=smoothstep(.15,.49,n+grain*.21-u*.27*after);
        strokes+=mask*breakup*(1.-smoothstep(width*.60,width+.013,abs(d)));
        rim+=mask*gaussian((d+.72*width)/(.007+.22*width));
        vec2 flake=p-axis*(extent+.09+.12*after)-vec2(-axis.y,axis.x)*(bend+.035*sin(k+time*9.));
        vec2 scaled=vec2(dot(flake,axis)/(.029+.031*seed),dot(flake,vec2(-axis.y,axis.x))/.014);
        float sliver=dot(scaled,scaled);
        shards+=gaussian(sliver)*smoothstep(.115,.21,time);
    }
    float ink=smoothstep(.037,.080,time)*(1.-.77*smoothstep(.12,.235,time))*(1.-smoothstep(.23,.41,time));
    float spark=Phase.y*gaussian(r/(.144-.068*smoothstep(.015,.070,time)));
    float pin=Phase.y*gaussian(r/.033);
    float pulse=smoothstep(.054,.082,time)*(1.-smoothstep(.099,.161,time));
    float petals=.17+.038*cos(5.*a+.4)+.047*sin(7.*a)+.060*(n-.5);
    float core=(1.-smoothstep(petals-.05,petals+.04,length(p*vec2(.85,1.06))))*pulse;
    vec3 rgb=mix(vec3(.035,.078,.094),vec3(.19,.38,.35),n);
    rgb=mix(rgb,vec3(.013,.060,.054),clamp(strokes,0.,1.));
    rgb=mix(rgb,vec3(.43,.70,.65),clamp(rim*.62+smoke*.16,0.,1.)*ink);
    rgb=mix(rgb,vec3(.87,.61,.91),spark);
    rgb=mix(rgb,vec3(1.,.94,.99),pin);
    float halo=gaussian(r/.32)*pulse;
    rgb=mix(rgb,vec3(.55,1.,.94),halo);
    // Two torn pale streamers rise behind the impact instead of rotating with the dark splinters.
    float rise=-p.y;
    float plumes=0.;
    for(int i=0;i<2;i++){
        float side=i==0?-1.:1.;
        float height=.50+.14*float(i);
        float u=clamp(rise/height,0.,1.);
        float center=side*(.015+.27*u)+.036*sin(u*5.+time*20.+float(i));
        float width=(.028+.064*sin(3.14159*u))*(1.-.7*u);
        float across=(p.x-center-.068*(n-.5))/width;
        float strands=.50+.50*sin(6.*across+5.*grain+8.*u);
        float film=gaussian(across)*(.30+.36*grain+.42*strands)
            +.27*gaussian((across-side*.90)/.73)*smoothstep(.35,.65,grain);
        plumes+=film*smoothstep(.03,.16,rise)*(1.-smoothstep(height-.09,height,rise))
            *smoothstep(.24,.68,n+.27*grain);
    }
    plumes*=smoothstep(.078,.109,time)*(1.-smoothstep(.165,.242,time));
    rgb=mix(rgb,vec3(.72,.90,.88),clamp(plumes*1.57,0.,1.));
    rgb=mix(rgb,vec3(.98,1.,1.),core);
    float shade=.55-.27*smoothstep(.12,.29,time);
    float alpha=clamp(Phase.z*(dim*shade+smoke*(.34-.10*after))+(strokes+rim*.45)*ink+
        shards*(1.-after)*.68+spark+core+halo*.65+plumes,0.,1.);
    return vec4(rgb,alpha*(1.-smoothstep(.84,1.,r)))*tint;
}
vec4 metalImpact(vec2 p,float time,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    vec2 flow=p*6.+vec2(time,-time*2.4);
    float n=reduced?noise(flow):cloud(flow);
    float grain=noise(p*20.+time);
    float spread=smoothstep(.068,.173,time),fall=smoothstep(.218,.405,time);
    float contact=Phase.y*(1.-.63*smoothstep(.027,.065,time))*(1.-smoothstep(.19,.59,r+.064*cos(a*6.+.4)+.064*(n-.5)));
    vec2 axis=normalize(vec2(.94,-.34));
    float slash=gaussian(dot(p,vec2(-axis.y,axis.x))/.035)
        *(1.-smoothstep(.80,1.,r))*gaussian((time-.082)/.028);
    float fog=gaussian(r/(.50-.065*fall))*(.66+.40*n);
    float wall=gaussian((r-.37-.052*sin(a*5.+n*4.))/.17)*smoothstep(.31,.68,n+grain*.16);
    vec3 rgb=mix(vec3(.19,.23,.25),vec3(.77,.83,.83),smoothstep(.20,.76,n));
    rgb*=1.-.19*fall;
    float opacity=fog*(.54+.33*fall)+wall*(.32-.19*fall);
    // The crumbling silver shell leaves irregular flakes in front of the grey afterimage.
    float gritField=noise(p*29.+vec2(time*3.,time*-6.));
    float cloudTime=smoothstep(.15,.23,time)*(1.-smoothstep(.35,.53,time));
    float flakes=wall*cloudTime*smoothstep(.38,.69,gritField);
    rgb=mix(rgb,vec3(.77,.82,.83),flakes*.75);
    opacity+=cloudTime*(fog*.32+wall*.20)+flakes*.58;
    for(int i=0;i<22;i++){
        if(reduced&&i>=13)break;
        float k=float(i),seed=hash(vec2(k,36.)),age=time-.068-.009*mod(k,3.);
        float heading=k*2.39996+.25*sin(k*3.)+age*(seed-.40)*2.8;
        vec2 radial=vec2(cos(heading),sin(heading));
        float flight=spread*(.13+.23*seed)+fall*(.07+.14*seed);
        vec2 q=p-radial*flight-vec2(0.,fall*fall*.065);
        float twist=heading+.71*sin(k*2.1)+fall*(seed-.40)*4.6;
        vec2 facing=vec2(cos(twist),sin(twist));
        float u=dot(q,facing),v=dot(q,vec2(-facing.y,facing.x));
        float halfLen=(.085+.14*seed)*spread,halfWidth=(.059+.085*seed)*spread;
        float taper=clamp(1.-abs(u)/max(.001,halfLen),0.,1.);
        float width=halfWidth*pow(taper,.68)*(.68+.49*grain);
        float mask=(1.-smoothstep(width*.83,width+.012,abs(v+.021*u)))
            *(1.-smoothstep(max(0.,halfLen-.012),max(.001,halfLen),abs(u)));
        float face=smoothstep(-.009,.012,v+u*.11);
        float glint=gaussian((v+.12*u)/(.005+.007*seed));
        float facet=mix(.23+.28*n,.66+.25*grain,face);
        facet+=.34*glint+.21*cos(twist*2.-age*12.)*face;
        float shatter=1.-smoothstep(.201+.055*seed,.31+.09*seed,time);
        rgb=mix(rgb,vec3(facet*.94,facet*.98,facet),mask*shatter);
        opacity=max(opacity,mask*shatter);
        vec2 chip=q-radial*(.13+.12*seed)-vec2(-radial.y,radial.x)*(.045+.07*fall);
        float chipSize=(.021+.039*seed)*(1.-fall*.62);
        float chipDist=(abs(dot(chip,facing))*.73+abs(dot(chip,vec2(-facing.y,facing.x))))/chipSize;
        float mote=(1.-smoothstep(.66,1.,chipDist))*smoothstep(.14,.21,time)*(1.-fall);
        rgb=mix(rgb,mix(vec3(.37,.44,.45),vec3(.97,1.,1.),step(0.,dot(chip,facing))),mote);
        opacity=max(opacity,mote);
    }
    float core=gaussian(r/.24)*(1.-smoothstep(.15,.27,time));
    rgb=mix(rgb,vec3(.98,1.,1.),clamp(contact*1.65+slash+core*Phase.z,0.,1.));
    float alpha=clamp(contact*1.60+slash+(opacity+core)*Phase.z,0.,1.);
    return vec4(rgb,alpha*(1.-smoothstep(.86,1.,r)))*tint;
}
// Dragonite's second burst breaks into turning, crossed golden bands around the card.
vec4 dragonImpact(vec2 p,float t,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    vec2 flow=p*5.3+vec2(t,-t*3.);
    float n=reduced?noise(flow):cloud(flow);
    float grit=noise(p*18.+vec2(-t*3.,t));
    float second=smoothstep(.068,.106,t)*(1.-smoothstep(.15,.255,t));
    float initial=1.-smoothstep(.0,.034,t);
    float flash=Phase.y*(1.-smoothstep(.095,.335+.105*initial+.037*cos(5.*a+.5),r));
    float firstSpokes=pow(max(0.,cos(5.*a+.65)),14.)*(1.-smoothstep(.25,.66,r))*Phase.y;
    float raysOfLight=flash+.80*firstSpokes;
    float body=second*(1.-smoothstep(.11,.42,r+.20*(n-.5)))*(.85+.15*grit);
    float glow=gaussian(r/.55);
    float rings=0.,edge=0.,bronze=0.,rimGlow=0.;
    for(int i=0;i<3;i++){
        float k=float(i);
        float tilt=.62+k*1.24+t*(i==1?-1.15:1.8);
        vec2 q=mat2(cos(tilt),-sin(tilt),sin(tilt),cos(tilt))*p;
        if(i>0)q.y+=.047*sin(q.x*6.+t*5.+k);
        q.y*=i==0?1.04:2.65+k*.29;
        float angle=atan(q.y,q.x);
        float radius=.32+.19*smoothstep(.095,.27,t)+.021*sin(3.*angle+t*7.+k);
        float band=length(q)-radius;
        float segment=.08+.92*smoothstep(-.72,.35,sin(angle+k+t*3.1)+.32*cos(4.*angle-k));
        float width=(.028+.029*n+.015*k)*(.88+.32*cos(2.*angle+t*7.+k));
        rings+=gaussian(band/width)*segment;
        bronze+=gaussian((band+width*.55)/(width*.62))*segment;
        edge+=gaussian((band-width*.24)/(width*.30))*segment*(.48+.52*cos(angle*2.-k+t*4.));
        rimGlow+=gaussian(band/(width*2.4))*segment;
    }
    float orbit=smoothstep(.132,.220,t);
    float dust=gaussian((r-.42-.084*sin(a*3.+n*3.))/.22)*smoothstep(.30,.73,n+.20*grit);
    float spikes=0.,shards=0.,darkFaces=0.;
    for(int i=0;i<17;i++){
        if(reduced&&i>=10)break;
        float k=float(i),seed=hash(vec2(k,37.));
        float angle=k*2.39996+.31*seed+t*(seed-.45);
        vec2 axis=vec2(cos(angle),sin(angle));
        float along=dot(p,axis),across=dot(p,vec2(-axis.y,axis.x));
        float reach=(.41+.43*seed)*(.76+.24*smoothstep(.076,.139,t));
        float w=(.038+.09*seed)*clamp(1.-along/reach,0.,1.)*(.45+1.04*grit);
        spikes+=smoothstep(.025,.19,along)*(1.-smoothstep(reach-.023,reach,along))
            *(1.-smoothstep(w*.60,w+.013,abs(across)));
        float flight=smoothstep(.125,.37,t);
        vec2 chip=vec2(along-(.26+.39*seed+.18*flight),across-.12*flight*(seed-.32));
        float d=abs(chip.x)/(.050+.075*seed)+abs(chip.y)/(.013+.028*seed);
        float chipMask=(1.-smoothstep(.65,1.,d))*flight;
        shards+=chipMask;
        darkFaces+=chipMask*smoothstep(-.014,.005,chip.y+.20*chip.x);
    }
    vec3 rgb=mix(vec3(.69,.40,.08),vec3(1.,.89,.33),n);
    rgb=mix(rgb,vec3(1.,.94,.53),clamp(dust*.58+rings*.85*orbit+shards*.55,0.,1.));
    rgb=mix(rgb,vec3(.49,.30,.095),clamp(bronze*.77*orbit+darkFaces*.81,0.,1.));
    float cloudBand=gaussian((r-.38-.11*sin(4.*a+3.*n))/.23);
    float billows=cloudBand*smoothstep(.39,.70,n+.18*grit)*smoothstep(.072,.15,t)*(1.-smoothstep(.23,.46,t));
    vec3 vapor=mix(vec3(1.,.91,.54),vec3(1.,.99,.89),smoothstep(.39,.68,n));
    rgb=mix(rgb,vapor,clamp(billows*1.39+rimGlow*.14*orbit,0.,1.));
    rgb=mix(rgb,vec3(1.,1.,.97),clamp(raysOfLight*1.46+body*1.16+spikes*second*.67+edge*.88*orbit,0.,1.));
    float mist=.39-.18*smoothstep(.26,.52,t);
    float firstHalo=Phase.y*gaussian((r-.30)/.18)*(.36+.25*n);
    float alpha=raysOfLight*1.48+firstHalo
        +Phase.z*(body+glow*.15+dust*mist+billows*.86+spikes*second*.79+(rings+bronze*.48+rimGlow*.18)*orbit+shards*.83);
    return vec4(rgb,clamp(alpha,0.,1.)*(1.-smoothstep(.87,1.,r)))*tint;
}
// Brave Buddies: a pale contact flash gives way to a broken slate cap between two white fans.
vec4 colorlessImpact(vec2 p,float t,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    float n=noise(p*12.+vec2(t*5.,-t*3.));
    float start=exp(-46.*t);
    float star=pow(max(0.,cos(5.*a+2.8)),4.);
    float flash=(1.-smoothstep(.16,.23+.47*start+star*.44,r))*Phase.y;
    float fan=0.,flecks=0.;
    float expand=smoothstep(.046,.122,t);
    for(int i=0;i<18;i++){
        if(reduced&&i>=12)break;
        float k=float(i),s=hash(vec2(k,71.));
        float side=mod(k,2.)==0.?1.:-1.;
        float angle=i<2?-.39-.08*k:-.34+.79*sin(k*2.40+.63);
        vec2 axis=vec2(side*cos(angle),sin(angle));
        float along=dot(p,axis),across=abs(dot(p,vec2(-axis.y,axis.x)));
        float reach=(i<2?.68:.22+.38*s)*(.48+.52*expand)*(1.-.25*smoothstep(0.,.46,angle));
        float w=(.020+.054*s)*(1.-smoothstep(.035,reach,along))*(.62+.60*n);
        fan+=smoothstep(.035,.18,along)*(1.-smoothstep(reach-.065,reach,along))
             *(1.-smoothstep(w*.34,w+.014,across))*(.60+.36*s);
        float flight=smoothstep(.16,.39,t);
        vec2 dir=vec2(cos(k*2.399+.3),sin(k*2.399+.3));
        float d=abs(dot(p,dir)-(.20+.23*s+.18*flight))/(.030+.035*s)
            +abs(dot(p,vec2(-dir.y,dir.x)))/(.011+.013*s);
        flecks+=(1.-smoothstep(.65,1.,d))*flight;
    }
    float pressure=smoothstep(.045,.095,t)*(1.-smoothstep(.20,.325,t));
    float capGrow=.62+.38*expand;
    vec2 q=(p-vec2(0.,-.06*capGrow))/vec2(.30,.23)/capGrow;
    float face=atan(q.y,q.x);
    float bevel=length(q)-(.82+.08*cos(5.*face)+.21*(n-.5));
    float grain=reduced?n:cloud(p*18.+vec2(t*3.,-t*6.));
    float edgeLight=gaussian(bevel/.24);
    float body=1.-smoothstep(-.10,.15,bevel);
    float slate=gaussian((length((p-vec2(0.,.022))/vec2(.23,.18))-.76-.20*(grain-.5))/.34)
        *smoothstep(-.015,.10,-p.y+.07*grain);
    float facet=.5+.5*cos(floor((face+3.15)*2.5)*3.31);
    vec3 grey=mix(vec3(.075,.11,.17),vec3(.46,.53,.60),.23*facet+.77*grain);
    vec3 rgb=mix(vec3(.94,.96,.96),grey,clamp(slate*1.7,0.,1.));
    float after=gaussian(r/.34)*smoothstep(.16,.24,t)*(1.-smoothstep(.29,.41,t));
    rgb=mix(rgb,grey,after*.83);
    float fanAlpha=min(1.,fan)*pressure;
    float sheen=edgeLight*pressure*.68+fanAlpha+flecks*.90;
    rgb=mix(rgb,vec3(.98,.99,1.),clamp(sheen*(.6+.47*grain)*(1.-.62*slate),0.,1.));
    float halo=gaussian(r/(.29+.34*start))*.55*Phase.y;
    float yellowRadius=.12+(.17+.38*star)*(.46+.54*start);
    vec3 contactColor=mix(vec3(1.,1.,.74),vec3(1.),smoothstep(yellowRadius-.05,yellowRadius+.11,r));
    rgb=mix(rgb,contactColor,clamp(flash*1.2+halo,0.,1.));
    float alpha=flash*1.65+halo+Phase.z*(body*pressure*.92+sheen+after*.78);
    return vec4(rgb,clamp(alpha,0.,1.)*(1.-smoothstep(.90,1.,r)))*tint;
}
vec4 dracoMeteor(vec2 p,float t,bool reduced){
    float r=length(p),a=atan(p.y,p.x);
    float n=reduced?noise(p*8.-t*3.):cloud(p*8.-t*3.);
    float k=noise(p*23.+t*4.);
    float grow=smoothstep(.045,.155,t);
    float rays=.06*pow(max(0.,cos(8.*a+.63)),6.)+.13*pow(max(0.,cos(5.*a-1.1)),12.);
    float distance=r-.11*(n-.5)-rays*grow;
    float burst=smoothstep(.124,.170,t);
    // The white center clears before the gold rim and airborne flecks fade.
    float flash=Phase.y*(1.-.78*smoothstep(.179,.245,t));
    float core=flash*(1.-smoothstep(.065+.07*grow+.09*burst,.22+.09*grow+.13*burst,distance));
    float radius=.31+.16*smoothstep(.09,.32,t);
    float wave=gaussian((r-radius-.095*(n-.5))/.080);
    float ash=Phase.z*gaussian(r/.48)*(.16+.35*k);
    float edge=Phase.z*wave*(.18+.49*k);
    vec3 amber=mix(vec3(.62,.42,.12),vec3(1.,.93,.50),n);
    vec3 color=mix(vec3(.76,.91,.94),amber,smoothstep(.12,.225,t));
    float sparks=0.;
    for(int i=0;i<16;i++){
        if(reduced&&i>=10)break;
        float s=float(i),seed=hash(vec2(s,27.));
        vec2 dir=vec2(cos(s*2.399+.4),sin(s*2.399+.4));
        vec2 q=p-dir*(.18+(.36+.24*seed)*smoothstep(.105,.48,t));
        float star=max(gaussian(q.x/.014)*gaussian(q.y/.053),gaussian(q.y/.013)*gaussian(q.x/.045));
        sparks+=star*(.45+.55*sin(22.*t+s)*sin(22.*t+s));
    }
    float glints=sparks*max(Phase.z,smoothstep(.23,.32,t)*(1.-smoothstep(.47,.65,t)));
    color=mix(color,vec3(1.,.98,.83),clamp(edge+glints,0.,1.));
    color=mix(color,mix(vec3(.94,1.,1.),vec3(1.,1.,.89),grow),clamp(core*1.7,0.,1.));
    float glow=flash*gaussian(r/(.29+.22*grow))*.65;
    return vec4(color,clamp(core*1.45+glow+ash+edge+glints,0.,1.)*(1.-smoothstep(.85,1.,r)))*tint;
}
void main(){
    vec2 p=(effectUV-.5)*2.;float t=Phase.x,r=length(p),a=atan(p.y,p.x);
    if(Element>17.5){fragColor=dracoMeteor(p,t,Element>18.5);return;}
    if(Element>15.5){fragColor=psychicImpact(p,t,Element>16.5,true);return;}
    if(Element>13.5){fragColor=colorlessImpact(p,t,Element>14.5);return;}
    if(Element>11.5){fragColor=dragonImpact(p,t,Element>12.5);return;}
    if(Element>9.5){fragColor=metalImpact(p,t,Element>10.5);return;}
    if(Element>7.5){fragColor=darknessImpact(p,t,Element>8.5);return;}
    if(Element>5.5){fragColor=fightingImpact(p,t,Element>6.5);return;}
    if(Element>3.5){fragColor=psychicImpact(p,t,Element>4.5,false);return;}
    if(Element>1.5 && Element<2.5){fragColor=leafSpray(p,t);return;}
    float spin=t*(Element>.5?-1.7:3.2),cs=cos(spin),sn=sin(spin);
    vec2 flow=mat2(cs,-sn,sn,cs)*p;
    bool reducedFire=Element<-.5;
    vec2 coarseUV=flow*7.+vec2(t*.5,-t*1.3),fineUV=flow*19.+vec2(-t*2.,t);
    bool reducedWater=Element>2.5;
    float n=(reducedFire||reducedWater)?noise(coarseUV):cloud(coarseUV);
    float fine=(reducedFire||reducedWater)?noise(fineUV):cloud(fineUV);
    float front=.44+.035*Phase.w+.025*sin(a*5.-t*8.)+.06*(n-.5);
    vec3 rgb;float alpha;
    if(Element>.5){
        float flashPetal=.335+.044*cos(5.*a+.8)+.041*sin(9.*a)+.15*n;
        float flash=(1.-smoothstep(flashPetal-.22,flashPetal+.16,r))*Phase.y;
        float late=smoothstep(.40,.85,t);
        float lip=front+.045*sin(a*3.+t*6.)+.05*(fine-.5)+late*.047*cos(2.*a-t*4.);
        float depth=sqrt(max(0.,1.-pow(r/lip,2.)));
        float body=(1.-smoothstep(lip-.07,lip+.09,r))*(.70+.30*depth);
        body*=1.-late*(1.-smoothstep(.14,.46,r+.09*(n-.5)));
        float fold=gaussian((r-lip+.055*sin(3.*a+7.*r-t*6.))/.090);
        float foam=gaussian((r-lip)/.115)*smoothstep(.37,.79,fine+.13*sin(a*6.+t*7.));
        float crest=pow(max(0.,cos(7.*a+4.*n-t*3.)),5.);
        float spray=crest*gaussian((r-lip-.08-.07*Phase.w)/.085);
        // The broken sheets sweep across the target as the middle of the water ball clears.
        float turn=2.*a+r*8.5-t*10.+1.35*(n-.5);
        float sheets=smoothstep(.30,.61,t)*smoothstep(.18,.98,cos(turn))
            *gaussian((r-.37-.06*sin(a-t*4.))/.20)*(.53+.47*fine);
        float sheetLip=sheets*gaussian((sin(turn)-.44)/.32);
        float bubbles=0.,shade=0.;
        for(int i=0;i<10;i++){
            if(reducedWater&&i>=6)break;
            float seed=hash(vec2(float(i),7.));
            vec2 center=vec2((hash(vec2(float(i),3.))-.5)*.65,fract(seed-t*.32)*.76-.38);
            vec2 uv=(p-center)/(.018+.035*seed);
            float d=length(uv),mask=(1.-smoothstep(.95,1.12,d))*(1.-smoothstep(.32,.41,length(center)));
            shade+=mask*(.26+.32*uv.y);
            bubbles+=mask*(.45*gaussian((d-.85)/.20)+gaussian(length(uv+vec2(.36,.40))/.31));
        }
        float illumination=clamp(.38+.32*depth+.42*n-.26*p.y-.44*shade,0.,1.);
        rgb=mix(vec3(.10,.62,.94),vec3(.57,1.,1.),illumination);
        float ripples=gaussian(sin(3.*a+n*3.+r*16.-t*8.)*3.)*gaussian((r-lip+.055)/.14);
        rgb=mix(rgb,vec3(.48,.99,1.),sheets);
        rgb=mix(rgb,vec3(.92,1.,1.),clamp(.55*foam+.24*fold+.28*ripples+1.1*bubbles+.37*spray+.88*sheetLip,0.,1.));
        float mist=gaussian((r-.34)/.21)*Phase.y*(.16+.36*n);
        rgb=mix(rgb,vec3(.98,1.,1.),flash*.95);
        alpha=clamp(flash+mist+(body*.95+foam*.51+fold*.36+spray*.89+bubbles*.24+sheets*.82)*Phase.z,0.,1.);
    }else{
        // Filled flash -> thick rotating flame sheets -> detached orange wisps.
        // All phases are continuous in real time; fixed seeds keep frame seeking reproducible.
        vec2 flameUV=flow*4.8+vec2(t*.4,-t*1.5);
        float coarse=reducedFire?noise(flameUV):cloud(flameUV);
        float late=smoothstep(.28,.70,t);
        float orbit=.42+.025*Phase.w+.048*sin(a*3.-t*8.)+.16*(coarse-.5);
        float width=.055+.065*coarse;
        float band=gaussian((r-orbit)/width);
        float curl=gaussian((r-orbit*.76-.055*sin(a*2.+t*7.))/(width*.75));
        float tongues=smoothstep(.34,.61,coarse)*gaussian((r-orbit-.04)/.18);
        float channel=sin(3.*a+9.*r-t*8.+2.7*coarse);
        float holes=smoothstep(.32,.57,coarse+.19*channel);
        float sheet=(band*.81+curl*.58+tongues*1.23)*mix(1.,holes,late);
        float halo=gaussian((r-orbit)/.24)*.33;
        float traceA=(r-orbit*.94-.04*sin(a*2.+t*9.))/.031;
        float traceB=(r-orbit*.70-.065*sin(a*3.-t*8.))/.04;
        float trace=exp(-traceA*traceA)*(.52+.48*sin(a+t*8.))
                   +.85*exp(-traceB*traceB)*(.5+.5*cos(2.*a-t*12.));
        // Folds reach into the fireball and open moving gaps as the outer sheet burns away.
        float twist=sin(3.*a+7.*r-t*10.+coarse*3.);
        float folds=(1.-smoothstep(.36,.55,r))*smoothstep(-.38,.63,twist)
            *smoothstep(.27,.58,coarse+.22*fine)*smoothstep(.06,.24,t);
        // The visible hemisphere carries flame sheets across the face of the card.
        // Rotating the surface coordinates keeps each patch attached as it crosses the rim.
        float ballRadius=.406+.026*sin(a*3.-t*7.)+.038*(coarse-.5);
        vec2 uv=p/ballRadius;
        float z=sqrt(max(0.,1.-dot(uv,uv)));
        float turn=t*6.4;
        vec3 normal=vec3(uv.x*cos(turn)+z*sin(turn),uv.y,z*cos(turn)-uv.x*sin(turn));
        vec2 skinUV=normal.xy*2.65+vec2(normal.z,-normal.z)*1.15;
        float skin=reducedFire?noise(skinUV):cloud(skinUV);
        float pattern=skin+.12*sin(normal.y*9.+normal.z*3.-t*6.);
        float shellMask=(1.-smoothstep(ballRadius-.022,ballRadius+.025,r))*smoothstep(.09,.23,t);
        float sheetFace=shellMask*smoothstep(.36+.16*late,.56+.13*late,pattern);
        float seam=shellMask*gaussian((pattern-.52-.12*late)/.065);
        float plume=(sheet*.63+halo*.8+trace*.86*(1.-late)+folds*.65+sheetFace*1.7+seam*.85)*Phase.z;
        plume*=1.-.38*gaussian((t-.033)/.020);
        float pulse=smoothstep(.025,.088,t)*(1.-smoothstep(.18,.29,t));
        float coreRadius=.255+.052*pulse+.021*sin(a*5.+t*17.)+.019*sin(a*9.-t*9.);
        float solid=(1.-smoothstep(coreRadius-.045,coreRadius+.035,r))*clamp(Phase.y*1.55,0.,1.);
        float rays=0.;
        for(int i=0;i<15;i++){
            if(reducedFire&&i>=9)break;
            float seed=hash(vec2(float(i),4.));
            float angle=float(i)*2.399963+.24*seed+.16*sin(t*19.+float(i));
            vec2 axis=vec2(cos(angle),sin(angle));
            float along=dot(p,axis),across=abs(dot(p,vec2(-axis.y,axis.x)));
            float opening=1.-smoothstep(.035,.085,t);
            float fan=smoothstep(.09,.14,t)*(1.-smoothstep(.18,.29,t));
            float reach=(.40+.52*seed)*(.65+.45*max(opening,fan))*(.84+.16*sin(t*24.+float(i)));
            float taper=(.024+.091*hash(vec2(float(i),9.)))*(.7+.5*max(opening,fan));
            float edge=taper*clamp(1.-along/reach,0.,1.);
            rays+=smoothstep(0.,.10,along)*(1.-smoothstep(reach-.035,reach,along))
                 *(1.-smoothstep(edge*.7,edge+.006,across));
        }
        vec2 firstAxis=normalize(vec2(.65,.79));
        float tip=abs(dot(p,firstAxis)),across=abs(dot(p,vec2(-firstAxis.y,firstAxis.x)));
        float lance=(1.-smoothstep(.91,1.,tip))*(1.-smoothstep(.014,.026,across-.075*(1.-tip)));
        rays+=lance*(1.-smoothstep(.035,.09,t));
        rays=clamp(rays,0.,1.)*Phase.y;
        float heat=clamp(band*.7+curl*.55+coarse*.55,0.,1.);
        rgb=mix(vec3(1.,.24,.008),vec3(1.,.87,.04),heat);
        rgb=mix(rgb,vec3(1.,.95,.20),(1.-late)*.75);
        rgb=mix(rgb,vec3(1.,1.,.83),clamp((band+curl)*.25+trace,0.,1.)*(1.-late));
        float facing=clamp(.52+.24*z-.22*normal.y+.19*(fine-.5),0.,1.);
        rgb=mix(rgb,vec3(1.,.74+.24*facing-.36*late,.025+.1*facing),sheetFace*.84);
        rgb=mix(rgb,vec3(1.,1.,.66),seam*(1.-late)*.76);
        rgb=mix(rgb,vec3(1.,.94,.12),rays);
        rgb=mix(rgb,vec3(1.,1.,.96),clamp(solid*1.5+rays*(.48+.31*gaussian((t-.033)/.022)),0.,1.));
        alpha=clamp(solid+plume+rays,0.,1.);
    }
    alpha*=1.-smoothstep(.88,1.,r);
    fragColor=vec4(rgb,alpha)*tint;
}
