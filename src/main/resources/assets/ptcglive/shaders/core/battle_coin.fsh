#version 150
in vec2 effectUV;
in vec4 tint;
uniform vec4 Coin;
uniform float Reflection;
out vec4 fragColor;

float ridge(float d,float width,float aa){return 1.-smoothstep(width-aa,width+aa,abs(d));}
void main(){
    vec2 p=(effectUV-.5)*2.05;
    float r=length(p),aa=clamp(fwidth(r)*.65,.003,.04);
    float coverage=1.-smoothstep(1.-aa,1.+aa,r);
    float c=cos(Coin.z),s=sin(Coin.z);
    vec2 board=vec2(p.x*c-p.y*s,p.x*s+p.y*c);
    float light=dot(board,normalize(vec2(-.68,-.73)));
    float stripe=exp(-pow(abs(board.x*.72-board.y*.59+.18-(1.-Coin.w)*.47)/.27,2.));
    vec3 ink=vec3(.009,.008,.014);
    vec3 surface;
    if(Coin.x>.5){
        float enamelLight=clamp(.53+.64*light+.22*stripe+.09*sin(board.x*9.+board.y*4.),0.,1.);
        vec3 red=mix(vec3(.85,.006,.019)*(1.+.07*light)+stripe*vec3(.08,.012,.018),
                     mix(vec3(.54,.0,.025),vec3(.985,.19,.29),enamelLight),Reflection);
        vec3 ivory=vec3(.966,.978,.986)+.024*stripe;
        surface=mix(red,ivory,smoothstep(-aa,aa,p.y));
        float hub=.258+.042*Reflection;
        float seam=max(ridge(p.y,.055,aa),1.-smoothstep(hub-aa,hub+aa,r));
        surface=mix(surface,ink,seam);
        surface=mix(surface,ivory,1.-smoothstep(.163-aa,.163+aa,r));
        surface=mix(surface,ink,smoothstep(.809-aa,.809+aa,r));
        vec3 silver=vec3(.49,.50,.51)+(.19+.19*Reflection)*light+(.08+.13*Reflection)*stripe+.05*cos((r-.952)*53.);
        surface=mix(surface,silver,smoothstep(.93-aa,.93+aa,r));
    }else{
        surface=vec3(.025,.018,.035)+(.010+.012*light+.014*stripe);
        float stamp=max(ridge(r-.835,.024,aa),ridge(r-.728,.014,aa));
        stamp=max(stamp,ridge(r-.195,.040,aa));
        stamp=max(stamp,ridge(p.y,.043,aa)*smoothstep(.172,.235,r)*(1.-smoothstep(.71,.74,r)));
        surface=mix(surface,vec3(.111,.097,.120)+.028*light,stamp);
        surface=mix(surface,vec3(.042,.034,.049)+.024*light,smoothstep(.90,.95,r));
    }
    fragColor=vec4(clamp(surface,0.,1.)*tint.rgb,coverage*Coin.y*tint.a);
}
