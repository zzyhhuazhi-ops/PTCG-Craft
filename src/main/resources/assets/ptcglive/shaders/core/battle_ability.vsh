#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 CameraMatrix;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float OnTable;
out vec2 effectUV;
out vec4 tint;
void main(){
    gl_Position=OnTable>.5?CameraMatrix*vec4(Position,1.):ProjMat*ModelViewMat*vec4(Position,1.);
    effectUV=UV0;
    tint=Color;
}
