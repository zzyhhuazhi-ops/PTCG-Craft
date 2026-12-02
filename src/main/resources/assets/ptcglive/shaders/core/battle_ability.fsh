#version 150
in vec2 effectUV;
in vec4 tint;
uniform vec4 Phase;
out vec4 fragColor;

void main(){
    vec2 p=(effectUV-.5)*vec2(1.8,1.8*88./63.);
    vec2 q=abs(p)-vec2(.5,44./63.)+.035;
    float d=length(max(q,0.))+min(max(q.x,q.y),0.)-.035;
    float aa=max(.008,fwidth(d)),t=Phase.z;
    float inside=1.-smoothstep(-aa,aa,d);
    float wave=.5+.25*sin(10.*p.y+2.1*sin(5.*p.x+3.*t))+.25*cos(11.*p.x+1.7*sin(7.*p.y-4.*t));
    float face=Phase.x*inside*(1.-.16*(1.-Phase.x)*wave);
    float edge=exp(-pow(abs(d-.012)/(.032+.027*wave+aa),2.));
    float width=.14+.15*wave;
    float cloud=exp(-pow(abs(d-.045)/width,2.));
    float shell=Phase.y+.13*pow(Phase.x,4.);
    float motes=0.;
    for(int i=0;i<14;i++){
        if(i>=8 && Phase.w<.8)break;
        float seed=fract(float(i)*.618034+.37),offset=fract(float(i)*.414214+.18);
        float a=float(i)*2.39996+.2*sin(float(i)*3.7);
        vec2 dir=vec2(cos(a),sin(a));
        float border=min(.5/max(.001,abs(dir.x)),(44./63.)/max(.001,abs(dir.y)));
        float age=clamp((t-.16-offset*.09)/(.48+seed*.25),0.,1.);
        vec2 local=p-dir*(border+.055+(.09+.29*offset)*age);
        vec2 axes=vec2(dot(local,dir)/(.032+.043*seed),dot(local,vec2(-dir.y,dir.x))/(.018+.019*offset));
        motes+=exp(-dot(axes,axes))*smoothstep(0.,.18,age)*(1.-smoothstep(.48,1.,age))*(.75+.25*sin(t*9.+a));
    }
    float gold=clamp((shell*cloud*(.67+.19*wave)+motes*.75)*Phase.w,0.,1.);
    float white=clamp(face+(1.-face)*(shell*edge*.78+motes*.68),0.,1.);
    float coverage=white+(1.-white)*gold*.82;
    vec3 color=white*vec3(1.,1.,.975)+(1.-white)*gold*vec3(1.,.925,.37);
    fragColor=vec4(color*tint.rgb*tint.a,coverage*tint.a);
}
