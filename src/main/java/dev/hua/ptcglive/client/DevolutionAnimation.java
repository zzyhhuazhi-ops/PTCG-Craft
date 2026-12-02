package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;

/** Public card replacement, timed to the uninterrupted 294.7..297.1s reference sequence. */
final class DevolutionAnimation {
    static final double REPLACE_MS=640, LAND_MS=1400, DURATION_MS=2400;
    static final long DURATION_NS=(long)(DURATION_MS*1_000_000);
    private DevolutionAnimation() { }
    static double lift(double ms){return smooth((ms-180)/360)*(1-smooth((ms-840)/(LAND_MS-840)));}
    static boolean previous(double ms){return ms<REPLACE_MS;}
    static double veil(double ms){return smooth((ms-325)/265)*(1-smooth((ms-1075)/165));}
    static double rise(double ms){
        double t=Math.clamp((ms-825)/395,0,1);
        return 1.05*Math.pow(t,2.65);
    }
    static Rect lifted(Rect target,double ms){
        double lift=lift(ms);int grow=(int)(target.width()*.012*lift);
        return new Rect(target.x()-grow,target.y()-(int)(target.height()*.015*lift)-grow,
            target.width()+2*grow,target.height()+2*grow);
    }
    static void draw(BattleEffectMesh.Sink mesh,Rect card,double ms,boolean low){
        if(ms<0||ms>=LAND_MS)return;
        double mist=smooth((ms-155)/115)*(1-smooth((ms-400)/175));
        if(mist>0)curl(mesh,card,ms,mist,low);
        double opacity=veil(ms);
        if(opacity>0)(low?LOW_VEIL:HIGH_VEIL).draw(mesh,card,rise(ms),opacity);
    }
    private static void curl(BattleEffectMesh.Sink mesh,Rect card,double ms,double opacity,boolean low){
        double w=card.width(),h=card.height();
        double cx=card.x()+w*.5,cy=card.y()+h*.49;
        int steps=low?10:16;
        for(int arm=0;arm<3;arm++){
            double phase=arm*Math.PI*2/3+.13*Math.sin(arm*2.2)-(ms-290)*.006;
            double lastX=0,lastY=0,lastDx=0,lastDy=0,lastFade=0;
            for(int i=0;i<=steps;i++){
                double t=i/(double)steps,a=phase+t*(2.65+.12*arm),r=.77-.70*t;
                double cos=Math.cos(a),sin=Math.sin(a);
                double x=cx+w*r*cos,y=cy+h*r*sin*.86;
                double fade=Math.sin(Math.PI*t);
                double breadth=Math.min(.84*r,.056+.20*fade);
                double dx=w*cos*breadth,dy=h*sin*breadth*.78;
                if(i>0){
                    for(int band=0;band<RIBBON_EDGE.length-1;band++){
                        double left=RIBBON_EDGE[band],right=RIBBON_EDGE[band+1];
                        int leftColor=RIBBON_COLOR[band],rightColor=RIBBON_COLOR[band+1];
                        mesh.vertex(lastX+lastDx*left,lastY+lastDy*left,tint(leftColor,lastFade*opacity));
                        mesh.vertex(x+dx*left,y+dy*left,tint(leftColor,fade*opacity));
                        mesh.vertex(x+dx*right,y+dy*right,tint(rightColor,fade*opacity));
                        mesh.vertex(lastX+lastDx*right,lastY+lastDy*right,tint(rightColor,lastFade*opacity));
                    }
                }
                lastX=x;lastY=y;lastDx=dx;lastDy=dy;lastFade=fade;
            }
        }
    }
    private static final double[] RIBBON_EDGE={-1,-.56,-.21,0,.24,.61,1};
    private static final int[] RIBBON_COLOR={0x0036A7FF,0x536CAAFF,0xC37EE9FF,0xEEE2FDFF,0xB388F5FF,0x6552D7FF,0x0036A7FF};
    // A static gradient mesh keeps the centre saturated and the border diffuse, also on tiny Bench slots.
    private static final Veil HIGH_VEIL=new Veil(new double[]{-.19,-.09,-.03,0,.035,.12,.29,.5,.71,.88,.965,1,1.03,1.09,1.19});
    private static final Veil LOW_VEIL=new Veil(new double[]{-.16,-.035,0,.07,.28,.5,.72,.93,1,1.035,1.16});
    private static final class Veil {
        private final double[] grid;
        private final int[][] colors;
        Veil(double[] grid){
            this.grid=grid;
            colors=new int[grid.length][grid.length];
            for(int y=0;y<grid.length;y++)for(int x=0;x<grid.length;x++){
                double u=Math.abs(grid[x]-.5),v=Math.abs(grid[y]-.5);
                double outside=Math.max(u-.485,(v-.485)*1.30);
                double edge=Math.clamp(Math.hypot(u*1.63,v*1.98),0,1.25);
                    int red=(int)(70*edge*edge),green=(int)(61+97*edge);
                double a=outside<=0?1:.72*(1-smooth(outside/.047))+.28*(1-smooth(outside/.19));
                colors[y][x]=color((red<<16)|(green<<8)|253,a);
            }
        }
        void draw(BattleEffectMesh.Sink mesh,Rect card,double rise,double opacity){
            double top=card.y()-rise*card.height();
            for(int y=0;y<grid.length-1;y++)for(int x=0;x<grid.length-1;x++){
                double left=card.x()+grid[x]*card.width(),right=card.x()+grid[x+1]*card.width();
                double upper=top+grid[y]*card.height(),lower=top+grid[y+1]*card.height();
                mesh.vertex(left,upper,tint(colors[y][x],opacity));
                mesh.vertex(left,lower,tint(colors[y+1][x],opacity));
                mesh.vertex(right,lower,tint(colors[y+1][x+1],opacity));
                mesh.vertex(right,upper,tint(colors[y][x+1],opacity));
            }
        }
    }
    private static int tint(int argb,double opacity){
        return ((int)Math.round((argb>>>24)*opacity)<<24)|(argb&0xffffff);
    }
    private static int color(int rgb,double a){return ((int)(Math.clamp(a,0,1)*255)<<24)|rgb;}
    private static double smooth(double p){p=Math.clamp(p,0,1);return p*p*(3-2*p);}
}
