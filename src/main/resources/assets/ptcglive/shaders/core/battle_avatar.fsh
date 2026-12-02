#version 150
in vec2 effectUV;
in vec4 tint;
uniform sampler2D Sampler0;
uniform float Opacity;
out vec4 fragColor;

void main() {
    vec2 uv = clamp(effectUV, vec2(0.001), vec2(0.999));
    vec4 face = texture(Sampler0, (vec2(8.0, 8.0) + uv * 8.0) / 64.0);
    vec4 hat = texture(Sampler0, (vec2(40.0, 8.0) + uv * 8.0) / 64.0);
    float circle = 1.0 - smoothstep(0.93, 1.0, length(effectUV * 2.0 - 1.0));
    fragColor = vec4(mix(face.rgb, hat.rgb, hat.a), face.a * circle * Opacity) * tint;
}
