//
// ZX: presents the game picture on the screen. One pass.
// Sharp-bilinear scaling ("smooth pixels"): every game pixel keeps the same size,
// and only the thin seams between pixels are blended. Optional scanlines, LCD grid, CRT look.
//
attribute vec3 in_Position;                  // (x,y,z)
attribute vec4 in_Colour;                    // (r,g,b,a)
attribute vec2 in_TextureCoord;              // (u,v)

varying vec2 v_vTexcoord;
varying vec4 v_vColour;

void main()
{
    vec4 object_space_pos = vec4( in_Position.x, in_Position.y, in_Position.z, 1.0);
    gl_Position = gm_Matrices[MATRIX_WORLD_VIEW_PROJECTION] * object_space_pos;
    
    v_vColour = in_Colour;
    v_vTexcoord = in_TextureCoord;
}

//######################_==_YOYO_SHADER_MARKER_==_######################@~//
// ZX: presents the game picture on the screen.
//
varying vec2 v_vTexcoord;
varying vec4 v_vColour;

uniform vec2  u_tex;   // size of the source texture, in game pixels
uniform float u_scale; // screen pixels per game pixel
uniform vec3  u_fx;    // x: scanline strength, y: LCD grid strength, z: CRT amount

void main()
{
    float scale = max(u_scale, 1.0);
    vec2  texel = v_vTexcoord * u_tex;
    vec2  f     = fract(texel);
    
    // sharp-bilinear: stay on the pixel centre, blend only inside one screen pixel of a seam
    float region = 0.5 - (0.5 / scale);
    vec2  c      = f - vec2(0.5);
    vec2  fpp    = ((c - clamp(c, vec2(-region), vec2(region))) * scale) + vec2(0.5);
    vec2  uv     = (floor(texel) + fpp) / u_tex;
    vec3  col    = texture2D(gm_BaseTexture, uv).rgb;
    
    // effects fade out when game pixels are too small on screen to hold them
    float k = clamp((scale - 1.5) / 1.5, 0.0, 1.0);
    
    // scanlines: darker towards the top and bottom edge of each game pixel row
    float dy = abs(f.y - 0.5) * 2.0;
    col *= 1.0 - (u_fx.x * k * smoothstep(0.30, 1.0, dy));
    
    // LCD grid: a thin dark line around each game pixel, about one screen pixel wide
    float dx = abs(f.x - 0.5) * 2.0;
    float ex = (1.0 - dx) * 0.5 * scale; // distance to the seam, in screen pixels
    float ey = (1.0 - dy) * 0.5 * scale;
    float g  = 1.0 - smoothstep(0.0, 1.0, min(ex, ey));
    col *= 1.0 - (u_fx.y * k * g);
    
    // CRT: a little brighter to make up for the scanlines, darker towards the corners
    vec2 p = v_vTexcoord - vec2(0.5);
    col *= 1.0 + (u_fx.z * 0.18);
    col *= 1.0 - (u_fx.z * 0.55 * dot(p, p));
    
    gl_FragColor = vec4(col, 1.0);
}
