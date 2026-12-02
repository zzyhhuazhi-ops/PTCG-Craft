#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 CameraMatrix;
uniform mat4 LayoutMatrix;
uniform vec4 Environment;
uniform vec4 SurfaceFrame;
out vec2 uv;
out vec4 tint;
out vec2 tablePlane;
out vec2 matUv;
out vec3 layoutCoord;
flat out int planeMotif;
noperspective out vec2 screenUv;
void main(){
    gl_Position=CameraMatrix*vec4(Position,1.0);uv=UV0;tint=Color;
    screenUv=vec2(gl_Position.x/gl_Position.w*.5+.5,.5-gl_Position.y/gl_Position.w*.5);
    // Perspective passes draw world X/Z; flat passes use an identity clip matrix.
    // Smooth interpolation keeps printed details attached to the same plane as cards.
    bool perspective=abs(CameraMatrix[1][3])+abs(CameraMatrix[2][3])>.0001;
    tablePlane=perspective?Position.xz:vec2((UV0.x-.5)*Environment.y,UV0.y-.5)*6.9;
    // Affine coordinates on the physical plane: all motif shapes share its perspective interpolation.
    planeMotif=perspective&&SurfaceFrame.z>0.0?1:0;
    matUv=planeMotif==1
        ?vec2(.5,.435)+(Position.xz-SurfaceFrame.xy)*SurfaceFrame.zw:screenUv;
    // Homogeneous reference coordinates keep the authored outline/shore/custom art on the plane.
    vec4 layoutClip=LayoutMatrix*vec4(Position,1.0);
    layoutCoord=vec3(layoutClip.x*.5+layoutClip.w*.5,layoutClip.w*.5-layoutClip.y*.5,layoutClip.w);
}
