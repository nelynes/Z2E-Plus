/// Surface_Post_Draw()
// ZX: DISPLAY > SMOOTH PIXELS and INTEGER SCALE. Draws the finished game picture onto the screen.
// Runs only while one of them is on (zx_filter, set in Surface_Step()); 
// with both off the game presents the picture the way it always did.
//   1 SMOOTH PIXELS   2 THE ORIGINAL LOOK AT A WHOLE SCALE
// Scanlines, CRT and LCD are drawn by the Android app, see ZFilter.java and zx_view_tell().
// zx_integer (DISPLAY > INTEGER SCALE) works with all of them.

if(!zx_filter 
|| !surface_exists(application_surface) )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


var _WW = window_get_width();
var _WH = window_get_height();
if (_WW<=0 || _WH<=0)
{
    _WW = display_get_width();
    _WH = display_get_height();
}

var _SW = surface_get_width( application_surface);
var _SH = surface_get_height(application_surface);
if (_SW<=0 || _SH<=0) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

// screen pixels per picture pixel. The picture keeps its shape and is centred.
var _S = min(_WW/_SW, _WH/_SH);
if (zx_integer) _S = max(1, floor(_S)); // INTEGER SCALE: whole pixels only

var _DW = round(_SW*_S);
var _DH = round(_SH*_S);
var _X  = (_WW-_DW) div 2;
var _Y  = (_WH-_DH) div 2;

// With the game's own effects on, the picture is rendered larger than the game's pixels.
var _GAME_SCALE = max(1, _SH/BASE_GAME_RESOLUTION_H);

var _TEX = surface_get_texture(application_surface);

draw_clear(c_black);
draw_enable_alphablend(false);
texture_set_interpolation(true);
shader_set(shd_zx_present);
shader_set_uniform_f(shader_get_uniform(shd_zx_present,"u_tex"), (1/texture_get_texel_width(_TEX))/_GAME_SCALE, (1/texture_get_texel_height(_TEX))/_GAME_SCALE);
shader_set_uniform_f(shader_get_uniform(shd_zx_present,"u_scale"), _S*_GAME_SCALE);
draw_surface_stretched(application_surface, _X,_Y, _DW,_DH);
shader_reset();
texture_set_interpolation(false);
draw_enable_alphablend(true);
