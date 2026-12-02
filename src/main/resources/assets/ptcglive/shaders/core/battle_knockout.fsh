#version 150
in vec2 effectUV;
in vec4 tint;
uniform vec4 Phase;
out vec4 fragColor;

float bell(float x) { return exp(-x*x); }
void over(inout vec4 light, vec3 color, float opacity) {
    float a=clamp(opacity,0.,1.);
    light=vec4(mix(light.rgb,color,a),a+light.a*(1.-a));
}

void main() {
    vec2 p=(effectUV-.5)*4.4;
    float r=length(p*vec2(1.,1.09)),angle=atan(p.y,p.x+.000001),t=Phase.w;
    float rim=Phase.z,split=smoothstep(.25,.40,t);
    vec3 aqua=vec3(.12,.98,1.),ice=vec3(.75,1.,1.);
    vec4 light=vec4(0.);

    // Short cyan needles cross the printed face before the luminous wave begins.
    float needle=pow(max(0.,cos(13.*angle+1.5*sin(3.*angle))),11.);
    float charge=1.-smoothstep(.095,.155,t);
    over(light,aqua,charge*(.54*bell(r/(.22+t*3.2))+.44*needle*bell(r/.73)));
    over(light,ice,charge*bell(r/(.065+t*.91)));

    // The broad exterior is initially cyan, then whites out as the outer rim grows.
    float wash=smoothstep(.055,.14,t)*(1.-smoothstep(.30,.48,t));
    float spokes=pow(max(0.,cos(7.*angle+.8*sin(3.*angle))),5.);
    float edge=1.-smoothstep(1.78,2.19,max(abs(p.x),abs(p.y)));
    over(light,mix(aqua,ice,smoothstep(.13,.26,t)),
         edge*wash*(1.12*bell(r/1.30)+(.38+.24*spokes)*bell(r/1.72)));
    float sideRay=bell(p.y/.046)*bell(p.x/1.36);
    over(light,aqua,edge*sideRay*smoothstep(.09,.16,t)*(1.-smoothstep(.34,.48,t))*.73);

    // The white disk fills the first rim. A second, ragged cyan front travels
    // across its interior, dividing the light into islands before revealing the table.
    float disk=rim*(1.-.075*sin(6.*angle+.6)*split);
    float blur=mix(.18,.05,smoothstep(.095,.157,t));
    float inside=1.-smoothstep(disk-blur,disk+blur,r);
    float flecks=sin(20.*p.x+8.*p.y)*sin(14.*p.y-4.*p.x)+.33*cos(24.*r-3.*angle);
    float islands=smoothstep(-.33,.47,flecks);
    float white=Phase.x*smoothstep(.035,.112,t)*(1.-smoothstep(.33,.49,t));
    over(light,mix(aqua,vec3(1.),1.-split*.86*(1.-islands)),inside*white);
    float inner=.18+2.75*clamp(t-.254,0.,.123)+1.23*max(0.,t-.377);
    float roughInner=inner+.029*sin(7.*angle+t*7.)*(1.-smoothstep(.34,.46,t));
    float front=bell((r-roughInner)/mix(.032,.015,smoothstep(.38,.50,t)));
    float secondLife=smoothstep(.246,.307,t);
    over(light,ice,Phase.y*secondLife*bell((r-inner)/.080)*.56);
    over(light,mix(aqua,ice,smoothstep(.42,.54,t)),Phase.y*secondLife*front);
    float firstLife=Phase.y*(1.-smoothstep(.32,.435,t));
    over(light,aqua,firstLife*(.78*bell((r-rim)/.018)+.50*bell((r-rim+.045)/.014)));
    over(light,ice,firstLife*.78*bell((r-rim-.028)/.043));

    float dust=smoothstep(.30,.435,t)*(1.-smoothstep(.50,.70,t));
    if(dust>0.){
        float cloud=bell(r/.58)*(1.-smoothstep(.47,.60,t));
        over(light,mix(aqua,ice,islands*.65),dust*cloud*(.60+.38*islands));
        for(int i=0;i<14;i++){
            float index=float(i),theta=index*2.399963,seed=fract(index*.618034);
            float distance=sqrt((index+.2)/14.)*(.57+.57*(t-.30));
            vec2 center=vec2(cos(theta),sin(theta))*distance;
            vec2 q=p-center;
            float size=(.04+.067*seed)*(1.-.53*smoothstep(.44,.65,t));
            float spot=dot(q,q)/(size*size);
            over(light,aqua,dust*.88*exp(-.27*spot));
            over(light,ice,dust*exp(-2.4*spot));
        }
    }
    fragColor=vec4(light.rgb/max(light.a,.0001),light.a)*tint;
}
