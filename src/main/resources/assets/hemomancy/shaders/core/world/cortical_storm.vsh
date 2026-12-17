#version 150

// The Cortical Storm's cloud banks: each bank is a box drawn round it, its corners camera-relative world offsets, so
// the interpolated position is the world direction of the view ray. StormView is the camera's rotation. The bank a
// vertex belongs to is its UV0.x; its values ride a matrix uniform, chosen here once per vertex.

uniform mat4 StormView;
uniform mat4 ProjMat;
uniform mat4 Bank0;
uniform mat4 Bank1;
uniform mat4 Bank2;
uniform mat4 Bank3;
uniform mat4 Bank4;
uniform mat4 Bank5;
uniform mat4 Bank6;
uniform mat4 Bank7;
uniform mat4 Bank8;
uniform mat4 Bank9;
uniform mat4 Bank10;
uniform mat4 Bank11;
uniform mat4 Bank12;
uniform mat4 Bank13;
uniform mat4 Bank14;
uniform mat4 Bank15;
uniform mat4 Bank16;
uniform mat4 Bank17;
uniform mat4 Bank18;
uniform mat4 Bank19;
uniform mat4 Bank20;
uniform mat4 Bank21;
uniform mat4 Bank22;
uniform mat4 Bank23;
uniform mat4 Bank24;
uniform mat4 Bank25;
uniform mat4 Bank26;
uniform mat4 Bank27;
uniform mat4 Bank28;
uniform mat4 Bank29;
uniform mat4 Bank30;
uniform mat4 Bank31;
uniform mat4 Bank32;
uniform mat4 Bank33;
uniform mat4 Bank34;
uniform mat4 Bank35;
uniform mat4 Bank36;
uniform mat4 Bank37;
uniform mat4 Bank38;
uniform mat4 Bank39;

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec3 rayPos;
flat out mat4 bank;
flat out float bankFade;

mat4 bankAt(int index) {
    if (index == 0) return Bank0;
    if (index == 1) return Bank1;
    if (index == 2) return Bank2;
    if (index == 3) return Bank3;
    if (index == 4) return Bank4;
    if (index == 5) return Bank5;
    if (index == 6) return Bank6;
    if (index == 7) return Bank7;
    if (index == 8) return Bank8;
    if (index == 9) return Bank9;
    if (index == 10) return Bank10;
    if (index == 11) return Bank11;
    if (index == 12) return Bank12;
    if (index == 13) return Bank13;
    if (index == 14) return Bank14;
    if (index == 15) return Bank15;
    if (index == 16) return Bank16;
    if (index == 17) return Bank17;
    if (index == 18) return Bank18;
    if (index == 19) return Bank19;
    if (index == 20) return Bank20;
    if (index == 21) return Bank21;
    if (index == 22) return Bank22;
    if (index == 23) return Bank23;
    if (index == 24) return Bank24;
    if (index == 25) return Bank25;
    if (index == 26) return Bank26;
    if (index == 27) return Bank27;
    if (index == 28) return Bank28;
    if (index == 29) return Bank29;
    if (index == 30) return Bank30;
    if (index == 31) return Bank31;
    if (index == 32) return Bank32;
    if (index == 33) return Bank33;
    if (index == 34) return Bank34;
    if (index == 35) return Bank35;
    if (index == 36) return Bank36;
    if (index == 37) return Bank37;
    if (index == 38) return Bank38;
    return Bank39;
}

void main() {
    gl_Position = ProjMat * StormView * vec4(Position, 1.0);
    rayPos = Position;
    bank = bankAt(int(UV0.x + 0.5));
    bankFade = Color.a;
}
